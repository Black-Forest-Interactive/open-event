package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility

data class KidsGroupInfo(
    val groupId: Long,
    val title: String,
    val minAge: Int,
    val maxAge: Int,
    val room: KidsRoomInfo?,
    val responsibilities: List<Responsibility>,
    val next: KidsDayInfo?,
    val member: Boolean,
    val canRead: Boolean,
    val canManage: Boolean,
)
