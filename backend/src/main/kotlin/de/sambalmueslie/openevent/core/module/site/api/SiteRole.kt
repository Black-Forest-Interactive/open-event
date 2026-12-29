package de.sambalmueslie.openevent.core.module.site.api

enum class SiteRole(val key: String) {
    GROUP_READ("group.read"),
    GROUP_MANAGE("group.manage"),
    ROOM_BOOK("room.book"),
    ROOM_MANAGE("room.manage"),
    VENUE_MANAGE("venue.manage"),
    TICKET_SCAN("ticket.scan")
}
