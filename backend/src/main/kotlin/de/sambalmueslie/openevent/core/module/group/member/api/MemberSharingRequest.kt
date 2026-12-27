package de.sambalmueslie.openevent.core.module.group.member.api

data class MemberSharingRequest(
    val sharePhone: Boolean,
    val shareEmail: Boolean,
    val shareBirthday: Boolean = false,
)
