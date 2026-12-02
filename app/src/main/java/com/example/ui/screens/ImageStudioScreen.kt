package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ExportShareHelper
import com.example.data.model.AiModelInfo
import com.example.data.model.GeneratedImageRecord
import com.example.ui.components.MarkdownRenderer
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalOrbitxColors
import com.example.ui.theme.OrbitxBadge
import com.example.ui.viewmodel.ImageStudioState
import com.example.ui.viewmodel.StudioTextState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageStudioScreen(
    imageState: ImageStudioState,
    visionState: StudioTextState,
    imageHistory: List<GeneratedImageRecord>,
    availableModels: List<AiModelInfo>,
    onEnhancePrompt: (String, String, (String) -> Unit) -> Unit,
    onGenerateImage: (String, String, String, String, AiModelInfo?) -> Unit,
    onSaveBitmap: (Bitmap, (String) -> Unit) -> Unit,
    onAnalyzeVision: (Bitmap, String) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalOrbitxColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Image Generator") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Vision Q&A") })
            }
            Spacer(Modifier.height(14.dp))

            if (selectedTab == 0) {
                var prompt by remember { mutableStateOf("") }
                var style by remember { mutableStateOf("Glassmorphism") }
                var aspect by remember { mutableStateOf("1:1") }
                var quality by remember { mutableStateOf("High") }
                var saveMessage by remember { mutableStateOf<String?>(null) }

                val imageModels = remember(availableModels) {
                    availableModels.filter { it.supportsImageGen }
                }
                var selectedModel by remember(imageModels) {
                    mutableStateOf(imageModels.firstOrNull())
                }

                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Text-to-Image Studio", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            label = { Text("Describe the image you want to create") },
                            minLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("image_prompt_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Style", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Glassmorphism", "Photorealistic", "Cinematic", "Vector Art", "Cyber Noir", "Watercolor").forEach { s ->
                                FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Dimensions & Quality", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("1:1", "16:9", "9:16", "4:3", "3:4").forEach { ar ->
                                FilterChip(selected = aspect == ar, onClick = { aspect = ar }, label = { Text(ar) })
                            }
                            listOf("Standard", "High").forEach { q ->
                                FilterChip(selected = quality == q, onClick = { quality = q }, label = { Text(q) })
                            }
                        }
                        if (imageModels.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("Model", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                imageModels.take(6).forEach { m ->
                                    FilterChip(
                                        selected = selectedModel?.id == m.id,
                                        onClick = { selectedModel = m },
                                        label = { Text(m.name.substringBefore(" (")) }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onEnhancePrompt(prompt, style) { prompt = it } },
                                enabled = prompt.isNotBlank()
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Enhance")
                            }
                            Button(
                                onClick = {
                                    saveMessage = null
                                    onGenerateImage(prompt, style, aspect, quality, selectedModel)
                                },
                                enabled = prompt.isNotBlank() && imageState !is ImageStudioState.Loading,
                                modifier = Modifier.weight(1f).testTag("generate_image_button")
                            ) {
                                Text("Generate Image")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                when (imageState) {
                    is ImageStudioState.Idle -> {
                        GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Enter a prompt above to generate artwork using Nano Banana 2.1 or a connected Pollinations image model.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                    is ImageStudioState.Loading -> {
                        GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = ext.accentGlow)
                                Spacer(Modifier.height(12.dp))
                                Text("Synthesizing artwork (may take 30-60s)...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    is ImageStudioState.Error -> {
                        GlassCard(
                            cornerRadius = 18.dp,
                            borderColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = imageState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    is ImageStudioState.Success -> {
                        GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                OrbitxBadge(text = imageState.providerLabel)
                                Spacer(Modifier.height(10.dp))
                                Image(
                                    bitmap = imageState.bitmap.asImageBitmap(),
                                    contentDescription = imageState.prompt,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp)),
                                    contentScale = ContentScale.Fit
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onSaveBitmap(imageState.bitmap) { saveMessage = it } },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            ExportShareHelper.shareText(
                                                context,
                                                "ORBITX Image Prompt",
                                                "Generated with ${imageState.providerLabel}:\n${imageState.prompt}"
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share Prompt")
                                    }
                                }
                                saveMessage?.let {
                                    Spacer(Modifier.height(6.dp))
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = ext.success)
                                }
                            }
                        }
                    }
                }

                if (imageHistory.isNotEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    Text("Recent Image History", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    imageHistory.take(10).forEach { rec ->
                        GlassCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(rec.prompt, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${rec.style} • ${rec.aspectRatio} • ${rec.source}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.accentGlow
                                )
                            }
                        }
                    }
                }
            } else {
                // Vision Understanding Tab
                var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
                var question by remember { mutableStateOf("Explain this image in detail and highlight key insights.") }

                val picker = rememberLauncherForActivityResult(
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
                            pickedBitmap = bmp
                        } catch (_: Exception) {
                        }
                    }
                }

                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Multimodal Image Understanding", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (pickedBitmap == null) "Choose Image via Android Photo Picker" else "Change Image")
                        }
                        pickedBitmap?.let { bmp ->
                            Spacer(Modifier.height(10.dp))
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Selected image for analysis",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Describe image" to "Describe everything visible in this image clearly.",
                                "Explain screenshot" to "Explain this screenshot, UI layout, or error message.",
                                "Learn from diagram" to "Teach me the concepts shown in this diagram step by step.",
                                "Extract text" to "Transcribe all visible text and code accurately."
                            ).forEach { (chip, qText) ->
                                FilterChip(selected = false, onClick = { question = qText }, label = { Text(chip) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = question,
                            onValueChange = { question = it },
                            label = { Text("Ask a question about the image") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { pickedBitmap?.let { onAnalyzeVision(it, question) } },
                            enabled = pickedBitmap != null && visionState !is StudioTextState.Loading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Analyze Image")
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                StudioOutputPanel(visionState)
            }
        }
    }
}

@Composable
fun StudioOutputPanel(state: StudioTextState) {
    val context = LocalContext.current
    val ext = LocalOrbitxColors.current
    when (state) {
        is StudioTextState.Idle -> Unit
        is StudioTextState.Loading -> {
            GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ext.accentGlow)
                    Spacer(Modifier.width(12.dp))
                    Text("Generating response...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is StudioTextState.Error -> {
            GlassCard(cornerRadius = 18.dp, borderColor = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth()) {
                Text(state.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            }
        }
        is StudioTextState.Success -> {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.title.isNotBlank()) {
                            OrbitxBadge(text = state.title)
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        Row {
                            OutlinedButton(
                                onClick = { ExportShareHelper.copyToClipboard(context, state.title, state.output) },
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Text("Copy")
                            }
                            OutlinedButton(
                                onClick = { ExportShareHelper.shareText(context, state.title.ifBlank { "ORBITX Output" }, state.output) }
                            ) {
                                Text("Export")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    MarkdownRenderer(markdown = state.output)
                }
            }
        }
    }
}
