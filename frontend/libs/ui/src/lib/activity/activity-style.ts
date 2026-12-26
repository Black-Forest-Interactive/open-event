const ACTIVITY_ICONS: Record<string, string> = {
  'event.created': 'event',
  'event.canceled': 'event_busy',
  'event.announcement.added': 'campaign',
  'group.announcement.added': 'campaign',
  'group.member.requested': 'person_add',
  'group.member.confirmed': 'how_to_reg',
  'group.member.rejected': 'person_off',
  'registration.participant.accepted': 'person_add',
  'registration.participant.declined': 'person_remove',
  'registration.participant.changed': 'manage_accounts'
}

export function getActivityIcon(type: string): string {
  return ACTIVITY_ICONS[type] ?? (type.startsWith('event.') ? 'edit_calendar' : 'notifications')
}
