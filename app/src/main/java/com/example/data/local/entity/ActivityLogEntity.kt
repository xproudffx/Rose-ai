package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val actionName: String,
    val actionDetails: String,
    val status: String, // "SUCCESS", "FAILED", "CONFIRMED", "PENDING"
    val timestamp: Long = System.currentTimeMillis(),
    val resultSummary: String = ""
)
