package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val triggerTimeMillis: Long,
    val isCompleted: Boolean = false,
    val type: String = "NOTIFICATION", // "ALARM", "TIMER", "NOTIFICATION"
    val repeatRule: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
