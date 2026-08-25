package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ActivityLogEntity
import com.example.ui.components.RoseOrb
import com.example.ui.theme.ActivePillIcon
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.OrbState
import com.example.ui.viewmodel.RoseAssistantViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: RoseAssistantViewModel,
    onNavigateToChat: () -> Unit,
    onNavigateToTasks: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    var textInput by remember { mutableStateOf("") }

    val activeRemindersCount = reminders.count { !it.isCompleted }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Header (Bold Identity + Avatar)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ACTIVE ASSISTANT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = IndigoLight
                    )
                    Text(
                        text = "ROSE AI",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp,
                        color = Color.White
                    )
                }

                // Profile Avatar Pill
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(IndigoPrimary, IndigoAccent)
                            )
                        )
                        .border(2.dp, DarkSurfaceBorder, CircleShape)
                        .clickable { onNavigateToSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "AI",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // 2. Interactive Orb Hero Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DarkSurfaceBorder.copy(alpha = 0.5f), RoundedCornerShape(28.dp)),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RoseOrb(
                        orbState = uiState.orbState,
                        audioPower = uiState.audioPower,
                        size = 175.dp,
                        onClick = {
                            if (uiState.isSpeaking) {
                                viewModel.stopSpeaking()
                            } else if (uiState.orbState == OrbState.LISTENING) {
                                viewModel.stopVoiceListening()
                            } else {
                                viewModel.startVoiceListening()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Bold State Header
                    val stateTitle = when (uiState.orbState) {
                        OrbState.IDLE -> "Tap to Speak"
                        OrbState.LISTENING -> "Listening..."
                        OrbState.THINKING -> "Thinking..."
                        OrbState.SPEAKING -> "Speaking..."
                    }

                    Text(
                        text = stateTitle,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-0.5).sp,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Secondary Transcript / Prompt Hint
                    if (uiState.partialSpeech.isNotBlank()) {
                        Text(
                            text = "\"${uiState.partialSpeech}\"",
                            color = LavenderAccent,
                            fontSize = 14.sp,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    } else {
                        Text(
                            text = "\"Kya haal hai, Rose? Remind me to call Ali at 5 PM.\"",
                            color = IndigoLight.copy(alpha = 0.7f),
                            fontSize = 13.sp,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Language Pills
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ENGLISH", "HINDI", "URDU").forEach { lang ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(DarkSurfaceBorder.copy(alpha = 0.5f))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = lang,
                                    color = IndigoLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Daily Briefing Card
        item {
            val dateStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DarkSurfaceBorder.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                    .clickable { onNavigateToTasks() },
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DAILY BRIEFING",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            color = IndigoLight
                        )
                        Text(
                            text = dateStr,
                            fontSize = 11.sp,
                            color = IndigoLight.copy(alpha = 0.6f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(IndigoPrimary.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = "Briefing Weather",
                                    tint = LavenderAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = "Delhi: 24°C • Sunny",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "$activeRemindersCount tasks pending for today",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "View Tasks",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 4. Rounded-Full Prompt & Mic Action Bar
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50.dp))
                    .background(DarkSurface)
                    .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(50.dp))
                    .padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (textInput.isEmpty()) {
                            Text(
                                text = "Ask Rose anything...",
                                color = TextMuted,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            textStyle = TextStyle(
                                color = TextPrimary,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(LavenderAccent),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (textInput.isNotBlank()) {
                                    viewModel.sendTextPrompt(textInput)
                                    textInput = ""
                                    onNavigateToChat()
                                }
                            }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_home_prompt")
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Primary Action Button (Mic / Send)
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(LavenderAccent)
                            .clickable {
                                if (textInput.isNotBlank()) {
                                    viewModel.sendTextPrompt(textInput)
                                    textInput = ""
                                    onNavigateToChat()
                                } else {
                                    if (uiState.orbState == OrbState.LISTENING) {
                                        viewModel.stopVoiceListening()
                                    } else if (uiState.isSpeaking) {
                                        viewModel.stopSpeaking()
                                    } else {
                                        viewModel.startVoiceListening()
                                    }
                                }
                            }
                            .testTag("btn_home_send"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (textInput.isNotBlank()) Icons.Default.Send
                            else if (uiState.isSpeaking) Icons.Default.Stop
                            else if (uiState.orbState == OrbState.LISTENING) Icons.Default.MicOff
                            else Icons.Default.Mic,
                            contentDescription = "Action",
                            tint = ActivePillIcon,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // 5. Quick Assistant Actions
        item {
            Text(
                text = "QUICK ASSISTANT ACTIONS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                color = IndigoLight
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                val quickActions = listOf(
                    QuickAction("Set Alarm", "Rose, set an alarm for 7 AM", Icons.Default.Alarm, LavenderAccent),
                    QuickAction("Take Note", "Rose, take a note", Icons.Default.NoteAdd, IndigoLight),
                    QuickAction("Weather", "What is the weather today?", Icons.Default.Cloud, IndigoAccent),
                    QuickAction("Navigation", "Take me to nearest station", Icons.Default.Navigation, LavenderAccent),
                    QuickAction("YouTube", "Open YouTube funny videos", Icons.Default.PlayArrow, Color(0xFFF87171)),
                    QuickAction("Battery", "Check my battery status", Icons.Default.BatteryChargingFull, SuccessGreen)
                )

                items(quickActions) { action ->
                    QuickActionChip(action = action) {
                        viewModel.sendTextPrompt(action.prompt)
                        onNavigateToChat()
                    }
                }
            }
        }

        // 6. Recent Tasks
        if (activityLogs.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT ACTIVITY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = IndigoLight
                )
            }

            items(activityLogs.take(4)) { log ->
                ActivityLogCard(log = log)
            }
        }
    }
}

private data class QuickAction(
    val title: String,
    val prompt: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
private fun QuickActionChip(action: QuickAction, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .clickable(onClick = onClick)
            .border(1.dp, DarkSurfaceBorder.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.title,
                tint = action.color,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = action.title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ActivityLogCard(log: ActivityLogEntity) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DarkSurfaceBorder.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.actionName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = log.actionDetails,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }

            Text(
                text = log.status,
                color = if (log.status == "SUCCESS") SuccessGreen else LavenderAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        (if (log.status == "SUCCESS") SuccessGreen else LavenderAccent).copy(alpha = 0.15f)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
