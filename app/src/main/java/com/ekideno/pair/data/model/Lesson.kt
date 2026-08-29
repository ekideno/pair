package com.ekideno.pair.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalTime

enum class LessonType(val label: String) {
    LECTURE("Лекция"),
    PRACTICE("Практика"),
    LAB("Лабораторная"),
    SEMINAR("Семинар"),
    OTHER("Другое")
}

enum class WeekType(val label: String) {
    EVERY("Каждую неделю"),
    UPPER("Верхняя"),
    LOWER("Нижняя")
}

@Entity(tableName = "lessons")
data class Lesson(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val subject: String,
    val teacher: String? = null,
    val room: String? = null,
    val dayOfWeek: Int,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val type: LessonType,
    val weekType: WeekType
) {
    val isMultiDay: Boolean
        get() = endTime.isBefore(startTime)
}
