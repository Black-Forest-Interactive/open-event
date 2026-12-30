package de.sambalmueslie.openevent.core.module.worship.service.api

data class WorshipPersonChangeRequest(
    val id: Long? = null,
    val task: String,
    val accountId: Long? = null,
    val name: String = "",
)
