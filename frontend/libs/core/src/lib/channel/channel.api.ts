export type ChannelType = 'WHATSAPP' | 'SIGNAL' | 'TELEGRAM' | 'THREEMA' | 'MAIL' | 'OTHER'

export const CHANNEL_TYPES: ChannelType[] = ['WHATSAPP', 'SIGNAL', 'TELEGRAM', 'THREEMA', 'MAIL', 'OTHER']

export interface Channel {
  id: number
  ownerId: number
  type: ChannelType
  name: string
  url: string
}

export class ChannelChangeRequest {
  constructor(
    public type: ChannelType,
    public name: string,
    public url: string
  ) {}
}
