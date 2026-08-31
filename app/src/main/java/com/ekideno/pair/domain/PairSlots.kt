package com.ekideno.pair.domain

import java.time.LocalTime

/**
 * Фиксированные слоты пар по номеру (базовое расписание колледжа/университета).
 */
object PairSlots {

    data class Slot(val number: Int, val start: LocalTime, val end: LocalTime)

    val slots: List<Slot> = listOf(
        Slot(1, LocalTime.of(8, 0), LocalTime.of(9, 35)),
        Slot(2, LocalTime.of(9, 55), LocalTime.of(11, 30)),
        Slot(3, LocalTime.of(11, 50), LocalTime.of(13, 25)),
        Slot(4, LocalTime.of(13, 45), LocalTime.of(15, 20)),
        Slot(5, LocalTime.of(15, 30), LocalTime.of(17, 5)),
        Slot(6, LocalTime.of(17, 15), LocalTime.of(18, 50))
    )

    /** Номер слота, которому соответствует время (null, если время не совпадает ни с одним слотом). */
    fun slotFor(start: LocalTime, end: LocalTime): Int? =
        slots.firstOrNull { it.start == start && it.end == end }?.number

    fun rangeFor(number: Int): Slot? = slots.firstOrNull { it.number == number }
}
