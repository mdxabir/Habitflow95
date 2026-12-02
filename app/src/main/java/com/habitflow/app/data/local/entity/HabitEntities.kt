package com.habitflow.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String = "check_circle",
    val category: String = "Personal Development",
    val description: String = "",
    val frequency: String = "DAILY", // DAILY, SELECTED_DAYS, WEEKLY
    val selectedDays: String = "1,2,3,4,5,6,7", // ISO DayOfWeek 1=Mon..7=Sun
    val weeklyTargetCount: Int = 7,
    val targetValue: Int? = null,
    val targetUnit: String = "",
    val startDate: String, // yyyy-MM-dd
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId"]),
        Index(value = ["date"]),
        Index(value = ["habitId", "date"], unique = true)
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val date: String, // yyyy-MM-dd
    val completed: Boolean = true,
    val actualValue: Int? = null,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
