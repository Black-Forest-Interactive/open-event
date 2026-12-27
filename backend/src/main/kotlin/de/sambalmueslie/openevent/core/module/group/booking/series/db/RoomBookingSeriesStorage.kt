package de.sambalmueslie.openevent.core.module.group.booking.series.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeriesChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface RoomBookingSeriesStorage : Storage<Long, RoomBookingSeries, RoomBookingSeriesChangeRequest> {
    fun resetCache()
    fun create(request: RoomBookingSeriesChangeRequest, room: Room, group: Group, account: Account, schedule: Schedule): RoomBookingSeries
}
