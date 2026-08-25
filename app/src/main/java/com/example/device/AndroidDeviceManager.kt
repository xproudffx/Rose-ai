package com.example.device

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import com.example.data.action.AssistantAction
import com.example.receiver.ReminderReceiver

sealed class ActionResult {
    data class Success(val message: String) : ActionResult()
    data class RequiresConfirmation(val prompt: String, val action: AssistantAction) : ActionResult()
    data class Failure(val reason: String) : ActionResult()
}

class AndroidDeviceManager(private val context: Context) {

    fun executeAction(action: AssistantAction, confirmed: Boolean = false): ActionResult {
        return try {
            when (action.type) {
                com.example.data.action.ActionType.CALL -> {
                    if (action.requiresConfirmation && !confirmed) {
                        ActionResult.RequiresConfirmation(
                            prompt = action.confirmationPrompt.ifBlank { "Do you want to call ${action.target}?" },
                            action = action
                        )
                    } else {
                        makeCall(action.target)
                    }
                }
                com.example.data.action.ActionType.SMS -> {
                    if (action.requiresConfirmation && !confirmed) {
                        ActionResult.RequiresConfirmation(
                            prompt = action.confirmationPrompt.ifBlank { "Send message '${action.details}' to ${action.target}?" },
                            action = action
                        )
                    } else {
                        sendSms(action.target, action.details)
                    }
                }
                com.example.data.action.ActionType.ALARM -> setAlarm(action.hour, action.minute, action.details)
                com.example.data.action.ActionType.TIMER -> setTimer(action.durationSeconds, action.details)
                com.example.data.action.ActionType.MAPS -> openMaps(action.query)
                com.example.data.action.ActionType.YOUTUBE -> openYouTube(action.query)
                com.example.data.action.ActionType.APP_OPEN -> openApp(action.target.ifBlank { action.query })
                com.example.data.action.ActionType.WEB_SEARCH -> searchWeb(action.query)
                com.example.data.action.ActionType.SETTINGS_OPEN -> openSettings(action.target)
                com.example.data.action.ActionType.BATTERY_INFO -> getBatteryInfo()
                else -> ActionResult.Success("Command processed successfully.")
            }
        } catch (e: Exception) {
            ActionResult.Failure("Failed to execute action: ${e.message}")
        }
    }

    private fun makeCall(target: String): ActionResult {
        val cleanNumber = target.replace(Regex("[^0-9+]"), "")
        val dialUri = if (cleanNumber.isNotBlank()) "tel:$cleanNumber" else "tel:$target"
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse(dialUri)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return if (canResolve(intent)) {
            context.startActivity(intent)
            ActionResult.Success("Opened phone dialer for $target.")
        } else {
            ActionResult.Failure("Phone dialer is not available on this device.")
        }
    }

    private fun sendSms(target: String, message: String): ActionResult {
        val cleanNumber = target.replace(Regex("[^0-9+]"), "")
        val uri = Uri.parse("smsto:${if (cleanNumber.isNotBlank()) cleanNumber else ""}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return if (canResolve(intent)) {
            context.startActivity(intent)
            ActionResult.Success("Opened messaging app with draft message.")
        } else {
            ActionResult.Failure("Messaging app is not available.")
        }
    }

    private fun setAlarm(hour: Int, minute: Int, message: String): ActionResult {
        if (hour < 0 || minute < 0) {
            return ActionResult.Failure("Invalid alarm time specified.")
        }
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, message.ifBlank { "ROSE AI Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return if (canResolve(intent)) {
            context.startActivity(intent)
            val timeFormatted = String.format("%02d:%02d", hour, minute)
            ActionResult.Success("Set alarm for $timeFormatted.")
        } else {
            ActionResult.Failure("Clock application not available.")
        }
    }

    private fun setTimer(seconds: Int, message: String): ActionResult {
        val timerLength = if (seconds > 0) seconds else 300 // default 5m
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, timerLength)
            putExtra(AlarmClock.EXTRA_MESSAGE, message.ifBlank { "ROSE AI Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return if (canResolve(intent)) {
            context.startActivity(intent)
            val mins = timerLength / 60
            ActionResult.Success("Started timer for ${if (mins > 0) "$mins minutes" else "$timerLength seconds"}.")
        } else {
            ActionResult.Failure("Timer app not available.")
        }
    }

    private fun openMaps(query: String): ActionResult {
        val uri = if (query.isNotBlank()) {
            Uri.parse("geo:0,0?q=" + Uri.encode(query))
        } else {
            Uri.parse("geo:0,0")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return if (canResolve(intent)) {
            context.startActivity(intent)
            ActionResult.Success("Opened Maps for '$query'.")
        } else {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(query))).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(webIntent)
            ActionResult.Success("Opened Maps in browser.")
        }
    }

    private fun openYouTube(query: String): ActionResult {
        val appIntent = if (query.isNotBlank()) {
            Intent(Intent.ACTION_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra("query", query)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
        }

        return if (appIntent != null && canResolve(appIntent)) {
            context.startActivity(appIntent)
            ActionResult.Success(if (query.isNotBlank()) "Searching YouTube for '$query'" else "Opened YouTube")
        } else {
            val webUri = if (query.isNotBlank()) "https://www.youtube.com/results?search_query=" + Uri.encode(query) else "https://www.youtube.com"
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webUri)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(webIntent)
            ActionResult.Success("Opened YouTube in browser.")
        }
    }

    private fun searchWeb(query: String): ActionResult {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(android.app.SearchManager.QUERY, query)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return if (canResolve(intent)) {
            context.startActivity(intent)
            ActionResult.Success("Searching web for '$query'")
        } else {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(webIntent)
            ActionResult.Success("Opened Google Search.")
        }
    }

    private fun openApp(appName: String): ActionResult {
        val nameLower = appName.lowercase().trim()
        val packageMap = mapOf(
            "whatsapp" to "com.whatsapp",
            "youtube" to "com.google.android.youtube",
            "spotify" to "com.spotify.music",
            "instagram" to "com.instagram.android",
            "chrome" to "com.android.chrome",
            "camera" to "com.google.android.GoogleCamera",
            "maps" to "com.google.android.apps.maps",
            "telegram" to "org.telegram.messenger",
            "gmail" to "com.google.android.gm",
            "calculator" to "com.google.android.calculator",
            "clock" to "com.google.android.deskclock"
        )

        var targetPackage = packageMap[nameLower]

        if (targetPackage == null) {
            // Find matched package
            val pm = context.packageManager
            val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            for (app in installedApps) {
                val label = pm.getApplicationLabel(app).toString().lowercase()
                if (label.contains(nameLower) || nameLower.contains(label)) {
                    targetPackage = app.packageName
                    break
                }
            }
        }

        if (targetPackage != null) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(targetPackage)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (launchIntent != null) {
                context.startActivity(launchIntent)
                return ActionResult.Success("Opened $appName.")
            }
        }

        // Special handling for Camera
        if (nameLower.contains("camera")) {
            val cameraIntent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (canResolve(cameraIntent)) {
                context.startActivity(cameraIntent)
                return ActionResult.Success("Opened Camera.")
            }
        }

        return ActionResult.Failure("App '$appName' is not installed on this device.")
    }

    private fun openSettings(target: String): ActionResult {
        val targetLower = target.lowercase()
        val action = when {
            targetLower.contains("wifi") -> Settings.ACTION_WIFI_SETTINGS
            targetLower.contains("bluetooth") -> Settings.ACTION_BLUETOOTH_SETTINGS
            targetLower.contains("display") || targetLower.contains("brightness") -> Settings.ACTION_DISPLAY_SETTINGS
            targetLower.contains("sound") || targetLower.contains("volume") -> Settings.ACTION_SOUND_SETTINGS
            targetLower.contains("battery") -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            targetLower.contains("location") -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(action).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return ActionResult.Success("Opened Android $target settings.")
    }

    fun getBatteryInfo(): ActionResult {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val batteryLevel = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val isCharging = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS) == BatteryManager.BATTERY_STATUS_CHARGING
        } else false

        val statusText = if (batteryLevel >= 0) {
            "Battery is at $batteryLevel%${if (isCharging) " (Charging ⚡)" else ""}."
        } else {
            "Battery status information is unavailable."
        }
        return ActionResult.Success(statusText)
    }

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleLocalReminder(id: Long, title: String, triggerMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("REMINDER_ID", id)
            putExtra("REMINDER_TITLE", title)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
        } catch (_: Exception) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
    }

    private fun canResolve(intent: Intent): Boolean {
        return intent.resolveActivity(context.packageManager) != null
    }
}
