package de.sambalmueslie.openevent.core.module.group.search

import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.search.api.MemberSearchEntry
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.Profile
import de.sambalmueslie.openevent.nullIfBlank
import kotlinx.serialization.Serializable

@Serializable
data class MemberSearchEntryData(
    var id: String,
    var groupId: Long,
    var accountId: Long,
    var role: MemberRole,
    var status: MemberStatus,
    var note: String,

    var name: String,
    var firstName: String,
    var lastName: String,

    var email: String?,
    var phone: String?,
    var mobile: String?,
    var shareEmail: Boolean,
    var sharePhone: Boolean,
) {
    fun convert(groupTitle: String): MemberSearchEntry {
        return MemberSearchEntry(
            id,
            groupId,
            groupTitle,
            accountId,
            role,
            status,
            note,
            name,
            firstName,
            lastName,
            email ?: "",
            phone ?: "",
            mobile ?: "",
            shareEmail,
            sharePhone,
        )
    }

    companion object {
        fun create(member: Member, account: Account, profile: Profile?): MemberSearchEntryData {
            return MemberSearchEntryData(
                member.id.toString(),
                member.groupId,
                member.accountId,
                member.role,
                member.status,
                member.note,

                account.name,
                profile?.firstName ?: account.name,
                profile?.lastName ?: account.name,

                profile?.email.nullIfBlank(),
                profile?.phone.nullIfBlank(),
                profile?.mobile.nullIfBlank(),
                member.shareEmail,
                member.sharePhone,
            )
        }
    }
}
