package de.sambalmueslie.openevent.gateway.portal.kids

data class KidsPollInfo(
    val title: String,
    val services: List<KidsPollServiceInfo>,
    val askable: Int,
    val unnotified: Int,
    val canManage: Boolean,
)
