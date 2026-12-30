import { Reference } from '@open-event/core'

export interface ReferenceSection {
  name: string
  references: Reference[]
}

export function toSections(references: Reference[]): ReferenceSection[] {
  const sections = new Map<string, Reference[]>()
  references.forEach((r) => sections.set(r.section, [...(sections.get(r.section) ?? []), r]))
  const result = [...sections].map(([name, items]) => ({ name, references: items }))
  return [...result.filter((s) => !s.name), ...result.filter((s) => s.name)]
}

export function move<T>(items: T[], index: number, offset: number): T[] {
  const target = index + offset
  if (target < 0 || target >= items.length) return items
  const result = [...items]
  const [item] = result.splice(index, 1)
  result.splice(target, 0, item)
  return result
}
