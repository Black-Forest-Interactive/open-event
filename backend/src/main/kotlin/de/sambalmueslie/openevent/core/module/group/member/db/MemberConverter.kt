package de.sambalmueslie.openevent.core.module.group.member.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class MemberConverter : DataObjectConverter<Member, MemberData> {
    override fun convert(obj: MemberData): Member {
        return obj.convert()
    }

    override fun convert(objs: List<MemberData>): List<Member> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<MemberData>): Page<Member> {
        return page.map { convert(it) }
    }
}
