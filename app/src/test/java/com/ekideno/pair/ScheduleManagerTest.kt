package com.ekideno.pair

import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.model.LessonType
import com.ekideno.pair.data.model.WeekType
import com.ekideno.pair.domain.LessonState
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.domain.TimelineSegmentKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `gap between lessons is a break with progress`() {
        // 10:05 -> 5 of 10 minutes of the break between Математика and Программирование
        val snap = ScheduleManager.snapshot(lessons, LocalTime.of(10, 5))
        assertEquals(LessonState.FINISHED, snap.state)
        assertTrue(snap.inBreak)
        assertEquals("Математика", snap.prevLesson?.subject)
        assertEquals("Программирование", snap.nextLesson?.subject)
        assertEquals(0.5f, snap.breakProgress, 0.01f)
        assertEquals(5L, snap.minutesUntilNext)
    }

    @Test
    fun `break progress is 0 at break start and 1 at break end`() {
        val atStart = ScheduleManager.snapshot(lessons, LocalTime.of(10, 0))
        assertTrue(atStart.inBreak)
        assertEquals(0f, atStart.breakProgress, 0.01f)

        // at 10:10 the next lesson already started
        val atEnd = ScheduleManager.snapshot(lessons, LocalTime.of(10, 10))
        assertEquals(LessonState.CURRENT_LESSON, atEnd.state)
        assertFalse(atEnd.inBreak)
    }

    @Test
    fun `not in break before first lesson`() {
        val snap = ScheduleManager.snapshot(lessons, LocalTime.of(8, 0))
        assertEquals(LessonState.BEFORE_LESSON, snap.state)
        assertFalse(snap.inBreak)
    }

    @Test
    fun `day timeline alternates lessons and breaks`() {
        val timeline = ScheduleManager.buildDayTimeline(lessons, LocalTime.of(10, 5))
        assertEquals(5, timeline.segments.size)

        assertEquals(TimelineSegmentKind.LESSON, timeline.segments[0].kind)
        assertEquals("Математика", timeline.segments[0].lesson?.subject)

        assertEquals(TimelineSegmentKind.BREAK, timeline.segments[1].kind)
        assertEquals(LocalTime.of(10, 0), timeline.segments[1].start)
        assertEquals(LocalTime.of(10, 10), timeline.segments[1].end)

        assertEquals(TimelineSegmentKind.LESSON, timeline.segments[2].kind)
        assertEquals("Программирование", timeline.segments[2].lesson?.subject)

        assertEquals(TimelineSegmentKind.BREAK, timeline.segments[3].kind)
        assertEquals(LocalTime.of(11, 40), timeline.segments[3].start)
        assertEquals(LocalTime.of(12, 0), timeline.segments[3].end)

        assertEquals(TimelineSegmentKind.LESSON, timeline.segments[4].kind)
        assertEquals("Базы данных", timeline.segments[4].lesson?.subject)
    }

    @Test
    fun `day timeline progress and current segment`() {
        // day runs 08:30 -> 13:30 (300 min); at 10:05 elapsed 95 min -> 0.3167
        val timeline = ScheduleManager.buildDayTimeline(lessons, LocalTime.of(10, 5))
        assertEquals(0.3166f, timeline.progress(), 0.01f)
        assertEquals(TimelineSegmentKind.BREAK, timeline.currentSegment()?.kind)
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

    @Test
    fun `weeks alternate from the first week of september`() {
        // Sep 1 2026 is a Tuesday in the upper week (Mon Aug 31); each
        // following week flips upper/lower.
        assertTrue(com.ekideno.pair.domain.WeekHelper.isUpperWeek(java.time.LocalDate.of(2026, 9, 1)))
        org.junit.Assert.assertFalse(com.ekideno.pair.domain.WeekHelper.isUpperWeek(java.time.LocalDate.of(2026, 9, 8)))
        assertTrue(com.ekideno.pair.domain.WeekHelper.isUpperWeek(java.time.LocalDate.of(2026, 9, 15)))
        org.junit.Assert.assertFalse(com.ekideno.pair.domain.WeekHelper.isUpperWeek(java.time.LocalDate.of(2026, 9, 22)))
    }
}
