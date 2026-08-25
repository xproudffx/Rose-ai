package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "assistant_routines")
data class AssistantRoutineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val triggerPhrase: String,
    val description: String = "",
    val actionsSummary: String = "", // e.g. "Weather -> Morning Briefing -> Open Music"
    val isEnabled: Boolean = true,
    val iconName: String = "routine_morning"
)
