package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ExportShareHelper
import com.example.data.local.VoiceUiState
import com.example.data.model.ChatFolder
import com.example.data.model.Conversation
import com.example.data.model.WorkspaceRoute
import com.example.ui.components.CommandPaletteDialog
import com.example.ui.components.ModelSelectorSheet
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.VoiceAssistantDialog
import com.example.ui.theme.LocalOrbitxColors
import com.example.ui.theme.OrbitxBackground
import com.example.ui.theme.OrbitxLogoMark
import com.example.ui.viewmodel.MainChatViewModel
import com.example.ui.viewmodel.StreamUiState
import com.example.ui.viewmodel.StudioViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrbitxShell(
    chatVm: MainChatViewModel,
    studioVm: StudioViewModel,
    voiceState: VoiceUiState,
    onVoiceLanguageChange: (String) -> Unit,
    onVoiceSpeedChange: (Float) -> Unit,
    onStartVoiceInput: () -> Unit,
    onStopVoiceInput: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    val userProfile by chatVm.userProfile.collectAsStateWithLifecycle()
    val localPrefs by chatVm.localPrefs.collectAsStateWithLifecycle()
    val composer by chatVm.composer.collectAsStateWithLifecycle()
    val conversationsState by chatVm.conversations.collectAsStateWithLifecycle()
    val activeMessages by chatVm.activeMessages.collectAsStateWithLifecycle()
    val folders by chatVm.folders.collectAsStateWithLifecycle()
    val projects by chatVm.projects.collectAsStateWithLifecycle()
    val customAgents by chatVm.customAgents.collectAsStateWithLifecycle()
    val memories by chatVm.memories.collectAsStateWithLifecycle()
    val telemetry by chatVm.telemetryEvents.collectAsStateWithLifecycle()
    val models by chatVm.models.collectAsStateWithLifecycle()
    val pollinationsStatus by chatVm.pollinationsStatus.collectAsStateWithLifecycle()
    val notifications by chatVm.notifications.collectAsStateWithLifecycle()

    val imageState by studioVm.imageState.collectAsStateWithLifecycle()
    val visionState by studioVm.visionState.collectAsStateWithLifecycle()
    val imageHistory by studioVm.imageHistory.collectAsStateWithLifecycle()
    val indexedDocs by studioVm.indexedDocs.collectAsStateWithLifecycle()
    val retrievedChunks by studioVm.retrievedChunks.collectAsStateWithLifecycle()
    val docAnswerState by studioVm.docAnswerState.collectAsStateWithLifecycle()
    val csvResult by studioVm.csvResult.collectAsStateWithLifecycle()
    val csvAiSummary by studioVm.csvAiSummary.collectAsStateWithLifecycle()
    val researchState by studioVm.researchState.collectAsStateWithLifecycle()
    val codingState by studioVm.codingState.collectAsStateWithLifecycle()
    val writingState by studioVm.writingState.collectAsStateWithLifecycle()
    val learningState by studioVm.learningState.collectAsStateWithLifecycle()

    var showModelSelector by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var tabletSidebarExpanded by remember { mutableStateOf(true) }

    val selectedModel = remember(models, localPrefs.selectedModelId) { chatVm.getSelectedModel() }
    val allConversations = (conversationsState as? StreamUiState.Success)?.data ?: emptyList()
    val displayedMessages = if (composer.temporaryChatMode) composer.temporaryMessages else activeMessages

    BackHandler(enabled = composer.activeRoute != WorkspaceRoute.CHAT) {
        chatVm.navigateTo(WorkspaceRoute.CHAT)
    }

    OrbitxBackground(reducedMotion = userProfile?.reducedMotion == true) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 840.dp

            val sidebarBody: @Composable (onItemSelected: () -> Unit) -> Unit = { closeDrawer ->
                SidebarContent(
                    displayName = userProfile?.displayName ?: "ORBITX Explorer",
                    email = userProfile?.email.orEmpty(),
                    photoUrl = userProfile?.photoUrl,
                    activeRoute = composer.activeRoute,
                    activeConversationId = composer.activeConversationId,
                    searchQuery = composer.searchQuery,
                    selectedFolderFilter = composer.selectedFolderFilter,
                    showArchivedOnly = composer.showArchivedOnly,
                    folders = folders,
                    conversations = allConversations,
                    onSearchChange = chatVm::setSearchQuery,
                    onFolderFilter = chatVm::setFolderFilter,
                    onToggleArchivedFilter = chatVm::setShowArchivedOnly,
                    onCreateFolder = chatVm::createFolder,
                    onDeleteFolder = chatVm::deleteFolder,
                    onNewChat = { temp ->
                        chatVm.startNewChat(temporary = temp)
                        closeDrawer()
                    },
                    onSelectConversation = { conv ->
                        chatVm.selectConversation(conv)
                        closeDrawer()
                    },
                    onRenameConversation = chatVm::renameConversation,
                    onPinConversation = chatVm::togglePinConversation,
                    onArchiveConversation = chatVm::toggleArchiveConversation,
                    onDeleteConversation = chatVm::deleteConversation,
                    onMoveToFolder = chatVm::moveConversationToFolder,
                    onShareConversation = { conv ->
                        val text = ExportShareHelper.formatConversationMarkdown(conv, activeMessages)
                        ExportShareHelper.shareText(context, conv.title, text)
                    },
                    onNavigateRoute = { route ->
                        chatVm.navigateTo(route)
                        closeDrawer()
                    },
                    onSignOut = onSignOut
                )
            }

            val mainScaffold: @Composable () -> Unit = {
                Scaffold(
                    containerColor = Color.Transparent,
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        if (isWideScreen) {
                                            tabletSidebarExpanded = !tabletSidebarExpanded
                                        } else {
                                            scope.launch { drawerState.open() }
                                        }
                                    },
                                    modifier = Modifier.testTag("sidebar_toggle_button")
                                ) {
                                    Icon(
                                        if (isWideScreen && tabletSidebarExpanded) Icons.AutoMirrored.Rounded.MenuOpen else Icons.Rounded.Menu,
                                        contentDescription = "Toggle navigation sidebar"
                                    )
                                }
                            },
                            title = {
                                if (composer.activeRoute == WorkspaceRoute.CHAT) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, LocalOrbitxColors.current.glassBorder),
                                        onClick = { showModelSelector = true },
                                        modifier = Modifier.testTag("model_selector_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = selectedModel.name.substringBefore(" ("),
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Switch AI model", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                } else {
                                    Text(
                                        text = composer.activeRoute.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            actions = {
                                if (composer.activeRoute == WorkspaceRoute.CHAT) {
                                    IconButton(
                                        onClick = { chatVm.setTemporaryMode(!composer.temporaryChatMode) },
                                        modifier = Modifier.testTag("temporary_chat_toggle")
                                    ) {
                                        Icon(
                                            Icons.Rounded.VisibilityOff,
                                            contentDescription = "Toggle temporary chat",
                                            tint = if (composer.temporaryChatMode) LocalOrbitxColors.current.warning else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (displayedMessages.isNotEmpty()) {
                                        IconButton(onClick = {
                                            val currentConv = allConversations.firstOrNull { it.id == composer.activeConversationId }
                                            val md = ExportShareHelper.formatConversationMarkdown(currentConv, displayedMessages)
                                            ExportShareHelper.shareText(context, currentConv?.title ?: "ORBITX Chat", md)
                                        }) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Export conversation")
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { showCommandPalette = true },
                                    modifier = Modifier.testTag("command_palette_button")
                                ) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = "Open quick command palette")
                                }
                                IconButton(
                                    onClick = { showNotifications = true },
                                    modifier = Modifier.testTag("notifications_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (notifications.isNotEmpty()) {
                                                Badge { Text("${notifications.size}") }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifications")
                                    }
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (composer.activeRoute) {
                            WorkspaceRoute.CHAT -> ChatScreen(
                                userProfile = userProfile,
                                composerState = composer,
                                messages = displayedMessages,
                                selectedModel = selectedModel,
                                indexedDocs = indexedDocs,
                                reducedMotion = userProfile?.reducedMotion == true,
                                isSpeaking = voiceState.speaking,
                                onSendMessage = { chatVm.sendMessage(it) },
                                onStopGeneration = chatVm::stopGeneration,
                                onRegenerate = chatVm::regenerateLastResponse,
                                onRetry = chatVm::retryLastPrompt,
                                onSwitchToBuiltIn = chatVm::switchToBuiltInDefault,
                                onEditMessageStart = chatVm::startEditingMessage,
                                onCancelEdit = chatVm::cancelEditingMessage,
                                onFeedback = chatVm::setMessageFeedback,
                                onAttachBitmap = chatVm::attachImage,
                                onIngestDocumentUri = { uri -> studioVm.ingestDocument(context, uri) },
                                onOpenVoice = { showVoiceDialog = true },
                                onSpeakText = onSpeakText,
                                onStopSpeaking = onStopSpeaking,
                                onUpdateOverrides = chatVm::setOverrides,
                                onToggleTemporary = chatVm::setTemporaryMode,
                                onNavigateRoute = chatVm::navigateTo
                            )

                            WorkspaceRoute.IMAGE_STUDIO -> ImageStudioScreen(
                                imageState = imageState,
                                visionState = visionState,
                                imageHistory = imageHistory,
                                availableModels = models,
                                onEnhancePrompt = studioVm::enhanceImagePrompt,
                                onGenerateImage = studioVm::generateStudioImage,
                                onSaveBitmap = { bmp, cb -> studioVm.saveImageToDevice(context, bmp, cb) },
                                onAnalyzeVision = studioVm::analyzeVisionImage
                            )

                            WorkspaceRoute.DOCUMENT_DATA -> DocumentDataScreen(
                                indexedDocs = indexedDocs,
                                retrievedChunks = retrievedChunks,
                                docAnswerState = docAnswerState,
                                csvResult = csvResult,
                                csvAiSummary = csvAiSummary,
                                onIngestDocUri = { uri -> studioVm.ingestDocument(context, uri) },
                                onRemoveDoc = studioVm::removeIndexedDocument,
                                onQueryDocs = studioVm::queryDocuments,
                                onAnalyzeCsvUri = { uri -> studioVm.analyzeCsvUri(context, uri) },
                                onInterpretCsv = studioVm::interpretCsvWithAi
                            )

                            WorkspaceRoute.RESEARCH -> ResearchStudioScreen(
                                state = researchState,
                                onRunResearch = studioVm::runResearch
                            )

                            WorkspaceRoute.CODING -> CodingStudioScreen(
                                state = codingState,
                                onRunCoding = studioVm::runCodingAction
                            )

                            WorkspaceRoute.WRITING -> WritingStudioScreen(
                                state = writingState,
                                onRunWriting = studioVm::runWritingTool
                            )

                            WorkspaceRoute.LEARNING -> LearningLabScreen(
                                state = learningState,
                                onGenerateModule = studioVm::generateLearningModule
                            )

                            WorkspaceRoute.AGENTS -> AgentsScreen(
                                customAgents = customAgents,
                                selectedAgentId = composer.selectedAgentId,
                                availableModels = models,
                                onStartChatWithAgent = { agentId, starterTask ->
                                    chatVm.startNewChat(agentId = agentId)
                                    if (!starterTask.isNullOrBlank()) {
                                        chatVm.sendMessage(starterTask)
                                    }
                                },
                                onClearActiveAgent = { chatVm.setSelectedAgent(null) },
                                onSaveAgent = chatVm::saveAgent,
                                onDeleteAgent = chatVm::deleteAgent
                            )

                            WorkspaceRoute.PROJECTS -> ProjectsScreen(
                                projects = projects,
                                conversations = allConversations,
                                indexedDocs = indexedDocs,
                                availableModels = models,
                                onStartChatInProject = { projectId -> chatVm.startNewChat(projectId = projectId) },
                                onSelectConversation = chatVm::selectConversation,
                                onSaveProject = chatVm::saveProject,
                                onDeleteProject = chatVm::deleteProject
                            )

                            WorkspaceRoute.MEMORY -> MemoryScreen(
                                memories = memories,
                                memoryEnabled = userProfile?.memoryEnabled != false,
                                onToggleMemoryEnabled = { chatVm.updateProfilePreference("memoryEnabled", it) },
                                onSaveMemory = chatVm::saveMemory,
                                onDeleteMemory = chatVm::deleteMemory
                            )

                            WorkspaceRoute.ADMIN_ARCH -> AdminArchitectureScreen(
                                models = models,
                                pollinationsStatus = pollinationsStatus,
                                telemetryEvents = telemetry,
                                indexedDocs = indexedDocs,
                                memories = memories,
                                customInstructionsActive = !userProfile?.customInstructions.isNullOrBlank(),
                                onRefreshPollinations = chatVm::refreshLiveModels
                            )

                            WorkspaceRoute.SETTINGS -> SettingsScreen(
                                userProfile = userProfile,
                                pollinationsToken = localPrefs.pollinationsToken,
                                pollinationsStatus = pollinationsStatus,
                                onUpdatePreference = chatVm::updateProfilePreference,
                                onSavePollinationsToken = chatVm::savePollinationsToken,
                                onRefreshPollinations = chatVm::refreshLiveModels,
                                onExportUserData = chatVm::exportUserData,
                                onClearAllHistory = chatVm::clearAllHistory,
                                onDeleteAccount = chatVm::deleteAccount
                            )
                        }
                    }
                }
            }

            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (tabletSidebarExpanded) {
                        Surface(
                            modifier = Modifier.width(292.dp).fillMaxHeight(),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, LocalOrbitxColors.current.glassBorder)
                        ) {
                            Box(modifier = Modifier.safeDrawingPadding()) {
                                sidebarBody {}
                            }
                        }
                    } else {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        ) {
                            Spacer(Modifier.height(8.dp))
                            NavigationRailItem(
                                selected = composer.activeRoute == WorkspaceRoute.CHAT,
                                onClick = { chatVm.startNewChat() },
                                icon = { Icon(Icons.Rounded.Add, contentDescription = "New Chat") },
                                label = { Text("New") }
                            )
                            listOf(
                                WorkspaceRoute.CHAT to Icons.Rounded.ChatBubbleOutline,
                                WorkspaceRoute.PROJECTS to Icons.Rounded.FolderSpecial,
                                WorkspaceRoute.AGENTS to Icons.Rounded.SmartToy,
                                WorkspaceRoute.IMAGE_STUDIO to Icons.Rounded.Image,
                                WorkspaceRoute.DOCUMENT_DATA to Icons.Rounded.Description,
                                WorkspaceRoute.SETTINGS to Icons.Rounded.Settings
                            ).forEach { (route, icon) ->
                                NavigationRailItem(
                                    selected = composer.activeRoute == route,
                                    onClick = { chatVm.navigateTo(route) },
                                    icon = { Icon(icon, contentDescription = route.title) },
                                    label = { Text(route.title.substringBefore(" ")) }
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        mainScaffold()
                    }
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.width(304.dp)
                        ) {
                            sidebarBody { scope.launch { drawerState.close() } }
                        }
                    },
                    content = mainScaffold
                )
            }
        }
    }

    if (showModelSelector) {
        ModelSelectorSheet(
            models = models,
            selectedModelId = selectedModel.id,
            pollinationsStatus = pollinationsStatus,
            hasPollinationsToken = localPrefs.pollinationsToken.isNotBlank(),
            onSelectModel = chatVm::selectModel,
            onRefreshCatalog = chatVm::refreshLiveModels,
            onDismiss = { showModelSelector = false }
        )
    }

    if (showVoiceDialog) {
        VoiceAssistantDialog(
            voiceState = voiceState,
            reducedMotion = userProfile?.reducedMotion == true,
            onLanguageChange = onVoiceLanguageChange,
            onSpeechRateChange = onVoiceSpeedChange,
            onStartListening = onStartVoiceInput,
            onStopListening = onStopVoiceInput,
            onStopSpeaking = onStopSpeaking,
            onDismiss = { showVoiceDialog = false }
        )
    }

    if (showCommandPalette) {
        CommandPaletteDialog(
            recentTools = localPrefs.recentTools,
            onSelectRoute = chatVm::navigateTo,
            onNewChat = { chatVm.startNewChat() },
            onOpenModelSelector = { showModelSelector = true },
            onDismiss = { showCommandPalette = false }
        )
    }

    if (showNotifications) {
        NotificationsDialog(
            notifications = notifications,
            onClearAll = chatVm::clearNotifications,
            onDismiss = { showNotifications = false }
        )
    }
}

@Composable
private fun SidebarContent(
    displayName: String,
    email: String,
    photoUrl: String?,
    activeRoute: WorkspaceRoute,
    activeConversationId: String?,
    searchQuery: String,
    selectedFolderFilter: String?,
    showArchivedOnly: Boolean,
    folders: List<ChatFolder>,
    conversations: List<Conversation>,
    onSearchChange: (String) -> Unit,
    onFolderFilter: (String?) -> Unit,
    onToggleArchivedFilter: (Boolean) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onNewChat: (Boolean) -> Unit,
    onSelectConversation: (Conversation) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onPinConversation: (Conversation) -> Unit,
    onArchiveConversation: (Conversation) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onMoveToFolder: (String, String?) -> Unit,
    onShareConversation: (Conversation) -> Unit,
    onNavigateRoute: (WorkspaceRoute) -> Unit,
    onSignOut: () -> Unit
) {
    val ext = LocalOrbitxColors.current
    var showCreateFolder by remember { mutableStateOf(false) }
    var renamingConv by remember { mutableStateOf<Conversation?>(null) }
    var movingConv by remember { mutableStateOf<Conversation?>(null) }

    val filteredConvs = remember(conversations, searchQuery, selectedFolderFilter, showArchivedOnly) {
        conversations.filter { conv ->
            val archiveMatch = if (showArchivedOnly) conv.archived else !conv.archived
            val folderMatch = selectedFolderFilter == null || conv.folderId == selectedFolderFilter
            val q = searchQuery.trim()
            val queryMatch = q.isEmpty() || conv.title.contains(q, true) || (conv.lastPreview?.contains(q, true) == true)
            archiveMatch && folderMatch && queryMatch
        }
    }
    val pinnedConvs = filteredConvs.filter { it.pinned }
    val regularConvs = filteredConvs.filter { !it.pinned }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Brand Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OrbitxLogoMark(size = 30.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("ORBITX AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Beyond Limits", style = MaterialTheme.typography.labelSmall, color = ext.accentGlow)
            }
            IconButton(onClick = { showCreateFolder = true }) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Create folder", modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onNewChat(false) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("new_chat_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("New Chat")
            }
            OutlinedButton(
                onClick = { onNewChat(true) },
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.VisibilityOff, contentDescription = "New temporary chat", modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search chats...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedFolderFilter == null && !showArchivedOnly,
                onClick = { onFolderFilter(null) },
                label = { Text("All") }
            )
            FilterChip(
                selected = showArchivedOnly,
                onClick = { onToggleArchivedFilter(!showArchivedOnly) },
                label = { Text("Archived") }
            )
            folders.forEach { folder ->
                FilterChip(
                    selected = selectedFolderFilter == folder.id,
                    onClick = { onFolderFilter(if (selectedFolderFilter == folder.id) null else folder.id) },
                    label = { Text(folder.name) }
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ext.glassBorder)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (pinnedConvs.isNotEmpty()) {
                Text("PINNED CHATS", style = MaterialTheme.typography.labelSmall, color = ext.accentGlow, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                pinnedConvs.forEach { conv ->
                    SidebarConversationRow(
                        conversation = conv,
                        isActive = conv.id == activeConversationId && activeRoute == WorkspaceRoute.CHAT,
                        onClick = { onSelectConversation(conv) },
                        onRename = { renamingConv = conv },
                        onPin = { onPinConversation(conv) },
                        onArchive = { onArchiveConversation(conv) },
                        onMoveFolder = { movingConv = conv },
                        onShare = { onShareConversation(conv) },
                        onDelete = { onDeleteConversation(conv.id) }
                    )
                }
            }

            Text(
                if (showArchivedOnly) "ARCHIVED CHATS" else "RECENT CHATS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
            if (regularConvs.isEmpty() && pinnedConvs.isEmpty()) {
                Text(
                    "No conversations here yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            } else {
                regularConvs.forEach { conv ->
                    SidebarConversationRow(
                        conversation = conv,
                        isActive = conv.id == activeConversationId && activeRoute == WorkspaceRoute.CHAT,
                        onClick = { onSelectConversation(conv) },
                        onRename = { renamingConv = conv },
                        onPin = { onPinConversation(conv) },
                        onArchive = { onArchiveConversation(conv) },
                        onMoveFolder = { movingConv = conv },
                        onShare = { onShareConversation(conv) },
                        onDelete = { onDeleteConversation(conv.id) }
                    )
                }
            }

            if (folders.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("FOLDERS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                folders.forEach { f ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onFolderFilter(f.id) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp), tint = ext.accentGlow)
                        Spacer(Modifier.width(8.dp))
                        Text(f.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteFolder(f.id) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete folder", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ext.glassBorder)
            Text("ECOSYSTEM & AI TOOLS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))

            val navItems = listOf(
                Triple(WorkspaceRoute.CHAT, "Chat Workspace", Icons.Rounded.ChatBubbleOutline),
                Triple(WorkspaceRoute.PROJECTS, "Projects", Icons.Rounded.FolderSpecial),
                Triple(WorkspaceRoute.AGENTS, "AI Agents", Icons.Rounded.SmartToy),
                Triple(WorkspaceRoute.IMAGE_STUDIO, "Image Studio", Icons.Rounded.Image),
                Triple(WorkspaceRoute.DOCUMENT_DATA, "Document & CSV", Icons.Rounded.Description),
                Triple(WorkspaceRoute.RESEARCH, "Research Mode", Icons.Rounded.Science),
                Triple(WorkspaceRoute.CODING, "Code Assistant", Icons.Rounded.Code),
                Triple(WorkspaceRoute.WRITING, "Writing Assistant", Icons.Rounded.EditNote),
                Triple(WorkspaceRoute.LEARNING, "Learning Lab", Icons.Rounded.School),
                Triple(WorkspaceRoute.MEMORY, "Personal Memory", Icons.Rounded.Psychology),
                Triple(WorkspaceRoute.ADMIN_ARCH, "7-Layer & Health", Icons.Rounded.Layers),
                Triple(WorkspaceRoute.SETTINGS, "Settings & Help", Icons.Rounded.Settings)
            )
            navItems.forEach { (route, label, icon) ->
                val selected = activeRoute == route
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent,
                    onClick = { onNavigateRoute(route) },
                    modifier = Modifier.fillMaxWidth().testTag("nav_${route.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (selected) ext.accentGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ext.glassBorder)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "User avatar",
                    modifier = Modifier.size(34.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(displayName.firstOrNull()?.uppercase() ?: "O", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(displayName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (email.isNotBlank()) {
                    Text(email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out")
            }
        }
    }

    if (showCreateFolder) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolder = false },
            title = { Text("Create Conversation Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateFolder(folderName)
                        showCreateFolder = false
                    },
                    enabled = folderName.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateFolder = false }) { Text("Cancel") } }
        )
    }

    renamingConv?.let { target ->
        var titleInput by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renamingConv = null },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameConversation(target.id, titleInput)
                        renamingConv = null
                    },
                    enabled = titleInput.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renamingConv = null }) { Text("Cancel") } }
        )
    }

    movingConv?.let { target ->
        AlertDialog(
            onDismissRequest = { movingConv = null },
            title = { Text("Move to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (folders.isEmpty()) {
                        Text("Create a folder first using the folder icon at the top of the sidebar.")
                    } else {
                        folders.forEach { f ->
                            OutlinedButton(
                                onClick = {
                                    onMoveToFolder(target.id, f.id)
                                    movingConv = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(f.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { movingConv = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun SidebarConversationRow(
    conversation: Conversation,
    isActive: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onMoveFolder: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val ext = LocalOrbitxColors.current

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (conversation.pinned) {
                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = ext.accentGlow, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = conversation.title,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Conversation actions", modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(if (conversation.pinned) "Unpin" else "Pin") },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                        onClick = { menuOpen = false; onPin() }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                        onClick = { menuOpen = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Move to Folder") },
                        leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                        onClick = { menuOpen = false; onMoveFolder() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (conversation.archived) "Restore" else "Archive") },
                        leadingIcon = {
                            Icon(if (conversation.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, contentDescription = null)
                        },
                        onClick = { menuOpen = false; onArchive() }
                    )
                    DropdownMenuItem(
                        text = { Text("Share / Export") },
                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                        onClick = { menuOpen = false; onShare() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
    }
}
