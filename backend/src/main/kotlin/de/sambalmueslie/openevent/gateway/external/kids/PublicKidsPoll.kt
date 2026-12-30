package de.sambalmueslie.openevent.gateway.external.kids

data class PublicKidsPoll(
    val title: String,
    val services: List<PublicKidsPollService>,
)
