export interface Location {
  id: number
  street: string
  streetNumber: string
  zip: string
  city: string
  country: string
  additionalInfo: string
  lat: number
  lon: number
  size: number
  addressHidden?: boolean
}

export class LocationChangeRequest {
  constructor(
    public street: string,
    public streetNumber: string,
    public zip: string,
    public city: string,
    public country: string,
    public additionalInfo: string,
    public lat: number,
    public lon: number,
    public size: number
  ) {}
}
