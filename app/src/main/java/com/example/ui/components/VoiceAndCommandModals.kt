package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.data.local.VoiceUiState
import com.example.data.model.WorkspaceRoute
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalOrbitxColors
import com.example.ui.theme.OrbitxBadge
import com.example.ui.viewmodel.AppNotification

@Composable
fun VoiceAssistantDialog(
    voiceState: VoiceUiState,
    reducedMotion: Boolean,
    onLanguageChange: (String) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalOrbitxColors.current
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onStartListening()
        } else {
            permissionDeniedNote = true
        }
    }

    val pulse = if (reducedMotion || !voiceState.listening) 1f else {
        val inf = rememberInfiniteTransition(label = "voice_pulse")
        val anim by inf.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "mic_scale"
        )
        anim
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrbitxBadge(text = "ON-DEVICE OS SPEECH")
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close voice dialog")
                    }
                }
                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .scale(pulse)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = if (voiceState.listening) 0.35f else 0.16f))
                        .border(2.dp, ext.accentGlow, CircleShape)
                        .clickable {
                            if (voiceState.listening) {
                                onStopListening()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onStartListening() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (voiceState.listening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                        contentDescription = if (voiceState.listening) "Stop listening" else "Start voice input",
                        tint = ext.accentGlow,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (voiceState.listening) "Listening..." else "Tap microphone to speak",
                    style = MaterialTheme.typography.titleMedium
                )
                if (voiceState.partialTranscript.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "\"${voiceState.partialTranscript}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.accentGlow
                    )
                }
                if (permissionDeniedNote) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Microphone permission is required for voice-to-text input.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                voiceState.statusMessage?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("Recognition & TTS Language", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("en-US" to "English", "bn-BD" to "বাংলা", "hi-IN" to "हिन्दी").forEach { (tag, label) ->
                        FilterChip(
                            selected = voiceState.languageTag == tag,
                            onClick = { onLanguageChange(tag) },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Speech Speed", style = MaterialTheme.typography.labelMedium)
                    Text("${String.format(java.util.Locale.US, "%.1f", voiceState.speechRate)}x", style = MaterialTheme.typography.labelSmall)
                }
                Slider(
                    value = voiceState.speechRate,
                    onValueChange = onSpeechRateChange,
                    valueRange = 0.6f..1.8f
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (voiceState.speaking) {
                        OutlinedButton(onClick = onStopSpeaking, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stop TTS")
                        }
                    } else {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Done")
                        }
                    }
                    Button(
                        onClick = {
                            if (voiceState.listening) onStopListening()
                            else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onStartListening() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (voiceState.listening) "Stop Mic" else "Speak Now")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Uses Android SpeechRecognizer & TextToSpeech (distinct from AI cloud generation).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CommandPaletteDialog(
    recentTools: List<String>,
    onSelectRoute: (WorkspaceRoute) -> Unit,
    onNewChat: () -> Unit,
    onOpenModelSelector: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val routes = remember(query) {
        WorkspaceRoute.entries.filter {
            query.isBlank() || it.title.contains(query, true) || it.subtitle.contains(query, true)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Quick Command Palette", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Jump to workspace or action...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (recentTools.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Recent: ${recentTools.joinToString(" • ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalOrbitxColors.current.accentGlow
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        modifier = Modifier.weight(1f).clickable { onNewChat(); onDismiss() }
                    ) {
                        Text("New Chat", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(10.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        modifier = Modifier.weight(1f).clickable { onOpenModelSelector(); onDismiss() }
                    ) {
                        Text("Switch Model", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(10.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(routes) { route ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSelectRoute(route)
                                onDismiss()
                            }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(route.title, style = MaterialTheme.typography.titleSmall)
                                Text(route.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsDialog(
    notifications: List<AppNotification>,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = LocalOrbitxColors.current.accentGlow)
                    Spacer(Modifier.width(8.dp))
                    Text("Activity & Alerts", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close notifications")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (notifications.isEmpty()) {
                    Text(
                        text = "All systems nominal. No alerts right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (item.isError) MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, LocalOrbitxColors.current.glassBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (item.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onClearAll, modifier = Modifier.fillMaxWidth()) {
                        Text("Clear Notifications")
                    }
                }
            }
        }
    }
}
