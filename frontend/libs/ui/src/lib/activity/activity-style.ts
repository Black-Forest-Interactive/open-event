const ACTIVITY_ICONS: Record<string, string> = {
  'event.created': 'event',
  'event.canceled': 'event_busy',
  'event.announcement.added': 'campaign',
  'group.announcement.added': 'campaign',
  'group.member.requested': 'person_add',
  'group.member.confirmed': 'how_to_reg',
  'group.member.rejected': 'person_off',
  'room.booking.requested': 'meeting_room',
  'room.booking.confirmed': 'event_available',
  'room.booking.rejected': 'event_busy',
  'room.booking.expired': 'timer_off',
  'room.booking.canceled': 'event_busy',
  'notice.requested': 'push_pin',
  'notice.published': 'check_circle',
  'notice.rejected': 'block',
  'notice.expired': 'timer_off',
  'notice.reported': 'flag',
  'registration.participant.accepted': 'person_add',
  'registration.participant.declined': 'person_remove',
  'registration.participant.changed': 'manage_accounts'
}

export function getActivityIcon(type: string): string {
  return ACTIVITY_ICONS[type] ?? (type.startsWith('event.') ? 'edit_calendar' : 'notifications')
}
