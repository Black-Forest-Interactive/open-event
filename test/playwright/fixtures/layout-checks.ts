export interface LayoutFinding {
  type:
    | 'horizontal-overflow'
    | 'out-of-viewport'
    | 'clipped-text'
    | 'overlap'
    | 'small-touch-target'
    | 'icon-size-mismatch'
  severity: 'error' | 'warn' | 'info'
  selector: string
  detail: string
  rect?: { x: number; y: number; width: number; height: number }
}

/**
 * Runs inside the browser via page.evaluate — must be fully self-contained
 * (no references to anything outside this function body).
 */
export function collectLayoutFindings(opts: { touchTargets: boolean; viewportWidth: number }): LayoutFinding[] {
  const findings: LayoutFinding[] = []
  // Use the emulated device width: on mobile, overflowing content makes the browser zoom out,
  // which inflates window.innerWidth and would hide the problem.
  const vw = opts.viewportWidth || document.documentElement.clientWidth
  const LIMIT = 25

  const selectorOf = (el: Element): string => {
    const parts: string[] = []
    let cur: Element | null = el
    for (let i = 0; cur && i < 4 && cur !== document.body; i++, cur = cur.parentElement) {
      let part = cur.tagName.toLowerCase()
      if (cur.id) part += `#${cur.id}`
      const classes = Array.from(cur.classList)
        .filter((c) => !c.startsWith('ng-') && !c.startsWith('cdk-') && !c.includes('mdc-'))
        .slice(0, 2)
      if (classes.length) part += '.' + classes.join('.')
      parts.unshift(part)
    }
    return parts.join(' > ')
  }
  const rectOf = (r: DOMRect) => ({
    x: Math.round(r.x),
    y: Math.round(r.y + window.scrollY),
    width: Math.round(r.width),
    height: Math.round(r.height)
  })
  const isVisible = (el: Element) => {
    const s = getComputedStyle(el)
    if (s.display === 'none' || s.visibility === 'hidden' || Number(s.opacity) === 0) return false
    const r = el.getBoundingClientRect()
    return r.width > 0 && r.height > 0
  }
  const inScrollContainer = (el: Element) => {
    for (let p = el.parentElement; p && p !== document.body; p = p.parentElement) {
      const ox = getComputedStyle(p).overflowX
      if (ox === 'auto' || ox === 'scroll' || ox === 'hidden' || ox === 'clip') return true
    }
    return false
  }
  const push = (type: LayoutFinding['type'], f: Omit<LayoutFinding, 'type'>) => {
    if (findings.filter((x) => x.type === type).length < LIMIT) findings.push({ type, ...f })
  }

  // 1. Page-level horizontal scroll
  const sw = document.documentElement.scrollWidth
  if (sw > vw + 1) {
    push('horizontal-overflow', {
      severity: 'error',
      selector: 'html',
      detail: `document scrollWidth ${sw}px > viewport ${vw}px`
    })
  }

  const all = Array.from(document.body.querySelectorAll('*')).filter(isVisible)

  // 2. Elements sticking out of the viewport (not inside a scroll container)
  for (const el of all) {
    const r = el.getBoundingClientRect()
    if ((r.right > vw + 1 || r.left < -1) && !inScrollContainer(el)) {
      // report only the outermost offender
      const parent = el.parentElement?.getBoundingClientRect()
      if (parent && (parent.right > vw + 1 || parent.left < -1)) continue
      push('out-of-viewport', {
        severity: 'error',
        selector: selectorOf(el),
        detail: `spans ${Math.round(r.left)}..${Math.round(r.right)}px, viewport ${vw}px`,
        rect: rectOf(r)
      })
    }
  }

  // 3. Clipped text (overflow hidden, content wider/taller than box)
  for (const el of all) {
    const hasText = Array.from(el.childNodes).some((n) => n.nodeType === 3 && n.textContent!.trim().length > 0)
    if (!hasText || el.tagName === 'MAT-ICON') continue
    const s = getComputedStyle(el)
    const hidden = s.overflow === 'hidden' || s.overflowX === 'hidden' || s.overflowX === 'clip'
    if (hidden && (el.scrollWidth > el.clientWidth + 1 || el.scrollHeight > el.clientHeight + 2)) {
      push('clipped-text', {
        severity: s.textOverflow === 'ellipsis' ? 'info' : 'warn',
        selector: selectorOf(el),
        detail: `"${el.textContent!.trim().slice(0, 60)}" ${el.scrollWidth}x${el.scrollHeight} in ${el.clientWidth}x${el.clientHeight}${s.textOverflow === 'ellipsis' ? ' (ellipsis)' : ''}`,
        rect: rectOf(el.getBoundingClientRect())
      })
    }
  }

  // 4. Overlapping interactive elements
  const interactive = all
    .filter((el) => el.matches('a[href], button, input, select, textarea, [role="button"], mat-slide-toggle, mat-checkbox'))
    .slice(0, 300)
  for (let i = 0; i < interactive.length; i++) {
    for (let j = i + 1; j < interactive.length; j++) {
      const a = interactive[i]
      const b = interactive[j]
      if (a.contains(b) || b.contains(a)) continue
      const ra = a.getBoundingClientRect()
      const rb = b.getBoundingClientRect()
      const ix = Math.min(ra.right, rb.right) - Math.max(ra.left, rb.left)
      const iy = Math.min(ra.bottom, rb.bottom) - Math.max(ra.top, rb.top)
      if (ix > 4 && iy > 4) {
        push('overlap', {
          severity: 'warn',
          selector: `${selectorOf(a)}  <->  ${selectorOf(b)}`,
          detail: `overlap ${Math.round(ix)}x${Math.round(iy)}px`,
          rect: rectOf(ra)
        })
      }
    }
  }

  // 5. Touch targets (mobile only)
  if (opts.touchTargets) {
    for (const el of interactive) {
      if (el.matches('input[type="hidden"]')) continue
      const r = el.getBoundingClientRect()
      const min = Math.min(r.width, r.height)
      if (min < 24) {
        push('small-touch-target', {
          severity: 'warn',
          selector: selectorOf(el),
          detail: `${Math.round(r.width)}x${Math.round(r.height)}px (< 24px)`,
          rect: rectOf(r)
        })
      }
    }
  }

  // 6. mat-icon whose box does not match its font-size (clipped / misaligned icons)
  for (const el of all.filter((e) => e.tagName === 'MAT-ICON')) {
    const fs = parseFloat(getComputedStyle(el).fontSize)
    const r = el.getBoundingClientRect()
    if (Math.abs(r.width - fs) > 2 || Math.abs(r.height - fs) > 2) {
      push('icon-size-mismatch', {
        severity: 'info',
        selector: selectorOf(el),
        detail: `font-size ${fs}px but box ${Math.round(r.width)}x${Math.round(r.height)}px ("${el.textContent?.trim()}")`,
        rect: rectOf(r)
      })
    }
  }

  return findings
}
