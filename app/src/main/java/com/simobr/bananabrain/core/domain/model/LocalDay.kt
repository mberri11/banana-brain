package com.simobr.bananabrain.core.domain.model

import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/** Local calendar date of [timeMs] in the clock's zone. */
fun Clock.localDate(timeMs: Long = millis()): LocalDate = Instant.ofEpochMilli(timeMs).atZone(zone).toLocalDate()

/** Local date as "YYYY-MM-DD" (the Daily Bunch seed and every dateIso field). */
fun Clock.localDateIso(timeMs: Long = millis()): String = localDate(timeMs).toString()
