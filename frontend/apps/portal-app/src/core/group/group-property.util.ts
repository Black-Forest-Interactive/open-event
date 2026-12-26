import { Property } from '@open-event/core'

export interface GroupPropertyValue {
  property: Property
  value: string
}

const MAX_RATING = 10

export function isRating(property: Property): boolean {
  return property.type === 'NUMBER' && property.minValue === 1 && !!property.maxValue && property.maxValue <= MAX_RATING
}

export function toSteps(property: Property): number[] {
  return Array.from({ length: property.maxValue ?? 0 }, (_, i) => i + 1)
}

export function toLabels(values: GroupPropertyValue[]): string[] {
  return values.filter((v) => !isRating(v.property) && v.value !== 'false').map((v) => (v.property.type === 'BOOLEAN' ? v.property.name : `${v.property.name}: ${v.value}`))
}
