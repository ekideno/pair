package com.ekideno.pair.data.lesson

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ekideno.pair.data.model.LessonFile
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonFileDao {

    @Query("SELECT * FROM lesson_files WHERE subject = :subject ORDER BY addedAt DESC")
    fun observeBySubject(subject: String): Flow<List<LessonFile>>

    @Query("SELECT * FROM lesson_files WHERE subject = :subject ORDER BY addedAt DESC")
    suspend fun getBySubject(subject: String): List<LessonFile>

    @Query("SELECT * FROM lesson_files ORDER BY addedAt DESC")
    suspend fun getAll(): List<LessonFile>

    @Query("SELECT DISTINCT subject FROM lesson_files ORDER BY subject")
    suspend fun getAllSubjects(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(file: LessonFile): Long

    @Delete
    suspend fun delete(file: LessonFile)

    @Query("DELETE FROM lesson_files WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM lesson_files")
    suspend fun clear()
}