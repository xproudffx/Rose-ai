package com.example.data.repository

import android.content.Context
import com.example.data.action.ActionParser
import com.example.data.action.ActionType
import com.example.data.action.AssistantAction
import com.example.data.action.RoseAIResponse
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.AssistantRoutineEntity
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.MemoryEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.ReminderEntity
import com.example.data.remote.gemini.GeminiClient
import com.example.data.remote.gemini.GeminiContent
import com.example.data.remote.gemini.GeminiGenerationConfig
import com.example.data.remote.gemini.GeminiPart
import com.example.data.remote.gemini.GeminiRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RoseRepository(private val context: Context) {
    private val database = AppDatabase.getInstance(context)
    private val chatDao = database.chatDao()
    private val memoryDao = database.memoryDao()
    private val noteDao = database.noteDao()
    private val reminderDao = database.reminderDao()
    private val activityDao = database.activityDao()
    private val routineDao = database.routineDao()

    // Database Flows
    val allChatMessages: Flow<List<ChatMessageEntity>> = chatDao.getAllMessages()
    val allMemories: Flow<List<MemoryEntity>> = memoryDao.getAllMemories()
    val allNotes: Flow<List<NoteEntity>> = noteDao.getAllNotes()
    val allReminders: Flow<List<ReminderEntity>> = reminderDao.getAllReminders()
    val allActivityLogs: Flow<List<ActivityLogEntity>> = activityDao.getAllLogs()
    val allRoutines: Flow<List<AssistantRoutineEntity>> = routineDao.getAllRoutines()

    // Notes operations
    fun searchNotes(query: String): Flow<List<NoteEntity>> = noteDao.searchNotes(query)
    suspend fun saveNote(note: NoteEntity): Long = withContext(Dispatchers.IO) { noteDao.insertNote(note) }
    suspend fun updateNote(note: NoteEntity) = withContext(Dispatchers.IO) { noteDao.updateNote(note) }
    suspend fun deleteNote(id: Long) = withContext(Dispatchers.IO) { noteDao.deleteNoteById(id) }

    // Reminders operations
    fun getUpcomingReminders(fromTime: Long = System.currentTimeMillis()): Flow<List<ReminderEntity>> =
        reminderDao.getUpcomingReminders(fromTime)
    suspend fun saveReminder(reminder: ReminderEntity): Long = withContext(Dispatchers.IO) { reminderDao.insertReminder(reminder) }
    suspend fun updateReminder(reminder: ReminderEntity) = withContext(Dispatchers.IO) { reminderDao.updateReminder(reminder) }
    suspend fun setReminderCompleted(id: Long, completed: Boolean) = withContext(Dispatchers.IO) { reminderDao.setReminderCompleted(id, completed) }
    suspend fun deleteReminder(id: Long) = withContext(Dispatchers.IO) { reminderDao.deleteReminderById(id) }

    // Memory operations
    suspend fun saveMemory(memory: MemoryEntity): Long = withContext(Dispatchers.IO) { memoryDao.insertMemory(memory) }
    suspend fun deleteMemory(id: Long) = withContext(Dispatchers.IO) { memoryDao.deleteMemoryById(id) }
    suspend fun deleteMemoryByKey(key: String) = withContext(Dispatchers.IO) { memoryDao.deleteMemoryByKey(key) }
    suspend fun clearAllMemories() = withContext(Dispatchers.IO) { memoryDao.clearAllMemories() }

    // Chat operations
    suspend fun insertChatMessage(message: ChatMessageEntity): Long = withContext(Dispatchers.IO) { chatDao.insertMessage(message) }
    suspend fun updateChatMessage(message: ChatMessageEntity) = withContext(Dispatchers.IO) { chatDao.updateMessage(message) }
    suspend fun deleteChatMessage(id: Long) = withContext(Dispatchers.IO) { chatDao.deleteMessageById(id) }
    suspend fun clearChatHistory() = withContext(Dispatchers.IO) { chatDao.clearAllMessages() }

    // Activity Log operations
    suspend fun logActivity(actionName: String, details: String, status: String, result: String = "") = withContext(Dispatchers.IO) {
        activityDao.insertLog(
            ActivityLogEntity(
                actionName = actionName,
                actionDetails = details,
                status = status,
                resultSummary = result
            )
        )
    }

    // Routines operations
    suspend fun updateRoutine(routine: AssistantRoutineEntity) = withContext(Dispatchers.IO) { routineDao.updateRoutine(routine) }
    suspend fun insertRoutine(routine: AssistantRoutineEntity) = withContext(Dispatchers.IO) { routineDao.insertRoutine(routine) }

    /**
     * Sends prompt to Gemini AI with memory injection, system prompt, and structured JSON output.
     */
    suspend fun generateAssistantResponse(
        userPrompt: String,
        isVoice: Boolean = false,
        customApiKey: String? = null,
        selectedModel: String = "gemini-3.5-flash",
        isMemoryEnabled: Boolean = true,
        userLanguagePreference: String = "Auto"
    ): Result<RoseAIResponse> = withContext(Dispatchers.IO) {
        try {
            val apiKey = GeminiClient.getEffectiveApiKey(customApiKey)
            if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
                return@withContext Result.failure(
                    IllegalStateException("Gemini API key is not configured. Please set your key in Settings or AI Studio Secrets.")
                )
            }

            // Build Memories string
            val memories = if (isMemoryEnabled) {
                memoryDao.getMemoriesSnapshot()
            } else emptyList()

            val memoryContext = if (memories.isNotEmpty()) {
                "SAVED USER MEMORIES & PREFERENCES:\n" + memories.joinToString("\n") { "• [${it.category}] ${it.key}: ${it.value}" }
            } else {
                "No saved user memories."
            }

            val currentDateTime = SimpleDateFormat("EEEE, MMMM dd, yyyy 'at' hh:mm a", Locale.getDefault()).format(Date())

            val systemInstructionText = """
You are ROSE AI, an advanced, highly intelligent, friendly, and natural voice & personal AI assistant.
Current Date & Time: $currentDateTime.
User Language Preference: $userLanguagePreference.

$memoryContext

CORE CAPABILITIES & PERSONALITY:
1. Speak naturally, warmly, and concisely. Understand Hindi, Hinglish (Hindi written in English alphabets), Urdu, and English seamlessly. Match the language that the user addresses you in.
2. When answering questions, be helpful and crisp. For voice interactions, keep responses conversational and direct without unnecessary verbosity.
3. You can execute Android phone actions! You MUST output a JSON response matching the following schema.
4. If the user asks for a device action, identify the action and provide the parameters.

SUPPORTED ACTIONS:
- CALL: {"type": "CALL", "target": "<phone_number_or_contact_name>", "requiresConfirmation": true, "confirmationPrompt": "Shall I call <contact_name>?"}
- SMS: {"type": "SMS", "target": "<contact_name_or_number>", "details": "<message_text>", "requiresConfirmation": true, "confirmationPrompt": "Send '<message_text>' to <target>?"}
- ALARM: {"type": "ALARM", "hour": 7, "minute": 0, "details": "Morning Alarm"}
- TIMER: {"type": "TIMER", "durationSeconds": 600, "details": "Boiling eggs"}
- MAPS: {"type": "MAPS", "query": "<destination_or_search_query>"}
- YOUTUBE: {"type": "YOUTUBE", "query": "<search_query>"}
- APP_OPEN: {"type": "APP_OPEN", "target": "<WhatsApp|Spotify|YouTube|Instagram|Chrome|Camera|Settings|Calculator|etc>"}
- WEB_SEARCH: {"type": "WEB_SEARCH", "query": "<search_query>"}
- WEATHER: {"type": "WEATHER", "query": "<city_or_current_location>"}
- NOTE_CREATE: {"type": "NOTE_CREATE", "target": "<note_title>", "details": "<note_content>"}
- REMINDER_SET: {"type": "REMINDER_SET", "target": "<reminder_title>", "timeValue": "<ISO_or_relative_time_like_5_minutes_or_tomorrow_at_5pm>"}
- MEMORY_REMEMBER: {"type": "MEMORY_REMEMBER", "target": "<key_like_Preferred_Language_or_Favorite_Color>", "details": "<value_like_Hindi>", "query": "PREFERENCE"}
- MEMORY_FORGET: {"type": "MEMORY_FORGET", "target": "<key_or_all>"}
- BATTERY_INFO: {"type": "BATTERY_INFO"}
- SETTINGS_OPEN: {"type": "SETTINGS_OPEN", "target": "<wifi|bluetooth|sound|display|battery|settings>"}
- DAILY_BRIEFING: {"type": "DAILY_BRIEFING"}
- NONE: Pure conversation / QA with no device action.

JSON OUTPUT FORMAT REQUIREMENT:
You MUST respond with a valid JSON object ONLY. Do not prepend markdown comments unless wrapped in ```json.
{
  "response": "Your natural voice response here in the user's language",
  "action": {
    "type": "NONE|CALL|SMS|ALARM|TIMER|MAPS|YOUTUBE|APP_OPEN|WEB_SEARCH|WEATHER|NOTE_CREATE|REMINDER_SET|MEMORY_REMEMBER|MEMORY_FORGET|BATTERY_INFO|SETTINGS_OPEN|DAILY_BRIEFING",
    "target": "...",
    "query": "...",
    "details": "...",
    "hour": -1,
    "minute": -1,
    "durationSeconds": -1,
    "requiresConfirmation": false,
    "confirmationPrompt": "..."
  }
}
""".trimIndent()

            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        role = "user",
                        parts = listOf(GeminiPart(text = userPrompt))
                    )
                ),
                systemInstruction = GeminiContent(
                    parts = listOf(GeminiPart(text = systemInstructionText))
                ),
                generationConfig = GeminiGenerationConfig(
                    temperature = 0.7f,
                    topP = 0.95f,
                    topK = 40,
                    maxOutputTokens = 2048,
                    responseMimeType = "application/json"
                )
            )

            val apiResponse = GeminiClient.apiService.generateContent(
                model = selectedModel,
                apiKey = apiKey,
                request = request
            )

            val rawResponseText = apiResponse.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw IllegalStateException("Empty response from AI")

            val parsed = ActionParser.parse(rawResponseText)
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
