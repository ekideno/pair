package com.ekideno.pair.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lesson_files")
data class LessonFile(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val subject: String,
    val fileName: String,
    val storedName: String,
    val mimeType: String? = null,
    val sizeBytes: Long = 0,
    val addedAt: Long = System.currentTimeMillis()
)