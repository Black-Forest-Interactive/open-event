package de.sambalmueslie.openevent.core.module.group.booking.series.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class RoomBookingSeriesConverter : DataObjectConverter<RoomBookingSeries, RoomBookingSeriesData> {
    override fun convert(obj: RoomBookingSeriesData): RoomBookingSeries {
        return obj.convert()
    }

    override fun convert(objs: List<RoomBookingSeriesData>): List<RoomBookingSeries> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<RoomBookingSeriesData>): Page<RoomBookingSeries> {
        return page.map { convert(it) }
    }
}
