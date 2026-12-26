export type PropertyType = 'NUMBER' | 'BOOLEAN' | 'TEXT'

export const PROPERTY_TYPES: PropertyType[] = ['NUMBER', 'BOOLEAN', 'TEXT']

export interface Property {
  id: number
  name: string
  type: PropertyType
  minValue: number | undefined
  maxValue: number | undefined
  description: string
}

export class PropertyChangeRequest {
  constructor(
    public name: string,
    public type: PropertyType,
    public minValue: number | undefined,
    public maxValue: number | undefined,
    public description: string
  ) {}
}
