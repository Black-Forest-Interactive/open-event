package de.sambalmueslie.openevent.core.platform.module.api

import io.micronaut.serde.annotation.Serdeable

@Serdeable
data class ModuleInfo(
    val key: String,
    val enabled: Boolean
)
