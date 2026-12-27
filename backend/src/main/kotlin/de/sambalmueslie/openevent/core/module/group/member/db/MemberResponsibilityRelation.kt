package de.sambalmueslie.openevent.core.module.group.member.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "MemberResponsibility")
@Table(name = "member_responsibility")
data class MemberResponsibilityRelation(
    @Column val memberId: Long,
    @Column val responsibilityId: Long,
)
