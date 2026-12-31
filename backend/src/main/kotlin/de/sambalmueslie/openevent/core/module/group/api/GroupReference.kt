package de.sambalmueslie.openevent.core.module.group.api

import de.sambalmueslie.openevent.core.base.reference.api.Reference

data class GroupReference(
    val reference: Reference,
    val published: Boolean,
)
