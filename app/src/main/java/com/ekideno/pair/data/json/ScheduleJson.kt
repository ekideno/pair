package com.ekideno.pair.data.json

import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.model.LessonType
import com.ekideno.pair.data.model.WeekType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalTime

@Serializable
data class LessonDto(
    val subject: String,
    val teacher: String? = null,
    val room: String? = null,
    val dayOfWeek: Int,
    val start: String,
    val end: String,
    val weekType: String = WeekType.EVERY.name,
    val type: String = LessonType.OTHER.name
)

@Serializable
data class LessonFileDto(
    val subject: String,
    val fileName: String,
    val mimeType: String? = null,
    val sizeBytes: Long = 0,
    val data: String = ""
)

@Serializable
data class ScheduleExport(
    val version: Int = 2,
    val lessons: List<LessonDto> = emptyList(),
    val files: List<LessonFileDto> = emptyList()
)

object ScheduleJsonCodec {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun toJson(lessons: List<Lesson>): String {
        val dtos = lessons.map { lesson ->
            LessonDto(
                subject = lesson.subject,
                teacher = lesson.teacher,
                room = lesson.room,
                dayOfWeek = lesson.dayOfWeek,
                start = lesson.startTime.toString(),
                end = lesson.endTime.toString(),
                weekType = lesson.weekType.name,
                type = lesson.type.name
            )
        }
        return json.encodeToString(ScheduleExport(lessons = dtos))
    }

    fun encodeFiles(files: List<LessonFileDto>): String =
        json.encodeToString(ScheduleExport(files = files))

    fun toJson(lessons: List<Lesson>, files: List<LessonFileDto>): String {
        val dtos = lessons.map { lesson ->
            LessonDto(
                subject = lesson.subject,
                teacher = lesson.teacher,
                room = lesson.room,
                dayOfWeek = lesson.dayOfWeek,
                start = lesson.startTime.toString(),
                end = lesson.endTime.toString(),
                weekType = lesson.weekType.name,
                type = lesson.type.name
            )
        }
        return json.encodeToString(ScheduleExport(lessons = dtos, files = files))
    }

    fun fromJson(raw: String): List<Lesson> {
        val export = json.decodeFromString<ScheduleExport>(raw)
        return export.lessons.map { dto ->
            Lesson(
                subject = dto.subject,
                teacher = dto.teacher,
                room = dto.room,
                dayOfWeek = dto.dayOfWeek,
                startTime = LocalTime.parse(dto.start),
                endTime = LocalTime.parse(dto.end),
                type = LessonType.entries.firstOrNull { it.name == dto.type } ?: LessonType.OTHER,
                weekType = WeekType.entries.firstOrNull { it.name == dto.weekType } ?: WeekType.EVERY
            )
        }
    }

    fun fromJsonFiles(raw: String): List<LessonFileDto> {
        val export = json.decodeFromString<ScheduleExport>(raw)
        return export.files
    }
}
