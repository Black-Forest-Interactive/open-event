package de.sambalmueslie.openevent.core.module.group.invitation.db

import de.sambalmueslie.openevent.core.module.group.invitation.api.GroupInvitation
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "GroupInvitation")
@Table(name = "group_invitation")
data class GroupInvitationData(
    @Id val groupId: Long,
    @Column val token: String,
    @Column val accountId: Long,
    @Column val created: LocalDateTime,
    @Column val expires: LocalDateTime,
) {
    fun convert() = GroupInvitation(groupId, token, accountId, created, expires)
}
