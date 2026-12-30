export interface Reference {
  id: number
  title: string
  url: string
  section: string
  description: string
}

export class ReferenceChangeRequest {
  constructor(
    public title: string,
    public url: string,
    public section: string,
    public description: string
  ) {}
}
