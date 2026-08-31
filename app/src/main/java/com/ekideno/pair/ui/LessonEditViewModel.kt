package com.ekideno.pair.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ekideno.pair.data.lesson.LessonRepository
import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.model.LessonType
import com.ekideno.pair.data.model.WeekType
import com.ekideno.pair.domain.PairSlots
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class LessonFormState(
    val subject: String = "",
    val teacher: String = "",
    val room: String = "",
    val dayOfWeek: Int = 1,
    val start: String = "10:10",
    val end: String = "11:40",
    val type: LessonType = LessonType.LECTURE,
    val weekType: WeekType = WeekType.EVERY,
    val pairNumber: Int? = null
) {
    companion object {
        private val fmt = DateTimeFormatter.ofPattern("HH:mm")

        fun parse(s: String): LocalTime? = runCatching { LocalTime.parse(s, fmt) }.getOrNull()

        fun format(t: LocalTime): String = t.format(fmt)
    }

    fun durationOk(): Boolean {
        val s = parse(start) ?: return false
        val e = parse(end) ?: return false
        return !e.isBefore(s)
    }

    fun isValid(): Boolean {
        if (subject.isBlank()) return false
        return if (pairNumber != null) PairSlots.rangeFor(pairNumber) != null else durationOk()
    }
}

class LessonEditViewModel(
    private val lessonId: Long,
    private val duplicateBaseId: Long
) : ViewModel() {

    private val _formState = MutableStateFlow(LessonFormState())
    val formState = _formState.asStateFlow()

    val isEditing: Boolean = lessonId != 0L

    private var original: Lesson? = null

    init {
        viewModelScope.launch {
            val base: Lesson? = when {
                lessonId != 0L -> LessonRepository.getById(lessonId)
                duplicateBaseId != 0L -> LessonRepository.getById(duplicateBaseId)
                else -> null
            }
            original = if (lessonId != 0L) base else null
            _formState.value = base?.toForm() ?: LessonFormState()
        }
    }

    fun update(transform: (LessonFormState) -> LessonFormState) {
        _formState.value = transform(_formState.value)
    }

    fun save(onSaved: () -> Unit) {
        val s = _formState.value
        if (!s.isValid()) return
        val id = if (lessonId != 0L) lessonId else 0L
        val startTime: LocalTime
        val endTime: LocalTime
        if (s.pairNumber != null) {
            val slot = PairSlots.rangeFor(s.pairNumber)
                ?: throw IllegalStateException("Invalid pair number ${s.pairNumber}")
            startTime = slot.start
            endTime = slot.end
        } else {
            startTime = LessonFormState.parse(s.start)!!
            endTime = LessonFormState.parse(s.end)!!
        }
        val lesson = Lesson(
            id = id,
            subject = s.subject.trim(),
            teacher = s.teacher.trim().ifBlank { null },
            room = s.room.trim().ifBlank { null },
            dayOfWeek = s.dayOfWeek,
            startTime = startTime,
            endTime = endTime,
            type = s.type,
            weekType = s.weekType
        )
        viewModelScope.launch {
            if (id != 0L) LessonRepository.update(lesson) else LessonRepository.insert(lesson)
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val lesson = original ?: return
        viewModelScope.launch {
            LessonRepository.delete(lesson)
            onDeleted()
        }
    }

    private fun Lesson.toForm(): LessonFormState = LessonFormState(
        subject = subject,
        teacher = teacher ?: "",
        room = room ?: "",
        dayOfWeek = dayOfWeek,
        start = LessonFormState.format(startTime),
        end = LessonFormState.format(endTime),
        type = type,
        weekType = weekType,
        pairNumber = PairSlots.slotFor(startTime, endTime)
    )

    companion object {
        fun factory(lessonId: Long = 0L, duplicateBaseId: Long = 0L) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                LessonEditViewModel(lessonId, duplicateBaseId) as T
        }
    }
}
