package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.action.ActionType
import com.example.data.action.AssistantAction
import com.example.data.local.entity.AssistantRoutineEntity
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.MemoryEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.ReminderEntity
import com.example.data.repository.RoseRepository
import com.example.device.ActionResult
import com.example.device.AndroidDeviceManager
import com.example.speech.SpeechRecognitionManager
import com.example.speech.SpeechState
import com.example.speech.TextToSpeechManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class OrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

data class AssistantUiState(
    val orbState: OrbState = OrbState.IDLE,
    val audioPower: Float = 0f,
    val partialSpeech: String = "",
    val isThinking: Boolean = false,
    val isSpeaking: Boolean = false,
    val continuousVoiceMode: Boolean = false,
    val voiceRepliesEnabled: Boolean = true,
    val selectedLanguage: String = "Auto",
    val selectedModel: String = "gemini-3.5-flash",
    val customApiKey: String = "",
    val isMemoryEnabled: Boolean = true,
    val ttsSpeed: Float = 1.05f,
    val ttsPitch: Float = 1.0f,
    val pendingConfirmationAction: AssistantAction? = null,
    val pendingConfirmationPrompt: String = "",
    val bannerError: String? = null,
    val bannerSuccess: String? = null,
    val isOnboardingComplete: Boolean = false,
    val activeChatId: Long? = null
)

class RoseAssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RoseRepository(application)
    private val deviceManager = AndroidDeviceManager(application)
    private val sharedPrefs = application.getSharedPreferences("rose_ai_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        AssistantUiState(
            voiceRepliesEnabled = sharedPrefs.getBoolean("pref_voice_replies", true),
            selectedLanguage = sharedPrefs.getString("pref_language", "Auto") ?: "Auto",
            selectedModel = sharedPrefs.getString("pref_model", "gemini-3.5-flash") ?: "gemini-3.5-flash",
            customApiKey = sharedPrefs.getString("pref_custom_api_key", "") ?: "",
            isMemoryEnabled = sharedPrefs.getBoolean("pref_memory_enabled", true),
            continuousVoiceMode = sharedPrefs.getBoolean("pref_continuous_voice", false),
            ttsSpeed = sharedPrefs.getFloat("pref_tts_speed", 1.05f),
            ttsPitch = sharedPrefs.getFloat("pref_tts_pitch", 1.0f),
            isOnboardingComplete = sharedPrefs.getBoolean("pref_onboarding_done", false)
        )
    )
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    // Database Streams
    val chatMessages = repository.allChatMessages.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val memories = repository.allMemories.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val notes = repository.allNotes.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val reminders = repository.allReminders.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val activityLogs = repository.allActivityLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val routines = repository.allRoutines.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private var speechRecognizer: SpeechRecognitionManager? = null
    private var ttsManager: TextToSpeechManager? = null

    init {
        initSpeechServices()
    }

    private fun initSpeechServices() {
        ttsManager = TextToSpeechManager(getApplication()) { success ->
            if (success) {
                ttsManager?.setRate(_uiState.value.ttsSpeed)
                ttsManager?.setPitch(_uiState.value.ttsPitch)
            }
        }

        viewModelScope.launch {
            ttsManager?.isSpeaking?.collect { speaking ->
                _uiState.value = _uiState.value.copy(
                    isSpeaking = speaking,
                    orbState = if (speaking) OrbState.SPEAKING else if (_uiState.value.orbState == OrbState.SPEAKING) OrbState.IDLE else _uiState.value.orbState
                )
            }
        }

        speechRecognizer = SpeechRecognitionManager(
            context = getApplication(),
            onResult = { recognizedText ->
                _uiState.value = _uiState.value.copy(
                    partialSpeech = "",
                    audioPower = 0f,
                    orbState = OrbState.THINKING
                )
                processUserPrompt(recognizedText, isVoice = true)
            },
            onError = { error ->
                _uiState.value = _uiState.value.copy(
                    orbState = OrbState.IDLE,
                    audioPower = 0f,
                    bannerError = error
                )
            }
        )

        viewModelScope.launch {
            speechRecognizer?.rmsDb?.collect { rms ->
                if (_uiState.value.orbState == OrbState.LISTENING) {
                    _uiState.value = _uiState.value.copy(audioPower = rms)
                }
            }
        }

        viewModelScope.launch {
            speechRecognizer?.partialText?.collect { text ->
                if (_uiState.value.orbState == OrbState.LISTENING) {
                    _uiState.value = _uiState.value.copy(partialSpeech = text)
                }
            }
        }
    }

    fun startVoiceListening() {
        stopSpeaking()
        _uiState.value = _uiState.value.copy(
            orbState = OrbState.LISTENING,
            bannerError = null
        )
        val langCode = when (_uiState.value.selectedLanguage) {
            "Hindi" -> "hi-IN"
            "Urdu" -> "ur-PK"
            "English" -> "en-US"
            else -> "Auto"
        }
        speechRecognizer?.startListening(langCode)
    }

    fun stopVoiceListening() {
        speechRecognizer?.stopListening()
        _uiState.value = _uiState.value.copy(
            orbState = OrbState.IDLE,
            audioPower = 0f
        )
    }

    fun stopSpeaking() {
        ttsManager?.stop()
        if (_uiState.value.orbState == OrbState.SPEAKING) {
            _uiState.value = _uiState.value.copy(orbState = OrbState.IDLE)
        }
    }

    fun sendTextPrompt(prompt: String) {
        if (prompt.isBlank()) return
        stopSpeaking()
        processUserPrompt(prompt, isVoice = false)
    }

    private fun processUserPrompt(prompt: String, isVoice: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isThinking = true,
                orbState = OrbState.THINKING,
                bannerError = null
            )

            // Save user message in DB
            repository.insertChatMessage(
                ChatMessageEntity(
                    role = "user",
                    content = prompt,
                    isVoice = isVoice
                )
            )

            val result = repository.generateAssistantResponse(
                userPrompt = prompt,
                isVoice = isVoice,
                customApiKey = _uiState.value.customApiKey,
                selectedModel = _uiState.value.selectedModel,
                isMemoryEnabled = _uiState.value.isMemoryEnabled,
                userLanguagePreference = _uiState.value.selectedLanguage
            )

            result.onSuccess { response ->
                _uiState.value = _uiState.value.copy(isThinking = false)

                // Save assistant message in DB
                val messageId = repository.insertChatMessage(
                    ChatMessageEntity(
                        role = "assistant",
                        content = response.spokenText,
                        actionType = response.action?.type?.name,
                        actionPayload = response.action?.target?.ifBlank { response.action.query },
                        actionStatus = if (response.action?.requiresConfirmation == true) "CONFIRMATION_REQUIRED" else "PENDING"
                    )
                )

                // Check and execute action if present
                if (response.action != null && response.action.type != ActionType.NONE) {
                    handleAssistantAction(response.action, messageId)
                }

                // Speak aloud if voice replies enabled or voice input used
                if (_uiState.value.voiceRepliesEnabled) {
                    _uiState.value = _uiState.value.copy(orbState = OrbState.SPEAKING)
                    ttsManager?.speak(response.spokenText)
                } else {
                    _uiState.value = _uiState.value.copy(orbState = OrbState.IDLE)
                }

                // If continuous mode is enabled and it was a voice session
                if (_uiState.value.continuousVoiceMode && isVoice) {
                    // Start listening again after speech concludes
                }
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isThinking = false,
                    orbState = OrbState.IDLE,
                    bannerError = error.message ?: "Failed to get AI response"
                )
                repository.insertChatMessage(
                    ChatMessageEntity(
                        role = "assistant",
                        content = "I encountered an error: ${error.message ?: "Unable to complete request"}"
                    )
                )
            }
        }
    }

    private fun handleAssistantAction(action: AssistantAction, messageId: Long) {
        viewModelScope.launch {
            // Local Room DB specific actions
            when (action.type) {
                ActionType.NOTE_CREATE -> {
                    val title = action.target.ifBlank { "Quick Note" }
                    val content = action.details.ifBlank { action.query }
                    repository.saveNote(
                        NoteEntity(
                            title = title,
                            content = content,
                            category = "Voice Note",
                            colorTag = "#FF2A7A"
                        )
                    )
                    repository.logActivity("Create Note", "$title: $content", "SUCCESS", "Note saved in local database.")
                    _uiState.value = _uiState.value.copy(bannerSuccess = "Note '$title' saved!")
                }
                ActionType.REMINDER_SET -> {
                    val title = action.target.ifBlank { action.details }.ifBlank { "Reminder" }
                    // Trigger in 10 minutes or specified delay
                    val calendar = Calendar.getInstance()
                    if (action.hour >= 0 && action.minute >= 0) {
                        calendar.set(Calendar.HOUR_OF_DAY, action.hour)
                        calendar.set(Calendar.MINUTE, action.minute)
                        calendar.set(Calendar.SECOND, 0)
                        if (calendar.timeInMillis <= System.currentTimeMillis()) {
                            calendar.add(Calendar.DAY_OF_YEAR, 1)
                        }
                    } else if (action.durationSeconds > 0) {
                        calendar.add(Calendar.SECOND, action.durationSeconds)
                    } else {
                        calendar.add(Calendar.MINUTE, 10)
                    }
                    val reminderId = repository.saveReminder(
                        ReminderEntity(
                            title = title,
                            triggerTimeMillis = calendar.timeInMillis,
                            type = "NOTIFICATION"
                        )
                    )
                    deviceManager.scheduleLocalReminder(reminderId, title, calendar.timeInMillis)
                    repository.logActivity("Set Reminder", title, "SUCCESS", "Reminder set for ${calendar.time}")
                    _uiState.value = _uiState.value.copy(bannerSuccess = "Reminder '$title' scheduled.")
                }
                ActionType.MEMORY_REMEMBER -> {
                    val key = action.target.ifBlank { "Preference" }
                    val value = action.details.ifBlank { action.query }
                    repository.saveMemory(
                        MemoryEntity(
                            key = key,
                            value = value,
                            category = action.query.ifBlank { "PREFERENCE" }
                        )
                    )
                    repository.logActivity("Save Memory", "$key: $value", "SUCCESS")
                    _uiState.value = _uiState.value.copy(bannerSuccess = "Saved to memory: $key")
                }
                ActionType.MEMORY_FORGET -> {
                    if (action.target.equals("all", ignoreCase = true)) {
                        repository.clearAllMemories()
                        _uiState.value = _uiState.value.copy(bannerSuccess = "Cleared all saved memories.")
                    } else {
                        repository.deleteMemoryByKey(action.target)
                        _uiState.value = _uiState.value.copy(bannerSuccess = "Forgotten: ${action.target}")
                    }
                }
                else -> {
                    // System intent / Android action execution
                    val result = deviceManager.executeAction(action, confirmed = false)
                    when (result) {
                        is ActionResult.Success -> {
                            repository.logActivity(action.type.name, action.target.ifBlank { action.query }, "SUCCESS", result.message)
                        }
                        is ActionResult.RequiresConfirmation -> {
                            _uiState.value = _uiState.value.copy(
                                pendingConfirmationAction = action,
                                pendingConfirmationPrompt = result.prompt
                            )
                        }
                        is ActionResult.Failure -> {
                            repository.logActivity(action.type.name, action.target.ifBlank { action.query }, "FAILED", result.reason)
                            _uiState.value = _uiState.value.copy(bannerError = result.reason)
                        }
                    }
                }
            }
        }
    }

    fun confirmPendingAction() {
        val action = _uiState.value.pendingConfirmationAction ?: return
        _uiState.value = _uiState.value.copy(
            pendingConfirmationAction = null,
            pendingConfirmationPrompt = ""
        )
        viewModelScope.launch {
            val result = deviceManager.executeAction(action, confirmed = true)
            when (result) {
                is ActionResult.Success -> {
                    repository.logActivity(action.type.name, action.target, "SUCCESS", result.message)
                    _uiState.value = _uiState.value.copy(bannerSuccess = result.message)
                }
                is ActionResult.Failure -> {
                    repository.logActivity(action.type.name, action.target, "FAILED", result.reason)
                    _uiState.value = _uiState.value.copy(bannerError = result.reason)
                }
                else -> {}
            }
        }
    }

    fun cancelPendingAction() {
        _uiState.value = _uiState.value.copy(
            pendingConfirmationAction = null,
            pendingConfirmationPrompt = ""
        )
    }

    fun runRoutine(routine: AssistantRoutineEntity) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(bannerSuccess = "Executing routine: ${routine.name}")
            processUserPrompt(routine.triggerPhrase, isVoice = true)
        }
    }

    // CRUD helpers
    fun createNote(title: String, content: String, category: String = "General", colorTag: String = "#FF2A7A") {
        viewModelScope.launch {
            repository.saveNote(
                NoteEntity(
                    title = title,
                    content = content,
                    category = category,
                    colorTag = colorTag
                )
            )
            _uiState.value = _uiState.value.copy(bannerSuccess = "Note created.")
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun createReminder(title: String, triggerMillis: Long, type: String = "NOTIFICATION") {
        viewModelScope.launch {
            val id = repository.saveReminder(
                ReminderEntity(
                    title = title,
                    triggerTimeMillis = triggerMillis,
                    type = type
                )
            )
            deviceManager.scheduleLocalReminder(id, title, triggerMillis)
            _uiState.value = _uiState.value.copy(bannerSuccess = "Reminder scheduled.")
        }
    }

    fun toggleReminder(id: Long, completed: Boolean) {
        viewModelScope.launch { repository.setReminderCompleted(id, completed) }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch { repository.deleteReminder(id) }
    }

    fun addMemory(key: String, value: String, category: String = "PREFERENCE") {
        viewModelScope.launch {
            repository.saveMemory(
                MemoryEntity(
                    key = key,
                    value = value,
                    category = category,
                    source = "Manual Entry"
                )
            )
            _uiState.value = _uiState.value.copy(bannerSuccess = "Memory saved.")
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { repository.deleteMemory(id) }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repository.clearAllMemories()
            _uiState.value = _uiState.value.copy(bannerSuccess = "All memories cleared.")
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            _uiState.value = _uiState.value.copy(bannerSuccess = "Chat history cleared.")
        }
    }

    fun updateSettings(
        voiceReplies: Boolean = _uiState.value.voiceRepliesEnabled,
        language: String = _uiState.value.selectedLanguage,
        model: String = _uiState.value.selectedModel,
        apiKey: String = _uiState.value.customApiKey,
        memoryEnabled: Boolean = _uiState.value.isMemoryEnabled,
        continuousVoice: Boolean = _uiState.value.continuousVoiceMode,
        speed: Float = _uiState.value.ttsSpeed,
        pitch: Float = _uiState.value.ttsPitch
    ) {
        sharedPrefs.edit()
            .putBoolean("pref_voice_replies", voiceReplies)
            .putString("pref_language", language)
            .putString("pref_model", model)
            .putString("pref_custom_api_key", apiKey)
            .putBoolean("pref_memory_enabled", memoryEnabled)
            .putBoolean("pref_continuous_voice", continuousVoice)
            .putFloat("pref_tts_speed", speed)
            .putFloat("pref_tts_pitch", pitch)
            .apply()

        ttsManager?.setRate(speed)
        ttsManager?.setPitch(pitch)

        _uiState.value = _uiState.value.copy(
            voiceRepliesEnabled = voiceReplies,
            selectedLanguage = language,
            selectedModel = model,
            customApiKey = apiKey,
            isMemoryEnabled = memoryEnabled,
            continuousVoiceMode = continuousVoice,
            ttsSpeed = speed,
            ttsPitch = pitch,
            bannerSuccess = "Settings updated successfully."
        )
    }

    fun completeOnboarding(language: String, voiceReplies: Boolean) {
        sharedPrefs.edit()
            .putBoolean("pref_onboarding_done", true)
            .putString("pref_language", language)
            .putBoolean("pref_voice_replies", voiceReplies)
            .apply()

        _uiState.value = _uiState.value.copy(
            isOnboardingComplete = true,
            selectedLanguage = language,
            voiceRepliesEnabled = voiceReplies
        )
    }

    fun dismissBanner() {
        _uiState.value = _uiState.value.copy(
            bannerError = null,
            bannerSuccess = null
        )
    }

    override fun onCleared() {
        super.onCleared()
        speechRecognizer?.destroy()
        ttsManager?.shutdown()
    }
}
