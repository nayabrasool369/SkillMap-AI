package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GeminiSkillAiService
import com.example.data.SkillMapRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MentorChatScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RoadmapScreen
import com.example.ui.screens.SkillGapCareerScreen
import com.example.ui.screens.SkillQuizScreen
import com.example.ui.theme.SkillMapTheme
import com.example.viewmodel.SkillMapViewModel
import com.example.voice.SkillBuddySpeaker
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    QUIZ("Quiz", Icons.Filled.Quiz, Icons.Outlined.Quiz),
    RADAR("Radar", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    ROADMAP("Plan", Icons.Filled.Checklist, Icons.Outlined.Checklist),
    MENTOR("Buddy", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge and render Compose UI
        enableEdgeToEdge()
        setContent {
            SkillMapTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SkillMapRoot()
                }
            }
        }
    }
}

@Composable
private fun SkillMapRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isDemoSession by rememberSaveable { mutableStateOf(false) }

    val user = currentUser
    when {
        user != null -> {
            isDemoSession = false
            val uid = user.uid
            androidx.compose.runtime.key(uid) {
                val vm: SkillMapViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            SkillMapViewModel(
                                repository = SkillMapRepository(db),
                                aiService = GeminiSkillAiService(),
                                currentUserId = uid,
                                startInDemoMode = false
                            )
                        }
                    }
                )
                SkillMapMainApp(
                    viewModel = vm,
                    onExitSession = { /* Handled via signOut */ }
                )
            }
        }

        isDemoSession -> {
            androidx.compose.runtime.key("demo_session") {
                val vm: SkillMapViewModel = viewModel(
                    key = "demo_session",
                    factory = viewModelFactory {
                        initializer {
                            SkillMapViewModel(
                                repository = null,
                                aiService = GeminiSkillAiService(),
                                currentUserId = "demo_student",
                                startInDemoMode = true
                            )
                        }
                    }
                )
                SkillMapMainApp(
                    viewModel = vm,
                    onExitSession = { isDemoSession = false }
                )
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = { /* AuthStateListener updates currentUser */ },
                onLoadDemoProfile = { isDemoSession = true }
            )
        }
    }
}

@Composable
private fun SkillMapMainApp(
    viewModel: SkillMapViewModel,
    onExitSession: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    val speaker = remember(context) { SkillBuddySpeaker(context) }
    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }
    val isSpeaking by speaker.isSpeaking.collectAsStateWithLifecycle()
    val activeUtteranceId by speaker.activeUtteranceId.collectAsStateWithLifecycle()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorBanner) {
        val msg = uiState.errorBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissErrorBanner()
        }
    }

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Text(
                    text = "Loading your SkillMap...",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
        return
    }

    val profile = uiState.profile
    if (profile == null || !profile.onboarded) {
        OnboardingScreen(
            uiState = uiState,
            onExtractResume = viewModel::extractSkillsFromResume,
            onCompleteOnboarding = viewModel::completeOnboarding,
            onLoadDemoProfile = viewModel::loadDemoProfile
        )
        return
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    if (currentTab != AppTab.HOME) {
        BackHandler { currentTab = AppTab.HOME }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        AppTab.HOME -> DashboardScreen(
                            uiState = uiState,
                            profile = profile,
                            isSpeaking = isSpeaking,
                            onToggleSpeakBuddy = {
                                speaker.speak(
                                    text = uiState.buddyStatusTip,
                                    language = profile.languageEnum(),
                                    utteranceTag = "dashboard_buddy"
                                )
                            },
                            onNavigateToQuiz = { currentTab = AppTab.QUIZ },
                            onNavigateToGapRadar = { currentTab = AppTab.RADAR },
                            onNavigateToMentorChat = { currentTab = AppTab.MENTOR },
                            onAnalyzeJd = viewModel::analyzeJobDescription,
                            onClearJdResult = viewModel::clearJdAnalysis,
                            onSignOutOrExitDemo = {
                                speaker.stop()
                                if (uiState.isDemoMode) {
                                    onExitSession()
                                } else if (credentialManager != null) {
                                    signOut(credentialManager, scope)
                                } else {
                                    Firebase.auth.signOut()
                                }
                            }
                        )

                        AppTab.QUIZ -> SkillQuizScreen(
                            quizState = uiState.quizState,
                            targetRole = profile.roleEnum(),
                            language = profile.languageEnum(),
                            buddyMood = uiState.buddyMood,
                            isSpeaking = isSpeaking,
                            onStartQuiz = viewModel::startAdaptiveQuiz,
                            onSelectOption = viewModel::selectQuizOption,
                            onSubmitAnswer = viewModel::submitQuizAnswer,
                            onAdvanceQuiz = viewModel::advanceQuiz,
                            onResetQuiz = viewModel::resetQuiz,
                            onSpeakText = { text ->
                                speaker.speak(text, profile.languageEnum(), "quiz_feedback")
                            },
                            onOpenGapRadar = { currentTab = AppTab.RADAR }
                        )

                        AppTab.RADAR -> SkillGapCareerScreen(
                            profile = profile,
                            skills = uiState.skills,
                            onSelectTargetRole = { role ->
                                viewModel.updateLanguageAndRole(profile.languageEnum(), role)
                            }
                        )

                        AppTab.ROADMAP -> RoadmapScreen(
                            profile = profile,
                            roadmap = uiState.roadmap,
                            isGenerating = uiState.isGeneratingRoadmap,
                            roadmapError = uiState.roadmapError,
                            isAnalyzingJd = uiState.isAnalyzingJd,
                            jdMatchResult = uiState.jdMatchResult,
                            jdError = uiState.jdError,
                            onAnalyzeJd = viewModel::analyzeJobDescription,
                            onClearJdResult = viewModel::clearJdAnalysis,
                            onToggleItem = viewModel::toggleRoadmapItem,
                            onRegenerateRoadmap = viewModel::regenerateRoadmapWithAi
                        )

                        AppTab.MENTOR -> MentorChatScreen(
                            profile = profile,
                            messages = uiState.chatMessages,
                            streamingReply = uiState.streamingBuddyReply,
                            isSending = uiState.isSendingChat,
                            chatError = uiState.chatError,
                            buddyMood = uiState.buddyMood,
                            isSpeaking = isSpeaking,
                            activeUtteranceId = activeUtteranceId,
                            isInterviewMode = uiState.isInterviewMode,
                            interviewState = uiState.interviewState,
                            onToggleInterviewMode = viewModel::toggleInterviewMode,
                            onStartInterview = viewModel::startMockInterview,
                            onSubmitInterviewAnswer = viewModel::submitInterviewAnswer,
                            onAdvanceInterviewQuestion = viewModel::advanceInterviewQuestion,
                            onSelectLanguage = { lang ->
                                viewModel.updateLanguageAndRole(lang, profile.roleEnum())
                            },
                            onSendMessage = viewModel::sendMentorMessage,
                            onSpeakMessage = { text, lang, tag ->
                                speaker.speak(text, lang, tag)
                            }
                        )
                    }
                }
            }
        }
    }
}
