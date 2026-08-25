package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.ActivityDao
import com.example.data.local.dao.ChatDao
import com.example.data.local.dao.MemoryDao
import com.example.data.local.dao.NoteDao
import com.example.data.local.dao.ReminderDao
import com.example.data.local.dao.RoutineDao
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.AssistantRoutineEntity
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.MemoryEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.ReminderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ChatMessageEntity::class,
        MemoryEntity::class,
        NoteEntity::class,
        ReminderEntity::class,
        ActivityLogEntity::class,
        AssistantRoutineEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun memoryDao(): MemoryDao
    abstract fun noteDao(): NoteDao
    abstract fun reminderDao(): ReminderDao
    abstract fun activityDao(): ActivityDao
    abstract fun routineDao(): RoutineDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rose_ai_database"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Seed default assistant routines and welcoming memory
                            CoroutineScope(Dispatchers.IO).launch {
                                val database = getInstance(context)
                                database.routineDao().insertRoutines(
                                    listOf(
                                        AssistantRoutineEntity(
                                            name = "Good Morning Briefing",
                                            triggerPhrase = "Good morning Rose",
                                            description = "Gives today's weather, upcoming reminders, and inspiring news.",
                                            actionsSummary = "Weather -> Reminders -> Daily Quote",
                                            isEnabled = true,
                                            iconName = "wb_sunny"
                                        ),
                                        AssistantRoutineEntity(
                                            name = "Focus & Study Mode",
                                            triggerPhrase = "Rose, focus mode",
                                            description = "Sets a 25-minute Pomodoro timer and opens study notes.",
                                            actionsSummary = "25m Timer -> Open Notes",
                                            isEnabled = true,
                                            iconName = "psychology"
                                        ),
                                        AssistantRoutineEntity(
                                            name = "Good Night Routine",
                                            triggerPhrase = "Good night Rose",
                                            description = "Checks alarms for tomorrow and provides restful evening thoughts.",
                                            actionsSummary = "Check Alarms -> Tomorrow Schedule",
                                            isEnabled = true,
                                            iconName = "bedtime"
                                        )
                                    )
                                )
                                database.noteDao().insertNote(
                                    NoteEntity(
                                        title = "Welcome to ROSE AI ✨",
                                        content = "ROSE AI is your advanced voice & personal AI assistant.\n\nTry commands like:\n• 'Rose, set an alarm for 7 AM'\n• 'Remind me to call Ali at 5 PM'\n• 'What is the weather today?'\n• 'Rose, remember that I like science fiction'\n• 'Open YouTube and search piano music'",
                                        category = "Getting Started",
                                        isPinned = true,
                                        colorTag = "#FF2A7A"
                                    )
                                )
                                database.memoryDao().insertMemory(
                                    MemoryEntity(
                                        key = "Assistant Name",
                                        value = "ROSE AI (Responsive Omniscient Smart Entity)",
                                        category = "ASSISTANT",
                                        source = "System Default"
                                    )
                                )
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
