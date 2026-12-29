package de.sambalmueslie.openevent.core.module.group.search

import com.jillesvangurp.searchdsls.mappingdsl.FieldMappings
import de.sambalmueslie.openevent.core.platform.search.common.FieldMappingProvider
import jakarta.inject.Singleton

@Singleton
class GroupFieldMappingProvider : FieldMappingProvider {

    companion object {
        const val TITLE_SORT_SUBFIELD = "keyword"
        val TITLE_SORT_FIELD = "${GroupSearchEntryData::title.name}.$TITLE_SORT_SUBFIELD"
    }

    override fun createMappings(): FieldMappings.() -> Unit {
        return {
            number<Long>(GroupSearchEntryData::id)
            keyword(GroupSearchEntryData::type)
            text(GroupSearchEntryData::title) {
                fields {
                    keyword(TITLE_SORT_SUBFIELD)
                }
            }
            text(GroupSearchEntryData::shortText)
            text(GroupSearchEntryData::longText)
            keyword(GroupSearchEntryData::status)

            number<Long>(GroupSearchEntryData::areaId)
            text(GroupSearchEntryData::areaName)
            number<Int>(GroupSearchEntryData::areaRadius)
            geoPoint(GroupSearchEntryData::geoPoint)
            number<Double>(GroupSearchEntryData::lat)
            number<Double>(GroupSearchEntryData::lon)

            nestedField(GroupSearchEntryData::schedules) {
                number<Long>(GroupScheduleSearchEntryData::id)
                date(GroupScheduleSearchEntryData::start)
                date(GroupScheduleSearchEntryData::finish)
                keyword(GroupScheduleSearchEntryData::frequency)
                keyword(GroupScheduleSearchEntryData::dayOfWeek)
                number<Int>(GroupScheduleSearchEntryData::startHour)
            }
            nestedField(GroupSearchEntryData::properties) {
                number<Long>(GroupPropertySearchEntryData::id)
                keyword(GroupPropertySearchEntryData::name)
                keyword(GroupPropertySearchEntryData::type)
                keyword(GroupPropertySearchEntryData::value)
                number<Int>(GroupPropertySearchEntryData::numberValue)
            }
            keyword(GroupSearchEntryData::categories)
            keyword(GroupSearchEntryData::audiences)

            number<Long>(GroupSearchEntryData::leaders)
            number<Long>(GroupSearchEntryData::hosts)
            number<Long>(GroupSearchEntryData::members)
            number<Long>(GroupSearchEntryData::requests)
            number<Int>(GroupSearchEntryData::memberAmount)
            keyword(GroupSearchEntryData::availability)
            number<Int>(GroupSearchEntryData::freeSeats)
            number<Long>(GroupSearchEntryData::siteId)
            bool(GroupSearchEntryData::visibleForAll)
        }
    }
}
