#!/usr/bin/env node
// Compact Markdown summary of one Playwright run (report.json + manifest.json), so agents do not have to read the
// multi-megabyte JSON files themselves. Small local models only see the first part of those files.
//
//   node summarize-run.mjs <artifacts/RUN_ID> [out.md]      (default out: <dir>/summary.md, "-" = stdout)
//
// Groups identical failures (same first error line) across routes and viewports.
import fs from 'node:fs'
import path from 'node:path'

const dir = process.argv[2]
if (!dir) {
  console.error('usage: summarize-run.mjs <artifacts/RUN_ID> [out.md|-]')
  process.exit(1)
}
const out = process.argv[3] ?? path.join(dir, 'summary.md')
const readJson = (f) => (fs.existsSync(path.join(dir, f)) ? JSON.parse(fs.readFileSync(path.join(dir, f), 'utf8')) : null)
const report = readJson('report.json')
const manifest = readJson('manifest.json')

const ansi = /\u001b\[[0-9;]*m/g
// Same error on another route differs only in hashed chunk names, ids and line numbers
const normalize = (s) =>
  s
    .replace(/https?:\/\/[^/\s"']+/g, '')
    .replace(/-[A-Z0-9]{8}\.js/g, '.js')
    .replace(/\.js:\d+:\d+/g, '.js')
    .replace(/\/\d+(?=\/|$|\?|\s|")/g, '/:id')
    .replace(/[0-9a-f]{8}-[0-9a-f-]{27}/g, ':uuid')
    .trim()
const short = (s, n = 220) => (s.length > n ? s.slice(0, n) + ' …' : s)
const list = (set, n = 12) => {
  const a = [...set].sort()
  return a.length > n ? `${a.slice(0, n).join(', ')} … (+${a.length - n})` : a.join(', ')
}
const relArtifact = (p) => (p && p.includes('/test-results/') ? 'test-results/' + p.split('/test-results/')[1] : p)

const lines = []
const push = (...l) => lines.push(...l)

push(`# Zusammenfassung ${manifest?.summary?.runId ?? path.basename(dir)}`, '')
push('Automatisch erzeugt aus report.json + manifest.json. Gleiche Fehler sind über Routen/Viewports gruppiert.', '')

// ---------- Tests ----------
if (report) {
  const s = report.stats ?? {}
  push('## Tests', '')
  push(`| bestanden | fehlgeschlagen | flaky | übersprungen | Dauer |`, `|---|---|---|---|---|`)
  push(`| ${s.expected ?? 0} | ${s.unexpected ?? 0} | ${s.flaky ?? 0} | ${s.skipped ?? 0} | ${Math.round((s.duration ?? 0) / 60000)} min |`, '')
  for (const e of report.errors ?? []) push(`- Globaler Fehler: \`${short(normalize((e.message ?? '').replace(ansi, '').split('\n')[0]))}\``)

  const specs = []
  const walk = (suite) => {
    for (const x of suite.suites ?? []) walk(x)
    for (const sp of suite.specs ?? []) specs.push(sp)
  }
  for (const suite of report.suites ?? []) walk(suite)

  const groups = new Map()
  const flaky = []
  for (const sp of specs) {
    for (const t of sp.tests ?? []) {
      if (t.status === 'flaky') flaky.push(`${sp.title} · ${t.projectName} (${(t.results ?? []).map((r) => r.status).join(' → ')})`)
      if (t.status !== 'unexpected') continue
      const res = (t.results ?? []).at(-1) ?? {}
      const msg = (res.error?.message ?? res.status ?? 'unbekannt').replace(ansi, '')
      const msgLines = msg.split('\n').map((l) => l.trim()).filter(Boolean)
      const head = msgLines[0] ?? res.status
      // For "expect(received).toEqual([])" on console errors/requests: the first received entry is the real error
      const firstReceived = msgLines.find((l) => /^\+\s+"/.test(l))?.replace(/^\+\s+"/, '').replace(/",?$/, '').replace(/^(\w+)": "/, '$1: ')
      const signature = normalize(firstReceived ? `${head} — ${firstReceived}` : head)
      const g = groups.get(signature) ?? { count: 0, routes: new Set(), projects: new Set(), example: null }
      g.count++
      g.routes.add(sp.title)
      g.projects.add(t.projectName)
      if (!g.example) {
        g.example = {
          where: `${sp.file}:${sp.line} · ${sp.title} · ${t.projectName}`,
          excerpt: msgLines.slice(0, 8).map((l) => short(l, 200)).join('\n'),
          attachments: (res.attachments ?? []).filter((a) => a.path).map((a) => `${a.name}: ${relArtifact(a.path)}`),
        }
      }
      groups.set(signature, g)
    }
  }

  push('', `## Fehlgeschlagene Tests nach Ursache (${groups.size} Gruppen)`, '')
  let i = 0
  for (const [sig, g] of [...groups].sort((a, b) => b[1].count - a[1].count)) {
    push(`### F${++i} · ${g.count}× · ${short(sig, 160)}`)
    push(`- Routen (${g.routes.size}): ${list(g.routes)}`)
    push(`- Projekte/Viewports (${g.projects.size}): ${list(g.projects, 8)}`)
    push(`- Beispiel: ${g.example.where}`)
    for (const a of g.example.attachments.slice(0, 3)) push(`- Beleg: \`${a}\``)
    push('```', g.example.excerpt, '```', '')
  }
  push('## Flaky (erst fehlgeschlagen, im Retry bestanden)', '', ...(flaky.length ? flaky.map((f) => `- ${f}`) : ['- keine']), '')
}

// ---------- Pages (manifest) ----------
if (manifest) {
  const s = manifest.summary ?? {}
  push('## Seiten', '')
  push(`${s.pages} Seiten, ${s.withConsoleErrors} mit Konsolenfehlern, ${s.withFailedRequests} mit fehlgeschlagenen Requests, ${s.a11yViolations} a11y-Verstöße, ${s.layoutFindings} Layout-Heuristiken (Details: Visual Inspector).`, '')

  const console_ = new Map(), requests = new Map(), a11y = new Map()
  const add = (map, key, page, extra) => {
    const g = map.get(key) ?? { pages: new Set(), count: 0, extra }
    g.pages.add(page)
    g.count++
    map.set(key, g)
  }
  for (const [app, routes] of Object.entries(manifest.apps ?? {})) {
    for (const [route, vps] of Object.entries(routes)) {
      for (const [vp, e] of Object.entries(vps)) {
        const page = `${app}/${route}`
        for (const c of [...(e.consoleErrors ?? []), ...(e.pageErrors ?? [])]) add(console_, normalize(String(c).split('\n')[0]), page)
        for (const r of e.failedRequests ?? []) {
          let p = r.url
          try { p = new URL(r.url).pathname } catch {}
          add(requests, `${r.status ?? r.failure ?? '?'} ${r.method ?? ''} ${normalize(p)}`, page)
        }
        for (const v of e.a11yViolations ?? []) {
          if (!['critical', 'serious'].includes(v.impact)) continue
          add(a11y, `${v.impact} · ${v.id}`, page, v.help)
          a11y.get(`${v.impact} · ${v.id}`).nodes = (a11y.get(`${v.impact} · ${v.id}`).nodes ?? 0) + (v.nodes ?? 0)
        }
        void vp
      }
    }
  }
  const table = (title, map, cols, row) => {
    push(`### ${title} (${map.size})`, '')
    if (!map.size) return push('- keine', '')
    push(`| ${cols.join(' | ')} |`, `|${cols.map(() => '---').join('|')}|`)
    for (const [k, g] of [...map].sort((a, b) => b[1].count - a[1].count).slice(0, 40)) push(`| ${row(k, g).join(' | ')} |`)
    if (map.size > 40) push(`| … ${map.size - 40} weitere | | |`)
    push('')
  }
  const esc = (s) => String(s).replace(/\|/g, '\\|')
  table('Konsolen-/JS-Fehler', console_, ['Fehler', 'Anzahl', 'Seiten'], (k, g) => [`\`${esc(short(k, 160))}\``, g.count, esc(list(g.pages, 6))])
  table('Fehlgeschlagene Requests', requests, ['Status Methode Pfad', 'Anzahl', 'Seiten'], (k, g) => [`\`${esc(k)}\``, g.count, esc(list(g.pages, 6))])
  table('a11y critical/serious', a11y, ['Regel', 'Seiten · Elemente', 'Seiten'], (k, g) => [`${esc(k)} (${esc(g.extra ?? '')})`, `${g.pages.size} · ${g.nodes}`, esc(list(g.pages, 6))])
}

const text = lines.join('\n') + '\n'
if (out === '-') process.stdout.write(text)
else {
  fs.writeFileSync(out, text)
  console.log(`${out} (${text.length} Zeichen)`)
}
