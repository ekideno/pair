package com.ekideno.pair.domain

import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.model.WeekType
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class LessonState {
    BEFORE_LESSON,
    CURRENT_LESSON,
    FINISHED,
    NEXT_LESSON
}

enum class TimelineSegmentKind { LESSON, BREAK }

data class TimelineSegment(
    val kind: TimelineSegmentKind,
    val start: LocalTime,
    val end: LocalTime,
    val lesson: Lesson? = null
) {
    val isLesson: Boolean get() = kind == TimelineSegmentKind.LESSON
}

data class DayTimeline(
    val start: LocalTime,
    val end: LocalTime,
    val now: LocalTime,
    val segments: List<TimelineSegment> = emptyList()
) {
    fun progress(): Float {
        val total = Duration.between(start, end).toMillis()
        if (total <= 0) return 0f
        val elapsed = Duration.between(start, now.coerceIn(start, end)).toMillis()
        return (elapsed / total.toFloat()).coerceIn(0f, 1f)
    }

    fun currentSegment(): TimelineSegment? =
        segments.firstOrNull { !now.isBefore(it.start) && now.isBefore(it.end) }
}

data class LessonSnapshot(
    val state: LessonState,
    val currentLesson: Lesson?,
    val nextLesson: Lesson?,
    val progress: Float,
    val minutesRemaining: Long,
    val minutesUntilNext: Long,
    val inBreak: Boolean = false,
    val prevLesson: Lesson? = null,
    val breakProgress: Float = 0f
) {
    companion object {
        fun empty() = LessonSnapshot(
            state = LessonState.NEXT_LESSON,
            currentLesson = null,
            nextLesson = null,
            progress = 0f,
            minutesRemaining = 0,
            minutesUntilNext = 0
        )
    }
}

object ScheduleManager {

    fun lessonsForDay(lessons: List<Lesson>, date: LocalDate): List<Lesson> {
        val upper = WeekHelper.isUpperWeek(date)
        val day = WeekHelper.toDayOfWeek(date)
        return lessons
            .filter { it.dayOfWeek == day && matchesWeek(it.weekType, upper) }
            .sortedBy { it.startTime }
    }

    fun matchesWeek(weekType: WeekType, upperWeek: Boolean): Boolean = when (weekType) {
        WeekType.EVERY -> true
        WeekType.UPPER -> upperWeek
        WeekType.LOWER -> !upperWeek
    }

    /**
     * Computes the schedule snapshot at [now] for the given day.
     */
    fun snapshot(lessons: List<Lesson>, now: LocalTime): LessonSnapshot {
        val sorted = lessons.sortedBy { it.startTime }

        if (sorted.isEmpty()) {
            return LessonSnapshot(LessonState.NEXT_LESSON, null, null, 0f, 0, 0)
        }

        val first = sorted.first()
        val last = sorted.last()

        // Current lesson: start <= now < end
        val current = sorted.firstOrNull { !now.isBefore(it.startTime) && now.isBefore(it.endTime) }

        if (current != null) {
            val idx = sorted.indexOf(current)
            val next = sorted.getOrNull(idx + 1)
            val duration = Duration.between(current.startTime, current.endTime)
            val elapsed = Duration.between(current.startTime, now)
            val progress = if (duration.isZero) 1f else (elapsed.toMillis() / duration.toMillis().toFloat())
                .coerceIn(0f, 1f)
            val remaining = Duration.between(now, current.endTime)
            val untilNext = next?.let { ceilMinute(Duration.between(now, it.startTime)) } ?: 0
            return LessonSnapshot(
                state = LessonState.CURRENT_LESSON,
                currentLesson = current,
                nextLesson = next,
                progress = progress,
                minutesRemaining = ceilMinute(remaining),
                minutesUntilNext = untilNext
            )
        }

        // Before the first lesson
        if (now.isBefore(first.startTime)) {
            return LessonSnapshot(
                state = LessonState.BEFORE_LESSON,
                currentLesson = null,
                nextLesson = first,
                progress = 0f,
                minutesRemaining = 0,
                minutesUntilNext = ceilMinute(Duration.between(now, first.startTime))
            )
        }

        // Gap between lessons: find the next lesson starting after now
        val upcoming = sorted.firstOrNull { it.startTime.isAfter(now) }
        if (upcoming != null) {
            val prev = sorted.lastOrNull { !it.endTime.isAfter(now) }
            val breakProgress = if (prev != null) {
                val breakDuration = Duration.between(prev.endTime, upcoming.startTime)
                if (breakDuration.isZero) 1f else {
                    (Duration.between(prev.endTime, now).toMillis() / breakDuration.toMillis().toFloat())
                        .coerceIn(0f, 1f)
                }
            } else 0f
            return LessonSnapshot(
                state = LessonState.FINISHED,
                currentLesson = null,
                nextLesson = upcoming,
                progress = 0f,
                minutesRemaining = 0,
                minutesUntilNext = ceilMinute(Duration.between(now, upcoming.startTime)),
                inBreak = prev != null,
                prevLesson = prev,
                breakProgress = breakProgress
            )
        }

        // After the last lesson
        return LessonSnapshot(
            state = LessonState.NEXT_LESSON,
            currentLesson = null,
            nextLesson = null,
            progress = 1f,
            minutesRemaining = 0,
            minutesUntilNext = 0
        )
    }

    /**
     * Whole minutes, rounding partial minutes up (e.g. 4:40 -> 5) so a
     * nearly-finished minute isn't under-reported.
     */
    private fun ceilMinute(d: Duration): Long {
        val secs = d.seconds
        return if (secs <= 0) 0 else (secs + 59) / 60
    }

    /**
     * Returns the sequence of transitions (in LocalDateTime) that matter for scheduling
     * given today's lessons and the current time.
     */
    fun nextTransitions(dayLessons: List<Lesson>, now: LocalDateTime): List<LocalDateTime> {
        val today = now.toLocalDate()
        val results = mutableListOf<LocalDateTime>()
        val all = lessonsForDay(dayLessons, today).filter { !it.isMultiDay }

        for (lesson in all) {
            val start = LocalDateTime.of(today, lesson.startTime)
            val end = LocalDateTime.of(today, lesson.endTime)
            if (end.isAfter(now)) results.add(start)
            if (end.isAfter(now)) results.add(end)
        }
        return results.distinct().sorted()
    }

    /**
     * Builds the day timeline: alternating lesson and break segments between the
     * first and the last lesson of the day. Break duration equals the actual gap
     * between consecutive lessons.
     */
    fun buildDayTimeline(dayLessons: List<Lesson>, now: LocalTime): DayTimeline {
        val lessons = dayLessons
            .filter { !it.isMultiDay }
            .sortedBy { it.startTime }
        if (lessons.isEmpty()) return DayTimeline(now, now, now, emptyList())

        val first = lessons.first()
        val last = lessons.last()
        val segments = mutableListOf<TimelineSegment>()
        lessons.forEachIndexed { index, lesson ->
            segments.add(
                TimelineSegment(TimelineSegmentKind.LESSON, lesson.startTime, lesson.endTime, lesson)
            )
            val next = lessons.getOrNull(index + 1) ?: return@forEachIndexed
            if (next.startTime.isAfter(lesson.endTime)) {
                segments.add(
                    TimelineSegment(TimelineSegmentKind.BREAK, lesson.endTime, next.startTime)
                )
            }
        }
        return DayTimeline(first.startTime, last.endTime, now, segments)
    }
}
