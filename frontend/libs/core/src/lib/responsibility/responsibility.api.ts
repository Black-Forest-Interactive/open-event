export interface Responsibility {
  id: number
  name: string
}

export class ResponsibilityChangeRequest {
  constructor(public name: string) {}
}
