package com.ekideno.pair.widget

import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.domain.LessonSnapshot
import com.ekideno.pair.domain.LessonState
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** High-level state a Pair widget renders, derived from the shared schedule layer. */
enum class WidgetMode { CURRENT, BREAK, NEXT, FINISHED }

/** Position of a single lesson inside the day list (used by the large view). */
enum class WidgetLessonStatus { PASSED, CURRENT, UPCOMING }

data class PairWidgetState(
    val mode: WidgetMode,
    val currentLesson: Lesson? = null,
    val nextLesson: Lesson? = null,
    val progress: Float? = null,
    val remainingMinutes: Long? = null,
    val dayLessons: List<Lesson> = emptyList(),
    val now: LocalTime
) {

    fun lessonStatus(lesson: Lesson): WidgetLessonStatus = when {
        currentLesson?.id == lesson.id -> WidgetLessonStatus.CURRENT
        lesson.endTime.isAfter(now) -> WidgetLessonStatus.UPCOMING
        else -> WidgetLessonStatus.PASSED
    }

    companion object {

        private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

        fun formatTime(time: LocalTime): String = time.format(timeFmt)

        /**
         * Maps the domain [LessonSnapshot] to widget state. The large view still
         * needs the whole day list and the current clock time, which the snapshot
         * does not carry, so both are passed in.
         */
        fun from(snapshot: LessonSnapshot, dayLessons: List<Lesson>, now: LocalTime): PairWidgetState {
            val sorted = dayLessons.sortedBy { it.startTime }
            if (sorted.isEmpty()) {
                return PairWidgetState(
                    mode = WidgetMode.FINISHED,
                    dayLessons = emptyList(),
                    now = now
                )
            }
            val mode = when {
                snapshot.state == LessonState.CURRENT_LESSON && snapshot.currentLesson != null ->
                    WidgetMode.CURRENT
                snapshot.inBreak -> WidgetMode.BREAK
                snapshot.nextLesson != null -> WidgetMode.NEXT
                else -> WidgetMode.FINISHED
            }
            return PairWidgetState(
                mode = mode,
                currentLesson = snapshot.currentLesson,
                nextLesson = snapshot.nextLesson,
                progress = when (mode) {
                    WidgetMode.CURRENT -> snapshot.progress
                    WidgetMode.BREAK -> snapshot.breakProgress
                    else -> null
                },
                remainingMinutes = when (mode) {
                    WidgetMode.CURRENT -> snapshot.minutesRemaining
                    WidgetMode.BREAK -> snapshot.minutesUntilNext
                    WidgetMode.NEXT -> snapshot.minutesUntilNext
                    WidgetMode.FINISHED -> null
                },
                dayLessons = sorted,
                now = now
            )
        }
    }
}