package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "mistake_bank")
data class MistakeEntity(
    @PrimaryKey val pointId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chapter_mastery")
data class ChapterMasteryEntity(
    @PrimaryKey val chapter: String,
    val totalAttempts: Int = 0,
    val correctAttempts: Int = 0,
    val lastPracticedAt: Long = System.currentTimeMillis()
)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM mistake_bank ORDER BY addedAt DESC")
    fun observeMistakes(): Flow<List<MistakeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addMistake(entity: MistakeEntity)

    @Query("DELETE FROM mistake_bank WHERE pointId = :pointId")
    suspend fun removeMistake(pointId: String)

    @Query("DELETE FROM mistake_bank")
    suspend fun clearMistakes()

    @Query("SELECT * FROM chapter_mastery")
    fun observeChapterMastery(): Flow<List<ChapterMasteryEntity>>

    @Query("SELECT * FROM chapter_mastery WHERE chapter = :chapter LIMIT 1")
    suspend fun getChapterMastery(chapter: String): ChapterMasteryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapterMastery(entity: ChapterMasteryEntity)

    @Query("DELETE FROM chapter_mastery")
    suspend fun clearChapterMastery()
}

@Database(
    entities = [MistakeEntity::class, ChapterMasteryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sst_map_master.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
