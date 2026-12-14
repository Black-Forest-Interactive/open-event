/**
 * Aggregates the per-page records of a run into
 *  - manifest.json        : app -> route -> viewport -> screenshots + findings (input for the agents)
 *  - layout-findings.json : flat list of all layout findings
 *  - screenshots/index.html : side-by-side gallery (all viewports per route) for humans / Claude Design
 */
import fs from 'node:fs'
import path from 'node:path'
import type { PageRecord } from '../fixtures/test-fixture'

const RUN_DIR = path.resolve(process.env.RUN_DIR ?? '../artifacts/local')
const pagesDir = path.join(RUN_DIR, 'pages')

if (!fs.existsSync(pagesDir)) {
  console.error(`no page records in ${pagesDir}`)
  process.exit(1)
}

// Keep only the last attempt per app/viewport/route (retries overwrite the same file anyway)
const records: PageRecord[] = fs
  .readdirSync(pagesDir)
  .filter((f) => f.endsWith('.json'))
  .map((f) => JSON.parse(fs.readFileSync(path.join(pagesDir, f), 'utf8')))

const viewportOrder = ['mobile-android', 'mobile-ios', 'tablet-portrait', 'tablet-landscape', 'desktop-hd', 'desktop-fhd']
const sortVp = (a: string, b: string) => viewportOrder.indexOf(a) - viewportOrder.indexOf(b)

type Manifest = Record<string, Record<string, Record<string, Omit<PageRecord, 'app' | 'route' | 'viewport'>>>>
const manifest: Manifest = {}
for (const r of records) {
  const { app, route, viewport, ...rest } = r
  ;((manifest[app] ??= {})[route] ??= {})[viewport] = rest
}

const summary = {
  runId: path.basename(RUN_DIR),
  generatedAt: new Date().toISOString(),
  pages: records.length,
  withConsoleErrors: records.filter((r) => r.consoleErrors.length || r.pageErrors.length).length,
  withFailedRequests: records.filter((r) => r.failedRequests.length).length,
  layoutFindings: records.reduce((n, r) => n + r.layoutFindings.length, 0),
  a11yViolations: records.reduce((n, r) => n + r.a11yViolations.length, 0)
}

fs.writeFileSync(path.join(RUN_DIR, 'manifest.json'), JSON.stringify({ summary, apps: manifest }, null, 2))
fs.writeFileSync(
  path.join(RUN_DIR, 'layout-findings.json'),
  JSON.stringify(
    records.flatMap((r) =>
      r.layoutFindings.map((f) => ({ app: r.app, route: r.route, viewport: r.viewport, screenshot: r.screenshots.light, ...f }))
    ),
    null,
    2
  )
)

// ---- gallery ----
const esc = (s: string) => s.replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]!)
const rel = (p: string) => path.relative(path.join(RUN_DIR, 'screenshots'), path.join(RUN_DIR, p))
let html = `<!DOCTYPE html><html lang="de"><head><meta charset="utf-8"><title>Screenshots ${esc(summary.runId)}</title>
<style>
body{font-family:system-ui,sans-serif;margin:24px;background:#f4f4f5;color:#18181b}
h2{margin-top:40px;border-bottom:2px solid #d4d4d8;padding-bottom:4px}
h3{margin:24px 0 8px}
.row{display:flex;gap:16px;overflow-x:auto;align-items:flex-start;padding-bottom:8px}
figure{margin:0;background:#fff;border-radius:8px;padding:8px;box-shadow:0 1px 3px #0002;flex:none}
figure img{display:block;width:260px;border:1px solid #e4e4e7}
figcaption{font-size:12px;margin-top:6px}
.bad{color:#b91c1c;font-weight:600}
</style></head><body>
<h1>Run ${esc(summary.runId)}</h1>
<p>${summary.pages} Seiten · ${summary.layoutFindings} Layout-Befunde · ${summary.a11yViolations} a11y-Verstöße · ${summary.withConsoleErrors} Seiten mit JS-Fehlern</p>`
for (const app of Object.keys(manifest).sort()) {
  html += `<h2>${esc(app)}</h2>`
  for (const route of Object.keys(manifest[app]).sort()) {
    html += `<h3>${esc(route)}</h3><div class="row">`
    for (const vp of Object.keys(manifest[app][route]).sort(sortVp)) {
      const p = manifest[app][route][vp]
      const issues = p.layoutFindings.filter((f) => f.severity !== 'info').length
      const sc = p.screenshots
      const imgs = [sc.light, ...(sc.lightScroll ?? []), sc.dark, ...(sc.darkScroll ?? [])].filter(Boolean) as string[]
      for (const img of imgs) {
        html += `<figure><a href="${esc(rel(img))}" target="_blank"><img loading="lazy" src="${esc(rel(img))}"></a>
<figcaption>${esc(vp)}${img.includes('.dark.') ? ' · dark' : ''}${img.match(/\.scroll(\d+)\./) ? ` · gescrollt ${img.match(/\.scroll(\d+)\./)![1]}` : ''}${issues ? ` · <span class="bad">${issues} Befunde</span>` : ''}</figcaption></figure>`
      }
    }
    html += `</div>`
  }
}
html += `</body></html>`
fs.mkdirSync(path.join(RUN_DIR, 'screenshots'), { recursive: true })
fs.writeFileSync(path.join(RUN_DIR, 'screenshots', 'index.html'), html)

console.log(JSON.stringify(summary, null, 2))
