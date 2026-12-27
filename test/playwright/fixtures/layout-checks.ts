export interface LayoutFinding {
  type:
    | 'horizontal-overflow'
    | 'out-of-viewport'
    | 'clipped-text'
    | 'overlap'
    | 'small-touch-target'
    | 'icon-size-mismatch'
    | 'text-overlap'
    | 'text-overflow'
    | 'occluded'
  severity: 'error' | 'warn' | 'info'
  selector: string
  detail: string
  rect?: { x: number; y: number; width: number; height: number }
}

export function collectLayoutFindings(opts: { touchTargets: boolean; viewportWidth: number }): LayoutFinding[] {
  const findings: LayoutFinding[] = []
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

  const sw = document.documentElement.scrollWidth
  if (sw > vw + 1) {
    push('horizontal-overflow', {
      severity: 'error',
      selector: 'html',
      detail: `document scrollWidth ${sw}px > viewport ${vw}px`
    })
  }

  const all = Array.from(document.body.querySelectorAll('*')).filter(isVisible)

  for (const el of all) {
    const r = el.getBoundingClientRect()
    if ((r.right > vw + 1 || r.left < -1) && !inScrollContainer(el)) {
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

  type TextBox = { el: Element; text: string; rects: DOMRect[] }
  const clipToAncestors = (el: Element, r: DOMRect): DOMRect | null => {
    let { left, top, right, bottom } = r
    for (let p = el.parentElement; p && p !== document.body; p = p.parentElement) {
      const s = getComputedStyle(p)
      if (s.overflowX === 'visible' && s.overflowY === 'visible') continue
      const pr = p.getBoundingClientRect()
      left = Math.max(left, pr.left)
      top = Math.max(top, pr.top)
      right = Math.min(right, pr.right)
      bottom = Math.max(top, Math.min(bottom, pr.bottom))
    }
    return right - left > 1 && bottom - top > 1 ? new DOMRect(left, top, right - left, bottom - top) : null
  }
  const textBoxes: TextBox[] = []
  for (const el of all) {
    if (el.tagName === 'MAT-ICON' || el.closest('mat-icon, svg, script, style')) continue
    const nodes = Array.from(el.childNodes).filter((n) => n.nodeType === 3 && n.textContent!.trim().length > 0)
    if (!nodes.length) continue
    const rects: DOMRect[] = []
    for (const n of nodes) {
      const range = document.createRange()
      range.selectNodeContents(n)
      for (const r of Array.from(range.getClientRects())) {
        const visible = r.width > 1 && r.height > 1 ? clipToAncestors(el, r) : null
        if (visible) rects.push(visible)
      }
    }
    if (rects.length) textBoxes.push({ el, text: el.textContent!.trim().slice(0, 60), rects })
  }
  const intersect = (a: DOMRect, b: DOMRect) => ({
    w: Math.min(a.right, b.right) - Math.max(a.left, b.left),
    h: Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top)
  })

  const boxes = textBoxes.slice(0, 600)
  for (let i = 0; i < boxes.length; i++) {
    for (let j = i + 1; j < boxes.length; j++) {
      const a = boxes[i]
      const b = boxes[j]
      if (a.el.contains(b.el) || b.el.contains(a.el)) continue
      let hit: { w: number; h: number } | undefined
      for (const ra of a.rects) {
        for (const rb of b.rects) {
          const o = intersect(ra, rb)
          if (o.w > 2 && o.h > 2) hit = o
        }
      }
      if (hit) {
        push('text-overlap', {
          severity: 'error',
          selector: `${selectorOf(a.el)}  <->  ${selectorOf(b.el)}`,
          detail: `"${a.text}" overlaps "${b.text}" by ${Math.round(hit.w)}x${Math.round(hit.h)}px`,
          rect: rectOf(a.el.getBoundingClientRect())
        })
      }
    }
  }

  for (const { el, text, rects } of textBoxes) {
    const s = getComputedStyle(el)
    if (s.display === 'inline' || s.overflow === 'hidden' || s.overflowX === 'hidden' || s.overflowX === 'clip') continue
    const box = el.getBoundingClientRect()
    const out = rects.some((r) => r.top < box.top - 2 || r.bottom > box.bottom + 2 || r.left < box.left - 2 || r.right > box.right + 2)
    if (out) {
      push('text-overflow', {
        severity: 'error',
        selector: selectorOf(el),
        detail: `"${text}" renders outside its ${Math.round(box.width)}x${Math.round(box.height)}px box`,
        rect: rectOf(box)
      })
    }
  }

  const vh = window.innerHeight
  const visibleInClippingAncestors = (el: Element, x: number, y: number) => {
    for (let p = el.parentElement; p && p !== document.body; p = p.parentElement) {
      const s = getComputedStyle(p)
      if (s.overflowX === 'visible' && s.overflowY === 'visible') continue
      const pr = p.getBoundingClientRect()
      if (x < pr.left || x > pr.right || y < pr.top || y > pr.bottom) return false
    }
    return true
  }
  const targets: Element[] = [...interactive, ...textBoxes.map((t) => t.el)]
  const seen = new Set<Element>()
  for (const el of targets) {
    if (seen.has(el)) continue
    seen.add(el)
    const r = el.getBoundingClientRect()
    const cx = r.left + r.width / 2
    const cy = r.top + r.height / 2
    if (cx < 0 || cy < 0 || cx > vw || cy > vh) continue
    if (!visibleInClippingAncestors(el, cx, cy)) continue
    const top = document.elementFromPoint(cx, cy)
    if (!top || top === el || el.contains(top) || top.contains(el)) continue
    if (top.closest('mat-form-field, .mat-mdc-form-field') && top.closest('mat-form-field, .mat-mdc-form-field') === el.closest('mat-form-field, .mat-mdc-form-field')) continue
    const control = 'button, a[href], [role="button"], [role="option"], mat-chip-option, mat-chip, label'
    if (el.closest(control) && el.closest(control) === top.closest(control)) continue
    if (top.closest('.cdk-overlay-container')) continue
    push('occluded', {
      severity: 'error',
      selector: `${selectorOf(el)}  covered by  ${selectorOf(top)}`,
      detail: `centre point (${Math.round(cx)},${Math.round(cy)}) is covered${el.textContent?.trim() ? ` – "${el.textContent.trim().slice(0, 40)}"` : ''}`,
      rect: rectOf(r)
    })
  }

  return findings
}
