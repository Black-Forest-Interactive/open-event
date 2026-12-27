package de.sambalmueslie.openevent.core.base.category.search

import com.jillesvangurp.searchdsls.mappingdsl.FieldMappings
import de.sambalmueslie.openevent.core.platform.search.common.FieldMappingProvider
import jakarta.inject.Singleton

@Singleton
class CategoryFieldMappingProvider : FieldMappingProvider {
    override fun createMappings(): FieldMappings.() -> Unit {
        return {
            number<Long>("id")
            text("name")
        }
    }
}