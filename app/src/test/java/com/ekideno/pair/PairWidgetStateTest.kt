package com.ekideno.pair

import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.model.LessonType
import com.ekideno.pair.data.model.WeekType
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.widget.PairWidgetState
import com.ekideno.pair.widget.WidgetLessonStatus
import com.ekideno.pair.widget.WidgetMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PairWidgetStateTest {

    private val math = Lesson(
        id = 1,
        subject = "Математика",
        dayOfWeek = 1,
        startTime = LocalTime.of(8, 30),
        endTime = LocalTime.of(10, 0),
        type = LessonType.LECTURE,
        weekType = WeekType.EVERY
    )

    private val programming = Lesson(
        id = 2,
        subject = "Программирование",
        dayOfWeek = 1,
        startTime = LocalTime.of(10, 10),
        endTime = LocalTime.of(11, 40),
        type = LessonType.LECTURE,
        weekType = WeekType.EVERY
    )

    private val db = Lesson(
        id = 3,
        subject = "Базы данных",
        dayOfWeek = 1,
        startTime = LocalTime.of(12, 0),
        endTime = LocalTime.of(13, 30),
        type = LessonType.LAB,
        weekType = WeekType.EVERY
    )

    private val lessons = listOf(math, programming, db)

    private fun stateAt(time: LocalTime) = PairWidgetState.from(
        ScheduleManager.snapshot(lessons, time),
        ScheduleManager.lessonsForDay(lessons, LocalDate.of(2026, 9, 7)),
        time
    )

    @Test
    fun `current lesson maps to CURRENT with progress and remaining minutes`() {
        val state = stateAt(LocalTime.of(10, 55))
        assertEquals(WidgetMode.CURRENT, state.mode)
        assertEquals(programming, state.currentLesson)
        assertEquals(db, state.nextLesson)
        assertEquals(0.5f, state.progress ?: -1f, 0.01f)
        assertEquals(45L, state.remainingMinutes)
    }

    @Test
    fun `gap maps to BREAK with break progress`() {
        val state = stateAt(LocalTime.of(10, 5))
        assertEquals(WidgetMode.BREAK, state.mode)
        assertEquals(programming, state.nextLesson)
        assertEquals(0.5f, state.progress ?: -1f, 0.01f)
        assertEquals(5L, state.remainingMinutes)
    }

    @Test
    fun `before first lesson maps to NEXT`() {
        val state = stateAt(LocalTime.of(8, 0))
        assertEquals(WidgetMode.NEXT, state.mode)
        assertEquals(math, state.nextLesson)
        assertNull(state.currentLesson)
        assertEquals(30L, state.remainingMinutes)
        assertNull(state.progress)
    }

    @Test
    fun `after last lesson maps to FINISHED`() {
        val state = stateAt(LocalTime.of(14, 0))
        assertEquals(WidgetMode.FINISHED, state.mode)
        assertNull(state.currentLesson)
        assertNull(state.nextLesson)
        assertNull(state.remainingMinutes)
    }

    @Test
    fun `empty day maps to FINISHED`() {
        val state = PairWidgetState.from(
            ScheduleManager.snapshot(emptyList(), LocalTime.of(10, 0)),
            emptyList(),
            LocalTime.of(10, 0)
        )
        assertEquals(WidgetMode.FINISHED, state.mode)
        assertEquals(emptyList<Lesson>(), state.dayLessons)
    }

    @Test
    fun `day lessons are sorted by start time`() {
        val state = stateAt(LocalTime.of(10, 55))
        assertEquals(listOf(math, programming, db), state.dayLessons)
    }

    @Test
    fun `lesson status is CURRENT for in-progress and UPCOMING before start`() {
        val state = stateAt(LocalTime.of(10, 55))
        assertEquals(WidgetLessonStatus.CURRENT, state.lessonStatus(programming))
        assertEquals(WidgetLessonStatus.UPCOMING, state.lessonStatus(db))
    }

    @Test
    fun `lesson status is PASSED after end`() {
        val state = stateAt(LocalTime.of(10, 55))
        assertEquals(WidgetLessonStatus.PASSED, state.lessonStatus(math))
    }

    @Test
    fun `format time uses HH mm`() {
        assertEquals("08:30", PairWidgetState.formatTime(LocalTime.of(8, 30)))
        assertEquals("21:05", PairWidgetState.formatTime(LocalTime.of(21, 5)))
    }
}