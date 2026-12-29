package de.sambalmueslie.openevent.infrastructure.time

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

private val LOCAL_ZONE = ZoneId.of("Europe/Berlin")

fun TimeProvider.localNow(): LocalDateTime = now().utcToLocal()

fun LocalDateTime.utcToLocal(): LocalDateTime = atOffset(ZoneOffset.UTC).atZoneSameInstant(LOCAL_ZONE).toLocalDateTime()

fun LocalDateTime.localToUtc(): LocalDateTime = atZone(LOCAL_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime()
