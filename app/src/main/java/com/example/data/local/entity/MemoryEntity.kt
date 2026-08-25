package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memory_items")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val key: String,
    val value: String,
    val category: String = "PREFERENCE", // "PROFILE", "PREFERENCE", "FACT", "ASSISTANT"
    val source: String = "User Voice Command",
    val timestamp: Long = System.currentTimeMillis()
)
