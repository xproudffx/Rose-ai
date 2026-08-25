package com.example

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RoseSecondary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.RoseAssistantViewModel

const val ROUTE_ONBOARDING = "onboarding"
const val ROUTE_HOME = "home"
const val ROUTE_CHAT = "chat"
const val ROUTE_TASKS = "tasks"
const val ROUTE_MEMORY = "memory"
const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {
    private val viewModel: RoseAssistantViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Handle incoming SEND or ASSIST intent
        handleIntent(intent)

        setContent {
            MyApplicationTheme(darkTheme = true) {
                RoseAIApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                viewModel.sendTextPrompt(sharedText)
            }
        } else if (intent.action == Intent.ACTION_ASSIST) {
            viewModel.startVoiceListening()
        }
    }
}

sealed class NavigationItem(val route: String, val title: String, val icon: ImageVector) {
    data object Home : NavigationItem(ROUTE_HOME, "HOME", Icons.Default.Home)
    data object Chat : NavigationItem(ROUTE_CHAT, "CHAT", Icons.Default.SmartToy)
    data object Tasks : NavigationItem(ROUTE_TASKS, "TASKS", Icons.Default.TaskAlt)
    data object Memory : NavigationItem(ROUTE_MEMORY, "MEMORY", Icons.Default.Psychology)
    data object Settings : NavigationItem(ROUTE_SETTINGS, "SETTINGS", Icons.Default.Settings)
}

@Composable
fun RoseAIApp(viewModel: RoseAssistantViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val navigationItems = listOf(
        NavigationItem.Home,
        NavigationItem.Chat,
        NavigationItem.Tasks,
        NavigationItem.Memory,
        NavigationItem.Settings
    )

    // Request permissions on launch
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {}

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.READ_CONTACTS
            )
        )
    }

    val startDestination = if (uiState.isOnboardingComplete) ROUTE_HOME else ROUTE_ONBOARDING

    Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            containerColor = DarkBackground,
            bottomBar = {
                if (currentRoute != ROUTE_ONBOARDING && currentRoute != null) {
                    NavigationBar(
                        containerColor = DarkSurface,
                        contentColor = TextPrimary,
                        modifier = Modifier.border(1.dp, DarkSurfaceBorder),
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navigationItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (currentRoute != item.route) {
                                        navController.navigate(item.route) {
                                            popUpTo(ROUTE_HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = if (selected) com.example.ui.theme.ActivePillIcon else TextMuted
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.title,
                                        color = if (selected) TextPrimary else TextMuted,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.sp
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = com.example.ui.theme.ActivePillBg,
                                    selectedIconColor = com.example.ui.theme.ActivePillIcon,
                                    unselectedIconColor = TextMuted,
                                    selectedTextColor = TextPrimary,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                composable(ROUTE_ONBOARDING) {
                    OnboardingScreen(
                        onComplete = { lang, voiceReplies ->
                            viewModel.completeOnboarding(lang, voiceReplies)
                            navController.navigate(ROUTE_HOME) {
                                popUpTo(ROUTE_ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(ROUTE_HOME) {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigateToChat = { navController.navigate(ROUTE_CHAT) },
                        onNavigateToTasks = { navController.navigate(ROUTE_TASKS) },
                        onNavigateToSettings = { navController.navigate(ROUTE_SETTINGS) }
                    )
                }

                composable(ROUTE_CHAT) {
                    ChatScreen(viewModel = viewModel)
                }

                composable(ROUTE_TASKS) {
                    TasksScreen(viewModel = viewModel)
                }

                composable(ROUTE_MEMORY) {
                    MemoryScreen(viewModel = viewModel)
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(viewModel = viewModel)
                }
            }
        }

        // Notification / Error Banner
        AnimatedVisibility(
            visible = uiState.bannerError != null || uiState.bannerSuccess != null,
            enter = slideInVertically(initialOffsetY = { -it }),
            exit = slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 40.dp, start = 16.dp, end = 16.dp)
        ) {
            val isError = uiState.bannerError != null
            val message = uiState.bannerError ?: uiState.bannerSuccess ?: ""
            val bannerColor = if (isError) ErrorRed else SuccessGreen

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, bannerColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .clickable { viewModel.dismissBanner() }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Default.Warning else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = bannerColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.dismissBanner() },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Action Confirmation Modal Dialog
        if (uiState.pendingConfirmationAction != null) {
            ActionConfirmationDialog(
                action = uiState.pendingConfirmationAction!!,
                prompt = uiState.pendingConfirmationPrompt,
                onConfirm = { viewModel.confirmPendingAction() },
                onDismiss = { viewModel.cancelPendingAction() }
            )
        }
    }
}
