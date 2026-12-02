package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ExportShareHelper
import com.example.ui.components.MarkdownRenderer
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOrbitxColors
import com.example.ui.theme.OrbitxBadge
import com.example.ui.viewmodel.LearningModuleState
import com.example.ui.viewmodel.StudioTextState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResearchStudioScreen(
    state: StudioTextState,
    onRunResearch: (String, String) -> Unit
) {
    var topic by remember { mutableStateOf("") }
    var depth by remember { mutableStateOf("Deep Report") }
    val ext = LocalOrbitxColors.current

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OrbitxBadge(text = "AI SYNTHESIS • DISTINGUISHED FROM LIVE SEARCH", color = ext.warning)
                    Spacer(Modifier.height(8.dp))
                    Text("ORBITX Research Workspace", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Research topic or thesis question") },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Concise Briefing", "Deep Report", "Comparative").forEach { d ->
                            FilterChip(selected = depth == d, onClick = { depth = d }, label = { Text(d) })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onRunResearch(topic, depth) },
                        enabled = topic.isNotBlank() && state !is StudioTextState.Loading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Generate Structured Research Report")
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            StudioOutputPanel(state)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodingStudioScreen(
    state: StudioTextState,
    onRunCoding: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var language by remember { mutableStateOf("Kotlin") }
    var targetLanguage by remember { mutableStateOf("Python") }
    var action by remember { mutableStateOf("Generate") }
    var codeInput by remember { mutableStateOf("") }

    val languages = listOf("Kotlin", "Python", "JavaScript", "HTML", "CSS", "C", "C++", "Java", "Rust", "SQL")
    val actions = listOf("Generate", "Explain", "Explain Line-by-Line", "Debug", "Optimize", "Convert", "Format")

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 880.dp)) {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ORBITX Coding Assistant", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Multi-language code generation, debugging, optimization, formatting, and conversion. Arbitrary server-side execution is disabled for security.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Source Language", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        languages.forEach { lang ->
                            FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(lang) })
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Action", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        actions.forEach { act ->
                            FilterChip(selected = action == act, onClick = { action = act }, label = { Text(act) })
                        }
                    }
                    if (action == "Convert") {
                        Spacer(Modifier.height(6.dp))
                        Text("Convert To", style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            languages.forEach { lang ->
                                FilterChip(selected = targetLanguage == lang, onClick = { targetLanguage = lang }, label = { Text(lang) })
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        label = { Text("Paste code or describe what to build") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        minLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRunCoding(action, language, targetLanguage, codeInput) },
                            enabled = codeInput.isNotBlank() && state !is StudioTextState.Loading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Run $action")
                        }
                        if (codeInput.isNotBlank()) {
                            OutlinedButton(onClick = { ExportShareHelper.copyToClipboard(context, "Code", codeInput) }) {
                                Text("Copy Input")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            StudioOutputPanel(state)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WritingStudioScreen(
    state: StudioTextState,
    onRunWriting: (String, String, String, String) -> Unit
) {
    val tools = listOf(
        "Article Writer", "Blog Writer", "Email Writer", "Professional Letter",
        "Essay Writer", "Story Writer", "Social Media Caption", "YouTube Title Generator",
        "YouTube Description", "Video Script Writer", "Grammar Correction", "Rewrite Text",
        "Summarize Text", "Translate Text", "Improve Writing", "Expand Content", "Shorten Content"
    )
    val tones = listOf("Professional", "Friendly", "Formal", "Simple", "Creative", "Academic")
    val languages = listOf("English", "Bengali", "Hindi", "Spanish", "French")

    var selectedTool by remember { mutableStateOf(tools.first()) }
    var selectedTone by remember { mutableStateOf(tones.first()) }
    var selectedLang by remember { mutableStateOf(languages.first()) }
    var inputText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 880.dp)) {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ORBITX Writing Studio", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("Tool", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tools.forEach { t ->
                            FilterChip(selected = selectedTool == t, onClick = { selectedTool = t }, label = { Text(t) })
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Tone", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tones.forEach { t ->
                            FilterChip(selected = selectedTone == t, onClick = { selectedTone = t }, label = { Text(t) })
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Output Language", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        languages.forEach { l ->
                            FilterChip(selected = selectedLang == l, onClick = { selectedLang = l }, label = { Text(l) })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text("Enter topic, draft, or text to transform") },
                        minLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onRunWriting(selectedTool, selectedTone, selectedLang, inputText) },
                        enabled = inputText.isNotBlank() && state !is StudioTextState.Loading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Generate with $selectedTool")
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            StudioOutputPanel(state)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearningLabScreen(
    state: LearningModuleState,
    onGenerateModule: (String, String, String) -> Unit
) {
    val ext = LocalOrbitxColors.current
    val subjects = listOf("Mathematics", "Science", "Programming", "History", "Geography", "Languages")
    val levels = listOf("Beginner", "Intermediate", "Advanced")
    var subject by remember { mutableStateOf(subjects.first()) }
    var level by remember { mutableStateOf(levels.first()) }
    var topic by remember { mutableStateOf("") }

    val flippedCards = remember { mutableStateMapOf<Int, Boolean>() }
    val selectedQuizAnswers = remember { mutableStateMapOf<Int, Int>() }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 880.dp)) {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ORBITX Learning Lab", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        subjects.forEach { s -> FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) }) }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        levels.forEach { l -> FilterChip(selected = level == l, onClick = { level = l }, label = { Text(l) }) }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("What do you want to master today?") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            flippedCards.clear()
                            selectedQuizAnswers.clear()
                            onGenerateModule(subject, topic, level)
                        },
                        enabled = topic.isNotBlank() && !state.loading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Build Lesson, Flashcards & Practice Quiz")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            if (state.loading) {
                GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ext.accentGlow)
                        Spacer(Modifier.width(12.dp))
                        Text("Building interactive study module...")
                    }
                }
            }
            state.error?.let { err ->
                GlassCard(cornerRadius = 18.dp, borderColor = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth()) {
                    Text(err, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                }
            }

            if (state.flashcards.isNotEmpty()) {
                Text("Interactive Flashcards (Tap to Flip)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                state.flashcards.forEachIndexed { idx, card ->
                    val isBack = flippedCards[idx] == true
                    GlassCard(
                        cornerRadius = 16.dp,
                        borderColor = if (isBack) ext.accentGlow else ext.glassBorder,
                        onClick = { flippedCards[idx] = !isBack },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            OrbitxBadge(text = if (isBack) "ANSWER" else "QUESTION #${idx + 1}")
                            Spacer(Modifier.height(6.dp))
                            Text(if (isBack) card.back else card.front, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            if (state.quiz.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Practice Quiz", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                state.quiz.forEachIndexed { qIdx, q ->
                    val picked = selectedQuizAnswers[qIdx]
                    GlassCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("${qIdx + 1}. ${q.question}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            q.options.forEachIndexed { optIdx, optText ->
                                val isPicked = picked == optIdx
                                val isCorrect = optIdx == q.correctIndex
                                val borderCol = when {
                                    picked == null -> ext.glassBorder
                                    isCorrect -> ext.success
                                    isPicked -> MaterialTheme.colorScheme.error
                                    else -> ext.glassBorder
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isPicked) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, borderCol),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable {
                                        selectedQuizAnswers[qIdx] = optIdx
                                    }
                                ) {
                                    Text(optText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (state.lessonMarkdown.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        MarkdownRenderer(markdown = state.lessonMarkdown)
                    }
                }
            }
        }
    }
}
