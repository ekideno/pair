package com.ekideno.pair

import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.model.LessonType
import com.ekideno.pair.data.model.WeekType
import com.ekideno.pair.domain.LessonState
import com.ekideno.pair.domain.ScheduleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ScheduleManagerTest {

    private val math = Lesson(
        subject = "Математика",
        dayOfWeek = 1,
        startTime = LocalTime.of(8, 30),
        endTime = LocalTime.of(10, 0),
        type = LessonType.LECTURE,
        weekType = WeekType.EVERY
    )

    private val programming = Lesson(
        subject = "Программирование",
        dayOfWeek = 1,
        startTime = LocalTime.of(10, 10),
        endTime = LocalTime.of(11, 40),
        type = LessonType.LECTURE,
        weekType = WeekType.EVERY
    )

    private val db = Lesson(
        subject = "Базы данных",
        dayOfWeek = 1,
        startTime = LocalTime.of(12, 0),
        endTime = LocalTime.of(13, 30),
        type = LessonType.LAB,
        weekType = WeekType.EVERY
    )

    private val lessons = listOf(math, programming, db)

    @Test
    fun `before first lesson`() {
        val snap = ScheduleManager.snapshot(lessons, LocalTime.of(8, 0))
        assertEquals(LessonState.BEFORE_LESSON, snap.state)
        assertEquals("Математика", snap.nextLesson?.subject)
    }

    @Test
    fun `current lesson with progress`() {
        // 10:55 -> 45 of 90 minutes
        val snap = ScheduleManager.snapshot(lessons, LocalTime.of(10, 55))
        assertEquals(LessonState.CURRENT_LESSON, snap.state)
        assertEquals("Программирование", snap.currentLesson?.subject)
        assertEquals(0.5f, snap.progress, 0.01f)
        assertEquals("Базы данных", snap.nextLesson?.subject)
    }

    @Test
    fun `gap between lessons is FINISHED`() {
        val snap = ScheduleManager.snapshot(lessons, LocalTime.of(11, 50))
        assertEquals(LessonState.FINISHED, snap.state)
        assertEquals("Базы данных", snap.nextLesson?.subject)
    }

    @Test
    fun `after last lesson`() {
        val snap = ScheduleManager.snapshot(lessons, LocalTime.of(14, 0))
        assertEquals(LessonState.NEXT_LESSON, snap.state)
        assertEquals(null, snap.currentLesson)
        assertEquals(null, snap.nextLesson)
    }

    @Test
    fun `week type filtering upper-lower`() {
        val date = java.time.LocalDate.of(2026, 9, 7) // Monday
        val day = date.dayOfWeek.value
        val upper = Lesson(
            subject = "Верхняя",
            dayOfWeek = day,
            startTime = LocalTime.of(9, 0),
            endTime = LocalTime.of(10, 0),
            type = LessonType.OTHER,
            weekType = WeekType.UPPER
        )
        val lower = Lesson(
            subject = "Нижняя",
            dayOfWeek = day,
            startTime = LocalTime.of(10, 0),
            endTime = LocalTime.of(11, 0),
            type = LessonType.OTHER,
            weekType = WeekType.LOWER
        )
        val isUpper = com.ekideno.pair.domain.WeekHelper.isUpperWeek(date)
        val filtered = ScheduleManager.lessonsForDay(listOf(upper, lower), date)
        assertEquals(1, filtered.size)
        assertEquals(if (isUpper) "Верхняя" else "Нижняя", filtered.first().subject)
    }

    @Test
    fun `first week of september is upper`() {
        // The week containing September 1 2026 is the upper week.
        assertTrue(com.ekideno.pair.domain.WeekHelper.isUpperWeek(java.time.LocalDate.of(2026, 9, 1)))
    }
}
