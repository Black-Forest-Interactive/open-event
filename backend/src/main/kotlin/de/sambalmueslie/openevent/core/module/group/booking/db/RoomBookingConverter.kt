package de.sambalmueslie.openevent.core.module.group.booking.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class RoomBookingConverter : DataObjectConverter<RoomBooking, RoomBookingData> {
    override fun convert(obj: RoomBookingData): RoomBooking {
        return obj.convert()
    }

    override fun convert(objs: List<RoomBookingData>): List<RoomBooking> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<RoomBookingData>): Page<RoomBooking> {
        return page.map { convert(it) }
    }
}
