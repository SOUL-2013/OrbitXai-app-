package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.FirebaseAiEngine
import com.example.data.ai.OrbitxAiOrchestrator
import com.example.data.ai.PollinationsClient
import com.example.data.ai.configureAppCheck
import com.example.data.firebase.OrbitxRepository
import com.example.data.local.CsvAnalysisEngine
import com.example.data.local.DocumentRagEngine
import com.example.data.local.VoiceController
import com.example.data.prefs.AppPreferencesStore
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.screens.OrbitxShell
import com.example.ui.theme.OrbitxTheme
import com.example.ui.viewmodel.MainChatViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App Check MUST run before enableEdgeToEdge/setContent and before any Firebase AI Logic call
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            OrbitxRootApp()
        }
    }
}

@Composable
private fun OrbitxRootApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val prefsStore = remember(appContext) { AppPreferencesStore(appContext) }
    val repository = remember(appContext) { OrbitxRepository(appContext) }
    val orchestrator = remember {
        OrbitxAiOrchestrator(
            firebaseAiEngine = FirebaseAiEngine(),
            pollinationsClient = PollinationsClient()
        )
    }
    val ragEngine = remember { DocumentRagEngine() }
    val csvEngine = remember { CsvAnalysisEngine() }

    val voiceController = remember(appContext) { VoiceController(appContext) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.destroy() }
    }

    val user = currentUser
    if (user == null) {
        OrbitxTheme {
            AuthScreen(onAuthSuccess = { })
        }
    } else {
        androidx.compose.runtime.key(user.uid) {
            val chatVm: MainChatViewModel = viewModel(
                key = user.uid,
                factory = MainChatViewModel.provideFactory(
                    repository = repository,
                    prefsStore = prefsStore,
                    orchestrator = orchestrator,
                    ragEngine = ragEngine,
                    currentUserId = user.uid
                )
            )
            val studioVm: StudioViewModel = viewModel(
                key = "studio_${user.uid}",
                factory = StudioViewModel.provideFactory(
                    repository = repository,
                    prefsStore = prefsStore,
                    orchestrator = orchestrator,
                    ragEngine = ragEngine,
                    csvEngine = csvEngine,
                    currentUserId = user.uid
                )
            )

            val userProfile by chatVm.userProfile.collectAsStateWithLifecycle()
            val voiceState by voiceController.state.collectAsStateWithLifecycle()
            val credentialManager = remember(context) { CredentialManager.create(context) }

            OrbitxTheme(
                themeMode = userProfile?.themeMode ?: "dark",
                accentPreset = userProfile?.accentPreset ?: "electric_blue",
                fontSizeScale = userProfile?.fontSizeScale ?: "normal",
                highContrast = userProfile?.highContrast ?: false
            ) {
                OrbitxShell(
                    chatVm = chatVm,
                    studioVm = studioVm,
                    voiceState = voiceState,
                    onVoiceLanguageChange = { tag ->
                        voiceController.setLanguage(tag)
                        scope.launch { prefsStore.setSpeechLanguageCode(tag) }
                    },
                    onVoiceSpeedChange = { rate ->
                        voiceController.setSpeechRate(rate)
                        scope.launch { prefsStore.setTtsSpeechRate(rate) }
                    },
                    onStartVoiceInput = {
                        voiceController.startListening { transcript ->
                            chatVm.sendMessage(transcript)
                        }
                    },
                    onStopVoiceInput = { voiceController.stopListening() },
                    onSpeakText = { text -> voiceController.speak(text) },
                    onStopSpeaking = { voiceController.stopSpeaking() },
                    onSignOut = {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope,
                            onCleanupBeforeSignOut = {
                                chatVm.stopGeneration()
                                voiceController.stopSpeaking()
                                voiceController.stopListening()
                                ragEngine.clearAll()
                                prefsStore.clearSensitiveTokens()
                            }
                        )
                    }
                )
            }
        }
    }
}
