import { RoomType } from '@open-event/core'

const ICONS: Record<RoomType, string> = { MEETING: 'meeting_room', KIDS: 'child_care', OTHER: 'room_preferences' }

export function getRoomIcon(type: RoomType): string {
  return ICONS[type]
}
