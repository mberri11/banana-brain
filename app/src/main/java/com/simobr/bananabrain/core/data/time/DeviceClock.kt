package com.simobr.bananabrain.core.data.time

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/**
 * System time in the device's *current* zone: if the player changes time zone while the app runs,
 * "today" follows (java.time.Clock.systemDefaultZone() would keep the zone it started with).
 */
class DeviceClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = system(zone)

    override fun instant(): Instant = Instant.ofEpochMilli(millis())

    override fun millis(): Long = System.currentTimeMillis()
}
