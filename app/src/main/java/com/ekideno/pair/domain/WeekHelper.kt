package com.ekideno.pair.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

object WeekHelper {

    /**
     * Weeks are classified as "upper" (верхняя) or "lower" (нижняя).
     * The first week of September (the week containing September 1) of the current
     * academic year is the upper week, alternating from there.
     */
    fun isUpperWeek(date: LocalDate): Boolean {
        val sep1ThisYear = LocalDate.of(date.year, Month.SEPTEMBER, 1)
        val refSept1 = if (!date.isBefore(sep1ThisYear)) sep1ThisYear
        else LocalDate.of(date.year - 1, Month.SEPTEMBER, 1)

        val mondayRef = refSept1.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val mondayDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weeksDiff = ChronoUnit.WEEKS.between(mondayRef, mondayDate)
        return weeksDiff % 2 == 0L
    }

    fun toDayOfWeek(date: LocalDate): Int = date.dayOfWeek.value
}
