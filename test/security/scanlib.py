"""Shared helpers for the security scan: config, target guard, Keycloak login, OpenAPI handling. Standard library only (+ PyYAML)."""
import base64
import hashlib
import html
import http.cookiejar
import json
import os
import re
import secrets
import sys
import threading
import time
import urllib.error
import urllib.parse
import urllib.request

TIMEOUT = 30


def env(name, default=None):
    value = os.environ.get(name) or default
    if value is None:
        sys.exit(f"✖ {name} ist nicht gesetzt (test/.env, siehe test/security/README.md)")
    return value


def check_target(url):
    """Only explicitly allowed hosts may be scanned. Exact match, so a production host can never slip through by a similar name."""
    host = urllib.parse.urlsplit(url).hostname or ""
    allowed = {h.strip().lower() for h in env("SECURITY_ALLOWED_HOSTS").split(",") if h.strip()}
    if host.lower() not in allowed:
        sys.exit(f"✖ Ziel '{host}' steht nicht in SECURITY_ALLOWED_HOSTS – Abbruch")
    return url.rstrip("/")


class _NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def request(method, url, token=None, body=None, opener=None, headers=None):
    """Returns (status, headers, body) and never raises for http error codes. Redirects are not followed."""
    req = urllib.request.Request(url, method=method, data=body, headers=headers or {})
    if token:
        req.add_header("Authorization", f"Bearer {token}")
    if body is not None and not req.has_header("Content-type"):
        req.add_header("Content-Type", "application/json")
    try:
        with (opener or urllib.request.build_opener(_NoRedirect)).open(req, timeout=TIMEOUT) as r:
            return r.status, r.headers, r.read()
    except urllib.error.HTTPError as e:
        return e.code, e.headers, e.read()


class Session:
    """
    Keycloak login through the normal login page (authorization code + PKCE) with the public client of the frontend.
    So the realm needs no extra client and no "direct access grants". The access token is refreshed while a scan is running.
    """

    def __init__(self, user, password, client, redirect_uri):
        self.user, self.password, self.client, self.redirect_uri = user, password, client, redirect_uri
        self.base = f"{env('KEYCLOAK_URL').rstrip('/')}/realms/{env('KEYCLOAK_REALM')}/protocol/openid-connect"
        self.lock = threading.Lock()
        self.expires = 0
        self._login()

    def token(self):
        with self.lock:
            if time.time() > self.expires - 30:
                try:
                    self._exchange({"grant_type": "refresh_token", "refresh_token": self.refresh})
                except RuntimeError:
                    self._login()
            return self.access

    def _login(self):
        verifier = secrets.token_urlsafe(64)
        challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).rstrip(b"=").decode()
        # like a browser does for localhost: Keycloak marks its cookies as secure, even if a local instance runs without TLS
        policy = http.cookiejar.DefaultCookiePolicy(secure_protocols=("https", "http") if "//localhost" in self.base else ("https",))
        opener = urllib.request.build_opener(_NoRedirect, urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar(policy)))
        query = urllib.parse.urlencode({
            "client_id": self.client, "redirect_uri": self.redirect_uri, "response_type": "code", "scope": "openid",
            "state": secrets.token_hex(8), "nonce": secrets.token_hex(8), "code_challenge": challenge, "code_challenge_method": "S256"})
        status, _, page = request("GET", f"{self.base}/auth?{query}", opener=opener)
        form = re.search(r'<form[^>]*id="kc-form-login"[^>]*>', page.decode(errors="replace"))
        action = form and re.search(r'action="([^"]+)"', form.group(0))
        if not action:
            sys.exit(f"✖ Keycloak-Login-Seite nicht erkannt (HTTP {status}): URL, Realm, Client '{self.client}' oder Redirect-URI '{self.redirect_uri}' prüfen")
        body = urllib.parse.urlencode({"username": self.user, "password": self.password, "credentialId": ""}).encode()
        status, headers, _ = request("POST", html.unescape(action.group(1)), body=body, opener=opener,
                                     headers={"Content-Type": "application/x-www-form-urlencoded"})
        location = urllib.parse.urlsplit(headers.get("Location", ""))
        code = urllib.parse.parse_qs(location.query).get("code") or urllib.parse.parse_qs(location.fragment).get("code")
        if not code:
            sys.exit(f"✖ Keycloak-Login für '{self.user}' fehlgeschlagen (HTTP {status}): Zugangsdaten falsch oder offene Aktion (OTP, Profil ergänzen)")
        self._exchange({"grant_type": "authorization_code", "code": code[0], "redirect_uri": self.redirect_uri, "code_verifier": verifier})

    def _exchange(self, params):
        body = urllib.parse.urlencode({**params, "client_id": self.client}).encode()
        status, _, data = request("POST", f"{self.base}/token", body=body, headers={"Content-Type": "application/x-www-form-urlencoded"})
        if status != 200:
            raise RuntimeError(f"Token-Endpunkt antwortet mit HTTP {status}")
        data = json.loads(data)
        self.access, self.refresh, self.expires = data["access_token"], data["refresh_token"], time.time() + data["expires_in"]


def session(role):
    """role: member (portal user without admin roles) or admin (backoffice user)"""
    if role == "admin":
        url, client = check_target(env("ADMIN_URL")), env("KEYCLOAK_ADMIN_CLIENT")
        return Session(env("ADMIN_TEST_USER"), env("ADMIN_TEST_PASSWORD"), client, url + "/")
    url, client = check_target(env("PORTAL_URL")), env("KEYCLOAK_PORTAL_CLIENT")
    return Session(env("TEST_USER"), env("TEST_PASSWORD"), client, url + "/")


def load_spec():
    import yaml
    with open(env("OPENAPI_FILE")) as f:
        return yaml.safe_load(f)


def check_spec_complete():
    sources = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../backend/src/main/kotlin")
    expected = 0
    for folder, _, files in os.walk(sources):
        for file in (f for f in files if f.endswith("Controller.kt")):
            with open(os.path.join(folder, file)) as f:
                expected += len(re.findall(r"^\s*@(?:Get|Post|Put|Delete|Patch)\b", f.read(), re.M))
    found = sum(m in item for item in load_spec()["paths"].values() for m in ("get", "post", "put", "delete", "patch"))
    if not expected:
        sys.exit(f"✖ Keine Controller unter {sources} gefunden, die Vollständigkeit der OpenAPI-Datei ist nicht prüfbar.")
    if found < expected * 0.95:  # overloaded routes share one operation
        sys.exit(f"✖ OpenAPI-Datei unvollständig: {found} von {expected} Operationen. Backend mit './gradlew clean classes' neu bauen.")
    print(f"  OpenAPI: {found} Operationen")
