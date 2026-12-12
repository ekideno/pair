package com.ekideno.pair.data.lesson

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.ekideno.pair.data.json.LessonFileDto
import com.ekideno.pair.data.model.LessonFile
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID

object LessonFileRepository {

    private const val DIR_NAME = "lesson_files"

    private lateinit var database: AppDatabase

    fun init(context: Context) {
        if (!::database.isInitialized) {
            database = LessonRepository.database
        }
        dir(context).mkdirs()
    }

    private fun dir(context: Context): File = File(context.filesDir, DIR_NAME)

    fun observeBySubject(subject: String): Flow<List<LessonFile>> =
        database.lessonFileDao().observeBySubject(subject)

    suspend fun getBySubject(subject: String): List<LessonFile> =
        database.lessonFileDao().getBySubject(subject)

    suspend fun getAll(): List<LessonFile> = database.lessonFileDao().getAll()

    suspend fun insert(file: LessonFile): Long = database.lessonFileDao().insert(file)

    suspend fun delete(context: Context, file: LessonFile) {
        database.lessonFileDao().delete(file)
        File(dir(context), file.storedName).delete()
    }

    suspend fun clear(context: Context) {
        database.lessonFileDao().clear()
        dir(context).listFiles()?.forEach { it.delete() }
    }

    /** Copies bytes from [uri] into app storage and returns the inserted record. */
    suspend fun storeFile(context: Context, subject: String, uri: Uri): LessonFile {
        val storedName = "${UUID.randomUUID()}_${sanitize(displayName(context, uri))}"
        val total = context.contentResolver.openInputStream(uri)?.use { input ->
            File(dir(context), storedName).outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: 0L
        val file = LessonFile(
            subject = subject,
            fileName = displayName(context, uri),
            storedName = storedName,
            mimeType = context.contentResolver.getType(uri),
            sizeBytes = total
        )
        insert(file)
        return file
    }

    fun readFile(context: Context, file: LessonFile): ByteArray? {
        val target = File(dir(context), file.storedName)
        return if (target.exists()) target.readBytes() else null
    }

    fun fileHandle(context: Context, file: LessonFile): File = File(dir(context), file.storedName)

    fun toDto(context: Context, file: LessonFile): LessonFileDto {
        val bytes = readFile(context, file)
        return LessonFileDto(
            subject = file.subject,
            fileName = file.fileName,
            mimeType = file.mimeType,
            sizeBytes = file.sizeBytes,
            data = if (bytes != null) Base64.encodeToString(bytes, Base64.NO_WRAP) else ""
        )
    }

    /** Writes a decoded DTO into app storage and inserts the record. */
    suspend fun importDto(context: Context, dto: LessonFileDto): LessonFile {
        val bytes = if (dto.data.isNotEmpty()) {
            Base64.decode(dto.data, Base64.NO_WRAP)
        } else {
            null
        }
        val storedName = "${UUID.randomUUID()}_${sanitize(dto.fileName)}"
        if (bytes != null) {
            File(dir(context), storedName).writeBytes(bytes)
        }
        val file = LessonFile(
            subject = dto.subject,
            fileName = dto.fileName,
            storedName = storedName,
            mimeType = dto.mimeType,
            sizeBytes = dto.sizeBytes.takeIf { it > 0 } ?: (bytes?.size?.toLong() ?: 0L)
        )
        insert(file)
        return file
    }

    private fun displayName(context: Context, uri: Uri): String {
        val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
        return name ?: "file"
    }

    private fun sanitize(name: String): String =
        name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "file" }
}