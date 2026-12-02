package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.OrbitxAiOrchestrator
import com.example.data.ai.PollinationsCatalogResult
import com.example.data.ai.TurnHistoryItem
import com.example.data.firebase.OrbitxRepository
import com.example.data.local.DocumentRagEngine
import com.example.data.model.AiAgent
import com.example.data.model.AiModelInfo
import com.example.data.model.BuiltInAgentCatalog
import com.example.data.model.ChatFolder
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.ModelCategory
import com.example.data.model.ModelSource
import com.example.data.model.ProjectWorkspace
import com.example.data.model.TelemetryEvent
import com.example.data.model.UserMemory
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRoute
import com.example.data.prefs.AppPreferencesStore
import com.example.data.prefs.LocalAppPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainChatVM"

sealed interface StreamUiState<out T> {
    data object Loading : StreamUiState<Nothing>
    data class Success<T>(val data: T) : StreamUiState<T>
    data class Error(val message: String) : StreamUiState<Nothing>
}

data class AppNotification(
    val id: String,
    val title: String,
    val detail: String,
    val isError: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ChatComposerState(
    val activeRoute: WorkspaceRoute = WorkspaceRoute.CHAT,
    val activeConversationId: String? = null,
    val temporaryChatMode: Boolean = false,
    val temporaryMessages: List<ChatMessage> = emptyList(),
    val streamingText: String = "",
    val isGenerating: Boolean = false,
    val activeError: String? = null,
    val searchQuery: String = "",
    val selectedFolderFilter: String? = null,
    val showArchivedOnly: Boolean = false,
    val selectedAgentId: String? = null,
    val selectedProjectId: String? = null,
    val attachedBitmap: Bitmap? = null,
    val attachedImageName: String? = null,
    val languageOverride: String? = null,
    val toneOverride: String? = null,
    val lengthOverride: String? = null,
    val editingMessageId: String? = null
)

class MainChatViewModel(
    private val repository: OrbitxRepository,
    private val prefsStore: AppPreferencesStore,
    private val orchestrator: OrbitxAiOrchestrator,
    private val ragEngine: DocumentRagEngine,
    private val currentUserId: String
) : ViewModel() {

    val localPrefs: StateFlow<LocalAppPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalAppPreferences())

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { err -> handleFlowFailure("profile", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val folders: StateFlow<List<ChatFolder>> = repository.observeFolders(currentUserId)
        .catch { err -> handleFlowFailure("folders", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val conversations: StateFlow<StreamUiState<List<Conversation>>> = repository.observeConversations(currentUserId)
        .map<List<Conversation>, StreamUiState<List<Conversation>>> { StreamUiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            emit(StreamUiState.Error(root.message ?: "Failed to load conversations"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamUiState.Loading)

    val projects: StateFlow<List<ProjectWorkspace>> = repository.observeProjects(currentUserId)
        .catch { err -> handleFlowFailure("projects", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customAgents: StateFlow<List<AiAgent>> = repository.observeAgents(currentUserId)
        .catch { err -> handleFlowFailure("agents", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val memories: StateFlow<List<UserMemory>> = repository.observeMemories(currentUserId)
        .catch { err -> handleFlowFailure("memories", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val telemetryEvents: StateFlow<List<TelemetryEvent>> = repository.observeTelemetry(currentUserId)
        .catch { err -> handleFlowFailure("telemetry", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _composer = MutableStateFlow(ChatComposerState())
    val composer: StateFlow<ChatComposerState> = _composer.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeMessages: StateFlow<List<ChatMessage>> = _composer
        .map { it.activeConversationId to it.temporaryChatMode }
        .flatMapLatest { (convId, isTemp) ->
            if (isTemp || convId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeMessages(currentUserId, convId)
                    .catch { err -> handleFlowFailure("messages", err) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _models = MutableStateFlow(orchestrator.getBuiltInModels())
    val models: StateFlow<List<AiModelInfo>> = _models.asStateFlow()

    private val _pollinationsStatus = MutableStateFlow(
        PollinationsCatalogResult(emptyList(), 0L, false, "Discovering live Pollinations models...")
    )
    val pollinationsStatus: StateFlow<PollinationsCatalogResult> = _pollinationsStatus.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private var activeGenerationJob: Job? = null
    private var lastPromptForRetry: String? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
        refreshLiveModels()
    }

    fun refreshLiveModels() {
        viewModelScope.launch {
            val result = orchestrator.refreshPollinationsCatalog()
            _pollinationsStatus.value = result
            val builtIn = orchestrator.getBuiltInModels()
            _models.value = builtIn + result.models
            if (!result.online) {
                pushNotification("Pollinations Catalog Offline", result.statusMessage, isError = false)
            }
        }
    }

    fun navigateTo(route: WorkspaceRoute) {
        _composer.value = _composer.value.copy(activeRoute = route)
        viewModelScope.launch { prefsStore.recordRecentTool(route.title) }
    }

    fun startNewChat(projectId: String? = null, agentId: String? = null, temporary: Boolean = false) {
        stopGeneration()
        _composer.value = _composer.value.copy(
            activeRoute = WorkspaceRoute.CHAT,
            activeConversationId = null,
            temporaryChatMode = temporary,
            temporaryMessages = emptyList(),
            streamingText = "",
            activeError = null,
            selectedProjectId = projectId,
            selectedAgentId = agentId,
            editingMessageId = null
        )
    }

    fun selectConversation(conversation: Conversation) {
        stopGeneration()
        _composer.value = _composer.value.copy(
            activeRoute = WorkspaceRoute.CHAT,
            activeConversationId = conversation.id,
            temporaryChatMode = false,
            temporaryMessages = emptyList(),
            streamingText = "",
            activeError = null,
            selectedProjectId = conversation.projectId,
            selectedAgentId = conversation.agentId,
            editingMessageId = null
        )
        viewModelScope.launch {
            prefsStore.setSelectedModel(conversation.modelId)
        }
    }

    fun selectModel(model: AiModelInfo) {
        viewModelScope.launch {
            prefsStore.setSelectedModel(model.id)
            val convId = _composer.value.activeConversationId
            if (!convId.isNullOrBlank() && !_composer.value.temporaryChatMode) {
                repository.updateConversation(
                    convId,
                    mapOf("modelId" to model.id, "providerLabel" to model.source.badge)
                )
            }
        }
    }

    fun getSelectedModel(): AiModelInfo {
        val currentId = localPrefs.value.selectedModelId
        return _models.value.firstOrNull { it.id == currentId }
            ?: orchestrator.getBuiltInModels().first()
    }

    fun setTemporaryMode(enabled: Boolean) {
        _composer.value = _composer.value.copy(
            temporaryChatMode = enabled,
            activeConversationId = if (enabled) null else _composer.value.activeConversationId,
            temporaryMessages = emptyList()
        )
    }

    fun setSearchQuery(query: String) {
        _composer.value = _composer.value.copy(searchQuery = query)
    }

    fun setFolderFilter(folderId: String?) {
        _composer.value = _composer.value.copy(selectedFolderFilter = folderId, showArchivedOnly = false)
    }

    fun setShowArchivedOnly(show: Boolean) {
        _composer.value = _composer.value.copy(showArchivedOnly = show, selectedFolderFilter = null)
    }

    fun attachImage(bitmap: Bitmap?, name: String?) {
        _composer.value = _composer.value.copy(attachedBitmap = bitmap, attachedImageName = name)
    }

    fun setOverrides(language: String?, tone: String?, length: String?) {
        _composer.value = _composer.value.copy(
            languageOverride = language,
            toneOverride = tone,
            lengthOverride = length
        )
    }

    fun setSelectedAgent(agentId: String?) {
        _composer.value = _composer.value.copy(selectedAgentId = agentId)
    }

    fun setSelectedProject(projectId: String?) {
        _composer.value = _composer.value.copy(selectedProjectId = projectId)
    }

    fun sendMessage(rawText: String, useRagContext: Boolean = true) {
        val prompt = rawText.trim()
        val state = _composer.value
        if (prompt.isEmpty() && state.attachedBitmap == null) return
        val effectivePrompt = prompt.ifEmpty { "Please describe and analyze this image." }
        lastPromptForRetry = effectivePrompt

        val editingId = state.editingMessageId
        _composer.value = state.copy(editingMessageId = null, activeError = null)

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            val selectedModel = getSelectedModel()
            val token = localPrefs.value.pollinationsToken
            val attachBmp = state.attachedBitmap
            val attachName = state.attachedImageName
            _composer.value = _composer.value.copy(
                isGenerating = true,
                streamingText = "",
                attachedBitmap = null,
                attachedImageName = null
            )

            val isTemp = _composer.value.temporaryChatMode
            var convId = _composer.value.activeConversationId

            if (!isTemp && convId == null) {
                val createRes = repository.createConversation(
                    title = effectivePrompt.take(48),
                    modelId = selectedModel.id,
                    providerLabel = selectedModel.source.badge,
                    folderId = _composer.value.selectedFolderFilter,
                    projectId = _composer.value.selectedProjectId,
                    agentId = _composer.value.selectedAgentId,
                    temporary = false
                )
                createRes.onSuccess { newId ->
                    convId = newId
                    _composer.value = _composer.value.copy(activeConversationId = newId)
                }.onFailure { err ->
                    _composer.value = _composer.value.copy(
                        isGenerating = false,
                        activeError = err.localizedMessage ?: "Failed to create conversation."
                    )
                    return@launch
                }
            }

            // Persist or append user message
            if (isTemp) {
                val userMsg = ChatMessage(
                    id = "tmp_${System.currentTimeMillis()}",
                    userId = currentUserId,
                    conversationId = "temp",
                    role = "user",
                    content = effectivePrompt,
                    attachmentSummary = attachName
                )
                _composer.value = _composer.value.copy(
                    temporaryMessages = _composer.value.temporaryMessages + userMsg
                )
            } else if (convId != null) {
                if (editingId != null) {
                    repository.updateMessageContent(convId!!, editingId, effectivePrompt)
                } else {
                    repository.addMessage(
                        conversationId = convId!!,
                        role = "user",
                        content = effectivePrompt,
                        attachmentSummary = attachName
                    )
                }
            }

            // Build 7-layer context
            val currentList = if (isTemp) _composer.value.temporaryMessages else activeMessages.value
            val history = currentList.dropLast(1).map { TurnHistoryItem(it.role, it.content) }
            val ragChunks = if (useRagContext) {
                ragEngine.retrieveTopChunks(effectivePrompt, topK = 4).map {
                    "${it.chunk.docName} (Chunk ${it.chunk.chunkIndex}): ${it.chunk.text}"
                }
            } else emptyList()

            val activeAgent = resolveActiveAgent(_composer.value.selectedAgentId)
            val activeProject = projects.value.firstOrNull { it.id == _composer.value.selectedProjectId }
            val sysInstruction = orchestrator.buildSystemInstructions(
                userProfile = userProfile.value,
                activeAgent = activeAgent,
                activeProject = activeProject,
                memories = memories.value,
                ragExcerpts = ragChunks,
                languageOverride = _composer.value.languageOverride,
                toneOverride = _composer.value.toneOverride,
                lengthOverride = _composer.value.lengthOverride
            )

            val startMs = System.currentTimeMillis()
            val accumulated = StringBuilder()
            try {
                orchestrator.streamReply(
                    selectedModel = selectedModel,
                    pollinationsToken = token,
                    systemInstruction = sysInstruction,
                    history = history,
                    userPrompt = effectivePrompt,
                    attachedBitmap = attachBmp
                ).collect { delta ->
                    accumulated.append(delta)
                    _composer.value = _composer.value.copy(streamingText = accumulated.toString())
                }

                val latency = System.currentTimeMillis() - startMs
                val finalAnswer = accumulated.toString().trim()
                if (finalAnswer.isBlank()) {
                    throw IllegalStateException("AI model returned an empty response.")
                }

                if (isTemp) {
                    val assistantMsg = ChatMessage(
                        id = "tmp_a_${System.currentTimeMillis()}",
                        userId = currentUserId,
                        conversationId = "temp",
                        role = "assistant",
                        content = finalAnswer,
                        modelUsed = selectedModel.id,
                        providerBadge = selectedModel.source.badge,
                        latencyMs = latency
                    )
                    _composer.value = _composer.value.copy(
                        temporaryMessages = _composer.value.temporaryMessages + assistantMsg,
                        streamingText = "",
                        isGenerating = false
                    )
                } else if (convId != null) {
                    repository.addMessage(
                        conversationId = convId!!,
                        role = "assistant",
                        content = finalAnswer,
                        modelUsed = selectedModel.id,
                        providerBadge = selectedModel.source.badge,
                        latencyMs = latency
                    )
                    repository.updateConversation(
                        convId!!,
                        mapOf("lastPreview" to finalAnswer.take(180), "modelId" to selectedModel.id)
                    )
                    repository.logTelemetry(
                        eventType = "chat_completion",
                        modelId = selectedModel.id,
                        provider = selectedModel.source.badge,
                        latencyMs = latency,
                        success = true
                    )
                    _composer.value = _composer.value.copy(streamingText = "", isGenerating = false)
                }
            } catch (e: CancellationException) {
                val partial = accumulated.toString().trim()
                if (partial.isNotEmpty() && !isTemp && convId != null) {
                    repository.addMessage(
                        conversationId = convId!!,
                        role = "assistant",
                        content = "$partial\n\n*[Generation stopped]*",
                        modelUsed = selectedModel.id,
                        providerBadge = selectedModel.source.badge,
                        latencyMs = System.currentTimeMillis() - startMs
                    )
                }
                _composer.value = _composer.value.copy(streamingText = "", isGenerating = false)
                throw e
            } catch (e: Exception) {
                val latency = System.currentTimeMillis() - startMs
                val msg = e.localizedMessage ?: "Failed to generate reply."
                Log.e(TAG, "Chat generation error", e)
                repository.logTelemetry(
                    eventType = "chat_completion",
                    modelId = selectedModel.id,
                    provider = selectedModel.source.badge,
                    latencyMs = latency,
                    success = false,
                    errorMessage = msg
                )
                pushNotification("Generation Error", msg, isError = true)
                _composer.value = _composer.value.copy(
                    streamingText = "",
                    isGenerating = false,
                    activeError = msg
                )
            }
        }
    }

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _composer.value = _composer.value.copy(isGenerating = false)
    }

    fun retryLastPrompt() {
        val last = lastPromptForRetry ?: return
        sendMessage(last)
    }

    fun regenerateLastResponse() {
        val msgs = if (_composer.value.temporaryChatMode) _composer.value.temporaryMessages else activeMessages.value
        val lastUser = msgs.lastOrNull { it.role == "user" } ?: return
        sendMessage(lastUser.content)
    }

    fun startEditingMessage(message: ChatMessage) {
        _composer.value = _composer.value.copy(editingMessageId = message.id)
    }

    fun cancelEditingMessage() {
        _composer.value = _composer.value.copy(editingMessageId = null)
    }

    fun switchToBuiltInDefault() {
        val builtIn = orchestrator.getBuiltInModels().first()
        selectModel(builtIn)
        _composer.value = _composer.value.copy(activeError = null)
    }

    fun setMessageFeedback(messageId: String, feedback: String) {
        val convId = _composer.value.activeConversationId ?: return
        if (_composer.value.temporaryChatMode) return
        viewModelScope.launch {
            repository.updateMessageFeedback(convId, messageId, feedback)
        }
    }

    // --- CONVERSATION ORGANIZATION ---
    fun renameConversation(conversationId: String, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.updateConversation(conversationId, mapOf("title" to newTitle.trim().take(120)))
        }
    }

    fun togglePinConversation(conversation: Conversation) {
        viewModelScope.launch {
            repository.updateConversation(conversation.id, mapOf("pinned" to !conversation.pinned))
        }
    }

    fun toggleArchiveConversation(conversation: Conversation) {
        viewModelScope.launch {
            repository.updateConversation(conversation.id, mapOf("archived" to !conversation.archived))
        }
    }

    fun toggleShareConversation(conversation: Conversation) {
        viewModelScope.launch {
            repository.updateConversation(conversation.id, mapOf("shared" to !conversation.shared))
        }
    }

    fun moveConversationToFolder(conversationId: String, folderId: String?) {
        viewModelScope.launch {
            if (folderId != null) {
                repository.updateConversation(conversationId, mapOf("folderId" to folderId))
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            repository.deleteConversation(conversationId)
            if (_composer.value.activeConversationId == conversationId) {
                startNewChat()
            }
        }
    }

    fun createFolder(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createFolder(name) }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch { repository.deleteFolder(folderId) }
    }

    // --- PROJECTS, AGENTS, MEMORIES, SETTINGS ---
    fun saveProject(projectId: String?, title: String, desc: String, instructions: String, modelId: String, docs: List<String>) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveProject(projectId, title, desc, instructions, modelId, docs)
                .onSuccess { pushNotification("Project Saved", "Project '$title' updated.") }
                .onFailure { pushNotification("Project Error", it.localizedMessage ?: "Save failed", isError = true) }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch { repository.deleteProject(projectId) }
    }

    fun saveAgent(agentId: String?, name: String, desc: String, iconKey: String, instructions: String, modelId: String, tasks: List<String>) {
        if (name.isBlank() || instructions.isBlank()) return
        viewModelScope.launch {
            repository.saveAgent(agentId, name, desc, iconKey, instructions, modelId, tasks)
                .onSuccess { pushNotification("Agent Saved", "Agent '$name' ready.") }
                .onFailure { pushNotification("Agent Error", it.localizedMessage ?: "Save failed", isError = true) }
        }
    }

    fun deleteAgent(agentId: String) {
        viewModelScope.launch { repository.deleteAgent(agentId) }
    }

    fun saveMemory(memoryId: String?, category: String, content: String, approved: Boolean = true) {
        if (content.isBlank()) return
        viewModelScope.launch { repository.saveMemory(memoryId, category, content, approved) }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch { repository.deleteMemory(memoryId) }
    }

    fun updateProfilePreference(key: String, value: Any) {
        viewModelScope.launch { repository.updateProfilePreferences(mapOf(key to value)) }
    }

    fun savePollinationsToken(token: String) {
        viewModelScope.launch {
            prefsStore.setPollinationsToken(token)
            pushNotification(
                "Pollinations Token Updated",
                if (token.isBlank()) "Cleared Pollinations key; Built-In Zero-Key mode active."
                else "Pollinations token saved securely on-device."
            )
        }
    }

    fun exportUserData(onReady: (String) -> Unit) {
        viewModelScope.launch {
            repository.exportAllUserDataJson()
                .onSuccess(onReady)
                .onFailure { pushNotification("Export Error", it.localizedMessage ?: "Export failed", isError = true) }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllChatHistory()
                .onSuccess {
                    startNewChat()
                    pushNotification("History Cleared", "All cloud conversations deleted.")
                }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            prefsStore.clearSensitiveTokens()
            repository.deleteAccountDataAndUser()
                .onSuccess { onDeleted() }
                .onFailure { onError(it.localizedMessage ?: "Re-sign-in may be required before deleting account.") }
        }
    }

    fun dismissError() {
        _composer.value = _composer.value.copy(activeError = null)
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    fun pushNotification(title: String, detail: String, isError: Boolean = false) {
        val item = AppNotification(
            id = "n_${System.currentTimeMillis()}_${_notifications.value.size}",
            title = title,
            detail = detail,
            isError = isError
        )
        _notifications.value = (listOf(item) + _notifications.value).take(20)
    }

    private fun resolveActiveAgent(agentId: String?): AiAgent? {
        if (agentId == null) return null
        customAgents.value.firstOrNull { it.id == agentId }?.let { return it }
        val tpl = BuiltInAgentCatalog.defaults.firstOrNull { it.id == agentId } ?: return null
        return AiAgent(
            id = tpl.id,
            userId = currentUserId,
            name = tpl.name,
            description = tpl.description,
            iconKey = tpl.iconKey,
            systemInstructions = tpl.systemInstructions,
            preferredModelId = tpl.preferredModelId,
            suggestedTasks = tpl.suggestedTasks
        )
    }

    private fun unwrapFirestoreError(err: Throwable): Throwable {
        val fs = generateSequence(err) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fs == null && err is CancellationException) throw err
        return fs ?: err
    }

    private fun handleFlowFailure(label: String, err: Throwable) {
        val root = unwrapFirestoreError(err)
        Log.w(TAG, "Stream error on $label: ${root.message}")
    }

    companion object {
        fun provideFactory(
            repository: OrbitxRepository,
            prefsStore: AppPreferencesStore,
            orchestrator: OrbitxAiOrchestrator,
            ragEngine: DocumentRagEngine,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MainChatViewModel(repository, prefsStore, orchestrator, ragEngine, currentUserId)
            }
        }
    }
}
