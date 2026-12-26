package de.sambalmueslie.openevent.core.search.member

import com.jillesvangurp.searchdsls.mappingdsl.FieldMappings
import de.sambalmueslie.openevent.core.search.common.FieldMappingProvider
import jakarta.inject.Singleton

@Singleton
class MemberFieldMappingProvider : FieldMappingProvider {
    override fun createMappings(): FieldMappings.() -> Unit {
        return {
            number<Long>(MemberSearchEntryData::id)
            number<Long>(MemberSearchEntryData::groupId)
            number<Long>(MemberSearchEntryData::accountId)
            keyword(MemberSearchEntryData::role)
            keyword(MemberSearchEntryData::status)
            text(MemberSearchEntryData::note)

            text(MemberSearchEntryData::name)
            text(MemberSearchEntryData::firstName)
            text(MemberSearchEntryData::lastName)

            text(MemberSearchEntryData::email)
            text(MemberSearchEntryData::phone)
            text(MemberSearchEntryData::mobile)
            bool(MemberSearchEntryData::shareEmail)
            bool(MemberSearchEntryData::sharePhone)
        }
    }
}
