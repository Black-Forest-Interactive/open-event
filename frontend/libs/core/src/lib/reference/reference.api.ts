export interface Reference {
  id: number
  title: string
  url: string
}

export class ReferenceChangeRequest {
  constructor(
    public title: string,
    public url: string
  ) {}
}
