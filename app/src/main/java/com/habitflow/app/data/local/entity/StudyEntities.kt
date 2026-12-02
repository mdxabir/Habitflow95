package com.habitflow.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tes_records",
    indices = [
        Index(value = ["date"]),
        Index(value = ["subjectName"])
    ]
)
data class TESRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectName: String,
    val chapterTopic: String = "",
    val date: String, // yyyy-MM-dd
    val durationHours: Int,
    val durationMinutes: Int,
    val totalMinutes: Int = durationHours * 60 + durationMinutes,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sly_books")
data class SLYBookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookName: String,
    val totalPages: Int? = null,
    val pagesRead: Int = 0,
    val status: String = BookStatus.IN_PROGRESS, // IN_PROGRESS, COMPLETED
    val lastReadingDate: String? = null,
    val completedDate: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sly_reading_logs",
    foreignKeys = [
        ForeignKey(
            entity = SLYBookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookId"]),
        Index(value = ["date"])
    ]
)
data class SLYReadingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val date: String,
    val pagesRead: Int,
    val chapterTopic: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "etc_books")
data class ETCBookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookName: String,
    val totalPages: Int? = null,
    val pagesRead: Int = 0,
    val status: String = BookStatus.IN_PROGRESS, // IN_PROGRESS, COMPLETED
    val lastReadingDate: String? = null,
    val completedDate: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "etc_reading_logs",
    foreignKeys = [
        ForeignKey(
            entity = ETCBookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookId"]),
        Index(value = ["date"])
    ]
)
data class ETCReadingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val date: String,
    val pagesRead: Int,
    val chapterTopic: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quran_records",
    indices = [Index(value = ["date"])]
)
data class QuranRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val surahName: String,
    val startingAyat: Int? = null,
    val endingAyat: Int? = null,
    val totalAyat: Int,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "hadith_records",
    indices = [Index(value = ["date"])]
)
data class HadithRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val bookName: String,
    val chapterTopic: String = "",
    val hadithCount: Int,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

object BookStatus {
    const val IN_PROGRESS = "IN_PROGRESS"
    const val COMPLETED = "COMPLETED"
}
