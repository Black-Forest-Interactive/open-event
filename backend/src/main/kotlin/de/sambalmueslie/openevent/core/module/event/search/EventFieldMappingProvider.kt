package de.sambalmueslie.openevent.core.module.event.search

import com.jillesvangurp.searchdsls.mappingdsl.FieldMappings
import de.sambalmueslie.openevent.core.platform.search.common.FieldMappingProvider
import jakarta.inject.Singleton

@Singleton
class EventFieldMappingProvider : FieldMappingProvider {

    companion object {
        const val TITLE_SORT_SUBFIELD = "keyword"
        val TITLE_SORT_FIELD = "${EventSearchEntryData::title.name}.$TITLE_SORT_SUBFIELD"
    }

    override fun createMappings(): FieldMappings.() -> Unit {
        return {
            number<Long>(EventSearchEntryData::id)
            date(EventSearchEntryData::created)
            date(EventSearchEntryData::updated)
            date(EventSearchEntryData::start)
            date(EventSearchEntryData::finish)
            date(EventSearchEntryData::date)
            text(EventSearchEntryData::title) {
                fields {
                    keyword(TITLE_SORT_SUBFIELD)
                }
            }
            text(EventSearchEntryData::shortText)
            text(EventSearchEntryData::longText)
            keyword(EventSearchEntryData::status)
            bool(EventSearchEntryData::published)
            bool(EventSearchEntryData::featured)
            bool(EventSearchEntryData::shared)
            number<Long>(EventSearchEntryData::owner)

            keyword(EventSearchEntryData::street)
            keyword(EventSearchEntryData::streetNumber)
            keyword(EventSearchEntryData::zip)
            keyword(EventSearchEntryData::city)
            keyword(EventSearchEntryData::country)

            geoPoint(EventSearchEntryData::geoPoint)
            number<Double>(EventSearchEntryData::lat)
            number<Double>(EventSearchEntryData::lon)

            bool(EventSearchEntryData::publicAddress)
            bool(EventSearchEntryData::hasSpaceLeft)
            number<Int>(EventSearchEntryData::maxGuestAmount)
            number<Int>(EventSearchEntryData::amountAccepted)
            number<Int>(EventSearchEntryData::amountOnWaitingList)
            number<Int>(EventSearchEntryData::remainingSpace)

            number<Long>(EventSearchEntryData::participant)
            number<Long>(EventSearchEntryData::bookmarks)

            keyword(EventSearchEntryData::categories)
            keyword(EventSearchEntryData::audiences)
            keyword(EventSearchEntryData::tags)
        }
    }
}