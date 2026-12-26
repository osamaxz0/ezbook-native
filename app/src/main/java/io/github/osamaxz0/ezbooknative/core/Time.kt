package io.github.osamaxz0.ezbooknative.core

import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.Instant

object Time {
    val zone: ZoneId = ZoneId.systemDefault()
    fun offsetMinutes(): Int = zone.rules.getOffset(Instant.now()).totalSeconds / 60
    fun headerOffset(): String = offsetMinutes().toString()
    fun zoneName(): String = zone.id
    fun nowEpoch(): Long = Instant.now().epochSecond
    fun todayDateStr(): String = ZonedDateTime.now().toLocalDate().toString()
}