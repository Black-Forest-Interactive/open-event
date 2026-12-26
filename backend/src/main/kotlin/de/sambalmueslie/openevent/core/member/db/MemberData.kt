package de.sambalmueslie.openevent.core.member.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.member.api.Member
import de.sambalmueslie.openevent.core.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.member.api.MemberRole
import de.sambalmueslie.openevent.core.member.api.MemberStatus
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Member")
@Table(name = "member")
data class MemberData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var accountId: Long,
    @Column var groupId: Long,

    @Column @Enumerated(EnumType.STRING) var role: MemberRole,
    @Column @Enumerated(EnumType.STRING) var status: MemberStatus,

    @Column var note: String,
    @Column var sharePhone: Boolean,
    @Column var shareEmail: Boolean,
    @Column var addressId: Long?,
    @Column var shareBirthday: Boolean,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(account: Account, group: Group, request: MemberChangeRequest, timestamp: LocalDateTime): MemberData {
            return MemberData(
                0,
                account.id,
                group.id,
                request.role,
                request.status,
                request.note,
                request.sharePhone,
                request.shareEmail,
                request.addressId,
                request.shareBirthday,
                timestamp
            )
        }
    }

    fun convert(): Member {
        return Member(id, accountId, groupId, role, status, note, sharePhone, shareEmail, addressId, shareBirthday, created)
    }

    fun update(request: MemberChangeRequest, timestamp: LocalDateTime): MemberData {
        role = request.role
        status = request.status
        note = request.note
        sharePhone = request.sharePhone
        shareEmail = request.shareEmail
        addressId = request.addressId
        shareBirthday = request.shareBirthday
        updated = timestamp
        return this
    }
}
