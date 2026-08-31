package com.ekideno.pair.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ekideno.pair.data.json.ScheduleJsonCodec
import com.ekideno.pair.data.lesson.LessonRepository
import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.domain.LessonSnapshot
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.domain.WeekHelper
import com.ekideno.pair.widget.PairWidgetUpdater
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class ScheduleUiState(
    val lessons: List<Lesson> = emptyList(),
    val snapshot: LessonSnapshot = LessonSnapshot.empty(),
    val today: LocalDate = LocalDate.now(),
    val upperWeek: Boolean = WeekHelper.isUpperWeek(LocalDate.now())
)

class ScheduleViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    private val _weekOffset = MutableStateFlow(0)
    val weekOffset = _weekOffset.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            LessonRepository.observeAll().collect { lessons ->
                _uiState.update { it.copy(lessons = lessons) }
                recomputeSnapshot()
            }
        }
        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(30_000)
                if (_uiState.value.lessons.isNotEmpty()) recomputeSnapshot()
            }
        }
    }

    private fun recomputeSnapshot() {
        val state = _uiState.value
        val dayLessons = ScheduleManager.lessonsForDay(state.lessons, LocalDate.now())
        _uiState.update {
            it.copy(snapshot = ScheduleManager.snapshot(dayLessons, LocalTime.now()))
        }
    }

    fun refresh() {
        recomputeSnapshot()
    }

    fun setWeekOffset(offset: Int) {
        _weekOffset.value = offset
    }

    fun weekLabel(): String {
        val date = LocalDate.now().plusDays(_weekOffset.value * 7L)
        return if (WeekHelper.isUpperWeek(date)) "Верхняя неделя" else "Нижняя неделя"
    }

    fun exportJson(): String = ScheduleJsonCodec.toJson(_uiState.value.lessons)

    fun importJson(raw: String): Boolean {
        return try {
            val lessons = ScheduleJsonCodec.fromJson(raw)
            viewModelScope.launch {
                LessonRepository.clear()
                lessons.forEach { LessonRepository.insert(it) }
                PairWidgetUpdater.refresh(getApplication())
                _messages.emit("Импортировано пар: ${lessons.size}")
            }
            true
        } catch (e: Exception) {
            viewModelScope.launch { _messages.emit("Ошибка импорта: ${e.message}") }
            false
        }
    }

    fun deleteLesson(lesson: Lesson) {
        viewModelScope.launch {
            LessonRepository.delete(lesson)
            PairWidgetUpdater.refresh(getApplication())
        }
    }

    fun duplicateLesson(lesson: Lesson) {
        viewModelScope.launch {
            LessonRepository.insert(lesson.copy(id = 0))
            PairWidgetUpdater.refresh(getApplication())
        }
    }

    fun emitMessage(message: String) {
        viewModelScope.launch { _messages.emit(message) }
    }
}
