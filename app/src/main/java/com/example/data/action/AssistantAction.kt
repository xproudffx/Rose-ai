package com.example.data.action

import org.json.JSONObject

enum class ActionType {
    NONE,
    CALL,
    SMS,
    ALARM,
    TIMER,
    MAPS,
    YOUTUBE,
    APP_OPEN,
    WEB_SEARCH,
    WEATHER,
    NOTE_CREATE,
    REMINDER_SET,
    MEMORY_REMEMBER,
    MEMORY_FORGET,
    BATTERY_INFO,
    SETTINGS_OPEN,
    DAILY_BRIEFING
}

data class AssistantAction(
    val type: ActionType = ActionType.NONE,
    val target: String = "",
    val query: String = "",
    val details: String = "",
    val timeValue: String = "",
    val hour: Int = -1,
    val minute: Int = -1,
    val durationSeconds: Int = -1,
    val requiresConfirmation: Boolean = false,
    val confirmationPrompt: String = ""
)

data class RoseAIResponse(
    val spokenText: String,
    val action: AssistantAction? = null,
    val rawResponse: String = ""
)

object ActionParser {
    /**
     * Parses the LLM output which might contain structured JSON or embedded tags.
     * We prompt Gemini to reply with a JSON envelope:
     * {
     *   "response": "Spoken text in the user's language (Hindi, Hinglish, Urdu, or English)",
     *   "action": {
     *      "type": "CALL|SMS|ALARM|TIMER|MAPS|YOUTUBE|APP_OPEN|WEB_SEARCH|WEATHER|NOTE_CREATE|REMINDER_SET|MEMORY_REMEMBER|MEMORY_FORGET|BATTERY_INFO|SETTINGS_OPEN|DAILY_BRIEFING|NONE",
     *      "target": "...",
     *      "query": "...",
     *      "details": "...",
     *      "hour": 7,
     *      "minute": 0,
     *      "durationSeconds": 600,
     *      "requiresConfirmation": false,
     *      "confirmationPrompt": "..."
     *   }
     * }
     */
    fun parse(rawText: String): RoseAIResponse {
        var cleanText = rawText.trim()
        if (cleanText.startsWith("```json")) {
            cleanText = cleanText.removePrefix("```json").trim()
        }
        if (cleanText.startsWith("```")) {
            cleanText = cleanText.removePrefix("```").trim()
        }
        if (cleanText.endsWith("```")) {
            cleanText = cleanText.removeSuffix("```").trim()
        }

        try {
            val jsonObject = JSONObject(cleanText)
            val responseText = jsonObject.optString("response", "")
            val actionObj = jsonObject.optJSONObject("action")

            val action = if (actionObj != null) {
                val typeStr = actionObj.optString("type", "NONE").uppercase()
                val type = try {
                    ActionType.valueOf(typeStr)
                } catch (e: Exception) {
                    ActionType.NONE
                }

                if (type != ActionType.NONE) {
                    AssistantAction(
                        type = type,
                        target = actionObj.optString("target", ""),
                        query = actionObj.optString("query", ""),
                        details = actionObj.optString("details", ""),
                        timeValue = actionObj.optString("timeValue", ""),
                        hour = actionObj.optInt("hour", -1),
                        minute = actionObj.optInt("minute", -1),
                        durationSeconds = actionObj.optInt("durationSeconds", -1),
                        requiresConfirmation = actionObj.optBoolean("requiresConfirmation", false),
                        confirmationPrompt = actionObj.optString("confirmationPrompt", "")
                    )
                } else null
            } else null

            return RoseAIResponse(
                spokenText = responseText.ifBlank { rawText },
                action = action,
                rawResponse = rawText
            )
        } catch (e: Exception) {
            // Fallback for plain text responses
            return RoseAIResponse(
                spokenText = rawText,
                action = null,
                rawResponse = rawText
            )
        }
    }
}
