package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ai.PollinationsCatalogResult
import com.example.data.local.ExportShareHelper
import com.example.data.local.IndexedDocument
import com.example.data.model.AiModelInfo
import com.example.data.model.TelemetryEvent
import com.example.data.model.UserMemory
import com.example.data.model.UserProfile
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalOrbitxColors
import com.example.ui.theme.OrbitxBadge
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    userProfile: UserProfile?,
    pollinationsToken: String,
    pollinationsStatus: PollinationsCatalogResult,
    onUpdatePreference: (String, Any) -> Unit,
    onSavePollinationsToken: (String) -> Unit,
    onRefreshPollinations: () -> Unit,
    onExportUserData: ((String) -> Unit) -> Unit,
    onClearAllHistory: () -> Unit,
    onDeleteAccount: (onDeleted: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalOrbitxColors.current
    val tabs = listOf("General", "Appearance", "AI & Pollinations", "Privacy & Access", "Help Center")
    var selectedTab by remember { mutableIntStateOf(0) }

    var customInstructions by remember(userProfile?.customInstructions) {
        mutableStateOf(userProfile?.customInstructions.orEmpty())
    }
    var tokenInput by remember(pollinationsToken) { mutableStateOf(pollinationsToken) }
    var showToken by remember { mutableStateOf(false) }

    var showClearDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 900.dp)) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            when (selectedTab) {
                0 -> {
                    GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("General Intelligence Preferences", style = MaterialTheme.typography.titleLarge)

                            Text("Default Language", style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("English", "Bengali", "Hindi", "Spanish", "French").forEach { lang ->
                                    FilterChip(
                                        selected = (userProfile?.defaultLanguage ?: "English") == lang,
                                        onClick = { onUpdatePreference("defaultLanguage", lang) },
                                        label = { Text(lang) }
                                    )
                                }
                            }

                            Text("Response Length", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("concise", "balanced", "detailed").forEach { len ->
                                    FilterChip(
                                        selected = (userProfile?.responseLength ?: "balanced") == len,
                                        onClick = { onUpdatePreference("responseLength", len) },
                                        label = { Text(len.replaceFirstChar { it.uppercase() }) }
                                    )
                                }
                            }

                            Text("Response Tone", style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("professional", "friendly", "formal", "simple", "creative").forEach { tone ->
                                    FilterChip(
                                        selected = (userProfile?.responseTone ?: "professional") == tone,
                                        onClick = { onUpdatePreference("responseTone", tone) },
                                        label = { Text(tone.replaceFirstChar { it.uppercase() }) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = customInstructions,
                                onValueChange = { customInstructions = it },
                                label = { Text("Global Custom Instructions") },
                                placeholder = { Text("e.g., Always include concise examples and highlight edge cases.") },
                                minLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onUpdatePreference("customInstructions", customInstructions.trim()) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Custom Instructions")
                            }
                        }
                    }
                }

                1 -> {
                    GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Visual Theme & Typography", style = MaterialTheme.typography.titleLarge)

                            Text("Theme Mode", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("dark" to "Midnight Dark", "light" to "Light Mode", "system" to "System").forEach { (id, label) ->
                                    FilterChip(
                                        selected = (userProfile?.themeMode ?: "dark") == id,
                                        onClick = { onUpdatePreference("themeMode", id) },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Text("Accent Glow", style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "electric_blue" to "Electric Blue",
                                    "cyan_pulse" to "Cyan Pulse",
                                    "indigo_nova" to "Indigo Nova",
                                    "emerald_orbit" to "Emerald Orbit"
                                ).forEach { (id, label) ->
                                    FilterChip(
                                        selected = (userProfile?.accentPreset ?: "electric_blue") == id,
                                        onClick = { onUpdatePreference("accentPreset", id) },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Text("Font Scale", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("small" to "Compact", "normal" to "Standard", "large" to "Large").forEach { (id, label) ->
                                    FilterChip(
                                        selected = (userProfile?.fontSizeScale ?: "normal") == id,
                                        onClick = { onUpdatePreference("fontSizeScale", id) },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            SettingToggleRow(
                                title = "Compact Mode",
                                subtitle = "Tighter vertical density for power-user workspaces",
                                checked = userProfile?.compactMode == true,
                                onCheckedChange = { onUpdatePreference("compactMode", it) }
                            )
                            SettingToggleRow(
                                title = "Reduced Motion",
                                subtitle = "Disable breathing orbital animations and mic pulses",
                                checked = userProfile?.reducedMotion == true,
                                onCheckedChange = { onUpdatePreference("reducedMotion", it) }
                            )
                        }
                    }
                }

                2 -> {
                    GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OrbitxBadge(text = "BUILT-IN ZERO-KEY AI ACTIVE", color = ext.success)
                            Text("AI Engine & Pollinations Gateway", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "ORBITX Built-In Core (Firebase AI Logic + App Check) provides instant chat, vision Q&A, and Image Studio replies with NO API key required.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider(color = ext.glassBorder)

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Pollinations Live Catalog", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        pollinationsStatus.statusMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (pollinationsStatus.online) ext.success else ext.warning
                                    )
                                }
                                OutlinedButton(onClick = onRefreshPollinations) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Test Live")
                                }
                            }

                            Text(
                                "Live model discovery via GET https://gen.pollinations.ai/v1/models requires no key. Sending prompts directly to Pollinations endpoints uses your optional user-authorized Pollinations token (stored only on this device).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = tokenInput,
                                onValueChange = { tokenInput = it },
                                label = { Text("Optional Pollinations Token (pk_ or sk_)") },
                                singleLine = true,
                                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showToken = !showToken }) {
                                        Icon(
                                            if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showToken) "Hide token" else "Show token"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("pollinations_token_input")
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onSavePollinationsToken(tokenInput) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Save Token")
                                }
                                OutlinedButton(
                                    onClick = {
                                        tokenInput = ""
                                        onSavePollinationsToken("")
                                    }
                                ) {
                                    Text("Clear")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://enter.pollinations.ai"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Authorize via Pollinations Pay (enter.pollinations.ai)")
                            }
                        }
                    }
                }

                3 -> {
                    GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Privacy, Security & Accessibility", style = MaterialTheme.typography.titleLarge)

                            SettingToggleRow(
                                title = "High Contrast Mode",
                                subtitle = "Pure black surface and sharp cyan borders for readability",
                                checked = userProfile?.highContrast == true,
                                onCheckedChange = { onUpdatePreference("highContrast", it) }
                            )
                            SettingToggleRow(
                                title = "Personal Memory Engine",
                                subtitle = "Include approved personal memory notes in chat prompts",
                                checked = userProfile?.memoryEnabled != false,
                                onCheckedChange = { onUpdatePreference("memoryEnabled", it) }
                            )

                            HorizontalDivider(color = ext.glassBorder)

                            OutlinedButton(
                                onClick = {
                                    onExportUserData { json ->
                                        ExportShareHelper.shareText(context, "ORBITX AI Data Export", json)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Export All Workspace Data (JSON)")
                            }

                            OutlinedButton(
                                onClick = { showClearDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Clear All Cloud Chat History", color = ext.warning)
                            }

                            Button(
                                onClick = { showDeleteDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Delete Account & All Data")
                            }

                            deleteError?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                4 -> {
                    GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("ORBITX AI Help Center", style = MaterialTheme.typography.titleLarge)
                            HelpTopic(
                                "1. Zero-Key Built-In AI + Live Pollinations",
                                "Chat, Image Studio, Vision Q&A, Research, Coding, Writing, Learning, and Docs/CSV work immediately with ORBITX Built-In Core. Open the Model Selector at the top bar to switch to any live Pollinations model."
                            )
                            HelpTopic(
                                "2. Document RAG & CSV Data Analyzer",
                                "Open Docs & Data from the sidebar or attach files inside Chat. PDF, DOCX, TXT, and CSV files are indexed on-device with TF-IDF chunk retrieval and real statistical charts."
                            )
                            HelpTopic(
                                "3. Voice Assistant & Temporary Chats",
                                "Tap the microphone in the composer for Android SpeechRecognizer input (English, Bengali, Hindi) and TextToSpeech read-aloud. Toggle Temporary Mode when you don't want messages saved."
                            )
                            HelpTopic(
                                "4. Roadmap (Planned Future Expansion)",
                                "Planned future capabilities include desktop web parity, mobile cloud plugins, team shared workspaces, and enterprise SSO. These roadmap items are planned and not yet active."
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear All Chat History?") },
            text = { Text("This permanently deletes all saved conversations and messages from your cloud account. Projects, agents, and memories remain intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearAllHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Clear History") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account Permanently?") },
            text = { Text("All conversations, projects, agents, memories, and telemetry records will be permanently deleted along with your Firebase account.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount({}, { err -> deleteError = err })
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Forever") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminArchitectureScreen(
    models: List<AiModelInfo>,
    pollinationsStatus: PollinationsCatalogResult,
    telemetryEvents: List<TelemetryEvent>,
    indexedDocs: List<IndexedDocument>,
    memories: List<UserMemory>,
    customInstructionsActive: Boolean,
    onRefreshPollinations: () -> Unit
) {
    val ext = LocalOrbitxColors.current
    var selectedLayerIndex by remember { mutableIntStateOf(0) }

    val layers = remember(models.size, pollinationsStatus.online, indexedDocs.size, memories.size, telemetryEvents.size, customInstructionsActive) {
        listOf(
            "1. Foundation Models" to "${models.size} total models (${models.count { it.requiresApiKey }} Pollinations Live, ${models.count { !it.requiresApiKey }} Built-In Zero-Key)",
            "2. System Instructions & Safety" to "Bilingual standards + anti-prompt-injection framing${if (customInstructionsActive) " + Global User Instructions active" else ""}",
            "3. Conversation Context Manager" to "Multi-turn sliding history + Temporary Chat isolation",
            "4. Personalization & Memory" to "${memories.count { it.approved }} approved personal memories active",
            "5. Knowledge Retrieval (RAG)" to "${indexedDocs.size} indexed document(s) in on-device TF-IDF store",
            "6. Tool Integration Layer" to "Image Studio, Vision Q&A, CSV Statistics Engine, OS Speech/TTS",
            "7. Evaluation & Telemetry" to "${telemetryEvents.size} recorded execution trace(s) + thumbs feedback"
        )
    }

    val totalReq = telemetryEvents.size
    val successCount = telemetryEvents.count { it.success }
    val successPct = if (totalReq == 0) 100 else (successCount * 100 / totalReq)
    val avgLatency = if (totalReq == 0) 0L else telemetryEvents.map { it.latencyMs }.average().toLong()
    val recentFailures = telemetryEvents.filter { !it.success }.take(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp)) {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = ext.accentGlow)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("7-Layer Intelligence Architecture & Health", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Live telemetry reflects your signed-in workspace session (user privacy isolated).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = onRefreshPollinations) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ping")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TelemetryKpiCard("Requests", "$totalReq", modifier = Modifier.weight(1f))
                        TelemetryKpiCard("Success Rate", "$successPct%", modifier = Modifier.weight(1f))
                        TelemetryKpiCard("Avg Latency", "${avgLatency}ms", modifier = Modifier.weight(1f))
                        TelemetryKpiCard(
                            "Pollinations",
                            if (pollinationsStatus.online) "${pollinationsStatus.latencyMs}ms" else "Offline",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("7-Layer Execution Stack", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    layers.forEachIndexed { idx, (title, detail) ->
                        val active = idx == selectedLayerIndex
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, if (active) ext.accentGlow else ext.glassBorder),
                            onClick = { selectedLayerIndex = idx },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, color = if (active) ext.accentGlow else MaterialTheme.colorScheme.onSurface)
                                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Recent Request Latency Telemetry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    val latencies = telemetryEvents.take(12).reversed()
                    if (latencies.isEmpty()) {
                        Text(
                            "Send a chat prompt or generate an image to populate real-time latency bars.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val barColor = ext.accentGlow
                        val failColor = MaterialTheme.colorScheme.error
                        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                            val maxLat = (latencies.maxOfOrNull { it.latencyMs } ?: 1000L).coerceAtLeast(100L).toFloat()
                            val slotW = size.width / latencies.size.coerceAtLeast(1)
                            latencies.forEachIndexed { i, ev ->
                                val ratio = (ev.latencyMs / maxLat).coerceIn(0.08f, 1f)
                                val h = ratio * (size.height - 16f)
                                drawRect(
                                    color = if (ev.success) barColor else failColor,
                                    topLeft = Offset(i * slotW + slotW * 0.2f, size.height - h),
                                    size = Size(slotW * 0.6f, h)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (recentFailures.isEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (recentFailures.isEmpty()) ext.success else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (recentFailures.isEmpty()) "No failed requests logged in this workspace." else "${recentFailures.size} recent error(s) captured:",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    recentFailures.forEach { err ->
                        Text(
                            text = "• [${err.modelId}] ${err.errorMessage ?: "Unknown failure"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun HelpTopic(title: String, body: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = LocalOrbitxColors.current.accentGlow)
        Spacer(Modifier.height(2.dp))
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TelemetryKpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, LocalOrbitxColors.current.glassBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = LocalOrbitxColors.current.accentGlow)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
