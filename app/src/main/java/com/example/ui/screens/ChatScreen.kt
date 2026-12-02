package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ExportShareHelper
import com.example.data.local.IndexedDocument
import com.example.data.model.AiModelInfo
import com.example.data.model.ChatMessage
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRoute
import com.example.ui.components.MarkdownRenderer
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalOrbitxColors
import com.example.ui.theme.OrbitxBadge
import com.example.ui.theme.OrbitxHeroOrb
import com.example.ui.viewmodel.ChatComposerState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    userProfile: UserProfile?,
    composerState: ChatComposerState,
    messages: List<ChatMessage>,
    selectedModel: AiModelInfo,
    indexedDocs: List<IndexedDocument>,
    reducedMotion: Boolean,
    isSpeaking: Boolean,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerate: () -> Unit,
    onRetry: () -> Unit,
    onSwitchToBuiltIn: () -> Unit,
    onEditMessageStart: (ChatMessage) -> Unit,
    onCancelEdit: () -> Unit,
    onFeedback: (String, String) -> Unit,
    onAttachBitmap: (Bitmap?, String?) -> Unit,
    onIngestDocumentUri: (android.net.Uri) -> Unit,
    onOpenVoice: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onUpdateOverrides: (String?, String?, String?) -> Unit,
    onToggleTemporary: (Boolean) -> Unit,
    onNavigateRoute: (WorkspaceRoute) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalOrbitxColors.current
    var inputText by remember { mutableStateOf("") }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                @Suppress("DEPRECATION")
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                onAttachBitmap(bmp, "Image attached")
            } catch (_: Exception) {
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onIngestDocumentUri(uri)
        }
    }

    LaunchedEffect(composerState.editingMessageId) {
        val id = composerState.editingMessageId
        if (id != null) {
            messages.firstOrNull { it.id == id }?.let { inputText = it.content }
        }
    }

    LaunchedEffect(messages.size, composerState.streamingText.length) {
        if (messages.isNotEmpty() || composerState.streamingText.isNotEmpty()) {
            val target = (messages.size + if (composerState.isGenerating) 1 else 0).coerceAtLeast(1) - 1
            listState.animateScrollToItem(target)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 860.dp)
        ) {
            if (messages.isEmpty() && !composerState.isGenerating) {
                WelcomeOrbitalHero(
                    displayName = userProfile?.displayName?.substringBefore(" ") ?: "Explorer",
                    temporaryMode = composerState.temporaryChatMode,
                    reducedMotion = reducedMotion,
                    onSelectPrompt = { prompt ->
                        inputText = prompt
                    },
                    onNavigateRoute = onNavigateRoute
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        if (msg.role == "user") {
                            UserMessageBubble(
                                message = msg,
                                onEdit = { onEditMessageStart(msg) }
                            )
                        } else {
                            AssistantMessageCard(
                                message = msg,
                                isSpeaking = isSpeaking,
                                onCopy = { ExportShareHelper.copyToClipboard(context, "ORBITX Response", msg.content) },
                                onShare = { ExportShareHelper.shareText(context, "ORBITX AI Answer", msg.content) },
                                onRegenerate = onRegenerate,
                                onFeedback = { fb -> onFeedback(msg.id, fb) },
                                onSpeak = { if (isSpeaking) onStopSpeaking() else onSpeakText(msg.content) }
                            )
                        }
                    }

                    if (composerState.isGenerating) {
                        item(key = "streaming_bubble") {
                            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = ext.accentGlow
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${selectedModel.name} is thinking...",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.accentGlow
                                        )
                                    }
                                    if (composerState.streamingText.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        MarkdownRenderer(
                                            markdown = composerState.streamingText,
                                            collapsibleLongText = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active error banner with Retry & Built-In fallback
        composerState.activeError?.let { err ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRetry) { Text("Retry") }
                        Button(onClick = onSwitchToBuiltIn) { Text("Use Built-In Core") }
                    }
                }
            }
        }

        // Attachment / RAG status strip
        if (composerState.attachedBitmap != null || indexedDocs.isNotEmpty() || composerState.editingMessageId != null) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                composerState.attachedBitmap?.let { bmp ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, ext.glassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Attached preview",
                                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Image ready", style = MaterialTheme.typography.labelSmall)
                            IconButton(onClick = { onAttachBitmap(null, null) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove image", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                if (indexedDocs.isNotEmpty()) {
                    OrbitxBadge(text = "RAG Active: ${indexedDocs.size} doc(s)")
                }
                if (composerState.editingMessageId != null) {
                    OrbitxBadge(text = "Editing prompt", color = ext.warning)
                    TextButton(onClick = onCancelEdit) { Text("Cancel") }
                }
            }
        }

        // Floating Glassmorphic Composer
        GlassCard(
            cornerRadius = 24.dp,
            borderColor = ext.glassBorder,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .fillMaxWidth()
                .widthIn(max = 860.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask Anything... (English, বাংলা, हिन्दी)") },
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_prompt_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        IconButton(
                            onClick = { showAttachMenu = true },
                            modifier = Modifier.testTag("attach_button")
                        ) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = "Attach image or document")
                        }
                        DropdownMenu(expanded = showAttachMenu, onDismissRequest = { showAttachMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Attach Image (Vision Q&A)") },
                                leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                                onClick = {
                                    showAttachMenu = false
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Attach Document (PDF, DOCX, TXT, CSV)") },
                                leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                                onClick = {
                                    showAttachMenu = false
                                    docPicker.launch(arrayOf("*/*"))
                                }
                            )
                        }
                    }

                    Box {
                        IconButton(onClick = { showOptionsMenu = true }) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Response tone, length, and language options")
                        }
                        DropdownMenu(expanded = showOptionsMenu, onDismissRequest = { showOptionsMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (composerState.temporaryChatMode) "Temporary Mode: ON" else "Temporary Mode: OFF") },
                                onClick = {
                                    onToggleTemporary(!composerState.temporaryChatMode)
                                    showOptionsMenu = false
                                }
                            )
                            listOf("English", "Bengali", "Hindi").forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text("Language: $lang") },
                                    onClick = {
                                        onUpdateOverrides(lang, composerState.toneOverride, composerState.lengthOverride)
                                        showOptionsMenu = false
                                    }
                                )
                            }
                            listOf("concise", "balanced", "detailed").forEach { len ->
                                DropdownMenuItem(
                                    text = { Text("Length: ${len.replaceFirstChar { it.uppercase() }}") },
                                    onClick = {
                                        onUpdateOverrides(composerState.languageOverride, composerState.toneOverride, len)
                                        showOptionsMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = selectedModel.name.substringBefore(" ("),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.accentGlow,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                    )

                    IconButton(
                        onClick = onOpenVoice,
                        modifier = Modifier.testTag("voice_mic_button")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Voice input and speech controls")
                    }

                    Spacer(Modifier.width(4.dp))

                    if (composerState.isGenerating) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .size(44.dp)
                                .clickable { onStopGeneration() }
                                .testTag("stop_generation_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Stop generation", tint = Color.White)
                            }
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(44.dp)
                                .clickable {
                                    val sending = inputText
                                    if (sending.isNotBlank() || composerState.attachedBitmap != null) {
                                        inputText = ""
                                        onSendMessage(sending)
                                    }
                                }
                                .testTag("send_message_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send message",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeOrbitalHero(
    displayName: String,
    temporaryMode: Boolean,
    reducedMotion: Boolean,
    onSelectPrompt: (String) -> Unit,
    onNavigateRoute: (WorkspaceRoute) -> Unit
) {
    val ext = LocalOrbitxColors.current
    val suggestedPrompts = listOf(
        "Explain something to me" to "Explain quantum entanglement simply with an everyday analogy.",
        "Write professional content" to "Write a crisp executive launch announcement for our new product.",
        "Help me build a website" to "Design a responsive landing page layout in clean HTML and CSS.",
        "Analyze a document" to "What are the best steps to summarize and extract insights from a dense PDF?",
        "Generate an image" to "Describe a futuristic midnight-blue orbital station concept I can render in Image Studio.",
        "Research a topic" to "Provide a structured research briefing on solid-state EV battery breakthroughs.",
        "Help me learn programming" to "Teach me Kotlin Coroutines and Flow step by step with practical examples."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        OrbitxHeroOrb(size = 86.dp, reducedMotion = reducedMotion)
        Spacer(Modifier.height(14.dp))
        if (temporaryMode) {
            OrbitxBadge(text = "TEMPORARY CHAT • NOT SAVED TO HISTORY", color = ext.warning)
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = "Ready to Create Something New, $displayName?",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Your Intelligence. Beyond Limits.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            suggestedPrompts.forEach { (label, prompt) ->
                FilterChip(
                    selected = false,
                    onClick = { onSelectPrompt(prompt) },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickStudioCard(
                icon = Icons.Rounded.Image,
                title = "Image Studio",
                desc = "Create visuals & analyze photos.",
                modifier = Modifier.weight(1f),
                onClick = { onNavigateRoute(WorkspaceRoute.IMAGE_STUDIO) }
            )
            QuickStudioCard(
                icon = Icons.Rounded.Description,
                title = "Docs & CSV",
                desc = "PDF RAG & data statistics.",
                modifier = Modifier.weight(1f),
                onClick = { onNavigateRoute(WorkspaceRoute.DOCUMENT_DATA) }
            )
            QuickStudioCard(
                icon = Icons.Rounded.Code,
                title = "Dev Studio",
                desc = "Generate, debug & convert code.",
                modifier = Modifier.weight(1f),
                onClick = { onNavigateRoute(WorkspaceRoute.CODING) }
            )
        }
    }
}

@Composable
private fun QuickStudioCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        cornerRadius = 18.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = LocalOrbitxColors.current.accentGlow, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun UserMessageBubble(
    message: ChatMessage,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.widthIn(max = 620.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                message.attachmentSummary?.let {
                    OrbitxBadge(text = it)
                    Spacer(Modifier.height(6.dp))
                }
                Text(text = message.content, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formatTimestamp(message.createdAt?.toDate()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Edit and resend",
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantMessageCard(
    message: ChatMessage,
    isSpeaking: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onRegenerate: () -> Unit,
    onFeedback: (String) -> Unit,
    onSpeak: () -> Unit
) {
    val ext = LocalOrbitxColors.current
    GlassCard(
        cornerRadius = 20.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ext.accentGlow, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = message.modelUsed ?: "ORBITX AI",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.accentGlow
                )
                Spacer(Modifier.width(8.dp))
                if (!message.providerBadge.isNullOrBlank()) {
                    OrbitxBadge(text = message.providerBadge)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = buildString {
                        append(formatTimestamp(message.createdAt?.toDate()))
                        if (message.latencyMs > 0) append(" • ${message.latencyMs}ms")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            MarkdownRenderer(markdown = message.content)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy response", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRegenerate, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate response", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onSpeak, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                        contentDescription = if (isSpeaking) "Stop speaking" else "Speak response",
                        tint = if (isSpeaking) ext.accentGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share response", modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = { onFeedback(if (message.feedback == "up") "none" else "up") },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Rounded.ThumbUp,
                        contentDescription = "Like response",
                        tint = if (message.feedback == "up") ext.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onFeedback(if (message.feedback == "down") "none" else "down") },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Rounded.ThumbDown,
                        contentDescription = "Dislike response",
                        tint = if (message.feedback == "down") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun formatTimestamp(date: Date?): String {
    if (date == null) return "Just now"
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
}
