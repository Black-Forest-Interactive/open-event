package de.sambalmueslie.openevent.core.module.worship.kids.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "KidsDayReference")
@Table(name = "kids_day_reference")
data class KidsDayReferenceRelation(
    @Column val dayId: Long,
    @Column val referenceId: Long,
    @Column val position: Int,
)
