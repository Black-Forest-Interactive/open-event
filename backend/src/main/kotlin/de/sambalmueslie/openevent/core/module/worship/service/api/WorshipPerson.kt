package de.sambalmueslie.openevent.core.module.worship.service.api

data class WorshipPerson(
    val id: Long,
    val serviceId: Long,
    val task: String,
    val accountId: Long?,
    val name: String,
)
