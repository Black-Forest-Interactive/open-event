package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.module.group.invitation.api.GroupInvitation
import java.time.LocalDateTime

data class GroupInvitationLink(
    val token: String,
    val expires: LocalDateTime,
) {
    companion object {
        fun create(invitation: GroupInvitation) = GroupInvitationLink(invitation.token, invitation.expires)
    }
}
