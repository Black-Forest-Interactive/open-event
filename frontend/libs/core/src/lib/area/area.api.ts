export interface Area {
  id: number
  name: string
  lat: number
  lon: number
  radius: number
}

export class AreaChangeRequest {
  constructor(
    public name: string,
    public lat: number,
    public lon: number,
    public radius: number
  ) {}
}
