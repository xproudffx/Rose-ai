package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: String = "default",
    val role: String, // "user", "assistant", "system"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isVoice: Boolean = false,
    val actionType: String? = null, // "CALL", "SMS", "ALARM", "TIMER", "MAPS", "YOUTUBE", "APP", "WEATHER", "NOTE", "REMINDER", "MEMORY"
    val actionPayload: String? = null,
    val actionStatus: String? = null // "EXECUTED", "CONFIRMATION_REQUIRED", "FAILED", "CANCELLED"
)
