package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ColumnStats
import com.example.data.local.CsvAnalysisResult
import com.example.data.local.ExportShareHelper
import com.example.data.local.IndexedDocument
import com.example.data.local.RetrievedChunk
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalOrbitxColors
import com.example.ui.theme.OrbitxBadge
import com.example.ui.viewmodel.StudioTextState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentDataScreen(
    indexedDocs: List<IndexedDocument>,
    retrievedChunks: List<RetrievedChunk>,
    docAnswerState: StudioTextState,
    csvResult: CsvAnalysisResult?,
    csvAiSummary: StudioTextState,
    onIngestDocUri: (android.net.Uri) -> Unit,
    onRemoveDoc: (String) -> Unit,
    onQueryDocs: (String, String) -> Unit,
    onAnalyzeCsvUri: (android.net.Uri) -> Unit,
    onInterpretCsv: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalOrbitxColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onIngestDocUri(uri)
    }
    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onAnalyzeCsvUri(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 880.dp)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Document RAG") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("CSV Data Analyzer") })
            }
            Spacer(Modifier.height(14.dp))

            if (selectedTab == 0) {
                var query by remember { mutableStateOf("") }

                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Document Intelligence & Vector RAG", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Upload PDF, DOCX, TXT, or CSV files. Documents are chunked and indexed locally on-device with cosine similarity retrieval.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { docPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Upload Document (PDF, DOCX, TXT, CSV)")
                        }

                        if (indexedDocs.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            indexedDocs.forEach { doc ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = ext.accentGlow, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${doc.wordCount} words • ${doc.chunks.size} chunks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onRemoveDoc(doc.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove document")
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Summarize" to "Provide a concise, comprehensive summary of the uploaded document(s).",
                                "Extract Key Points" to "Extract the top key facts, decisions, and action items.",
                                "Explain Passages" to "Explain the most complex or technical passages simply.",
                                "Study Notes" to "Generate structured study notes with headings and bullet points.",
                                "Compare Docs" to "Compare key themes and differences across the uploaded documents."
                            ).forEach { (label, prompt) ->
                                FilterChip(
                                    selected = false,
                                    enabled = indexedDocs.isNotEmpty(),
                                    onClick = { onQueryDocs(label, prompt) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Ask a question grounded in your documents") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onQueryDocs("Document Q&A", query) },
                            enabled = indexedDocs.isNotEmpty() && query.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Retrieve & Answer")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                StudioOutputPanel(docAnswerState)

                if (retrievedChunks.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("Top Retrieved Chunks", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    retrievedChunks.forEach { rc ->
                        GlassCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${rc.chunk.docName} • Chunk #${rc.chunk.chunkIndex}", style = MaterialTheme.typography.labelMedium, color = ext.accentGlow)
                                    Text("Score: ${String.format(Locale.US, "%.2f", rc.score)}", style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(rc.chunk.text.take(260), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            } else {
                // CSV Data Analyzer
                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("CSV Data Analysis Engine", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Parses real CSV datasets on-device for column profiling, summary statistics, trend slopes, charts, and cleaning recommendations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { csvPicker.launch(arrayOf("text/*", "text/csv", "application/vnd.ms-excel", "*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Analytics, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Upload CSV Dataset")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                csvResult?.let { csv ->
                    GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(csv.fileName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OrbitxBadge(text = "${csv.totalRows} rows × ${csv.headers.size} cols")
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("Duplicate rows: ${csv.duplicateRowCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onInterpretCsv, modifier = Modifier.weight(1f)) {
                                    Text("Generate AI Insights")
                                }
                                OutlinedButton(
                                    onClick = { ExportShareHelper.shareText(context, csv.fileName, csv.toSummaryMarkdown()) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Export Stats")
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    StudioOutputPanel(csvAiSummary)

                    // Charts for numeric columns
                    val numericCols = csv.columns.filter { it.isNumeric && it.numericSeries.isNotEmpty() }
                    if (numericCols.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Numeric Trend Charts", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        numericCols.take(3).forEach { col ->
                            NumericSeriesChartCard(col)
                            Spacer(Modifier.height(10.dp))
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Column Statistics", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    csv.columns.forEach { col ->
                        GlassCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(col.name, style = MaterialTheme.typography.titleSmall)
                                    OrbitxBadge(text = if (col.isNumeric) "Numeric" else "Categorical")
                                }
                                Spacer(Modifier.height(4.dp))
                                if (col.isNumeric) {
                                    Text(
                                        "Min: ${fmt(col.min)} | Max: ${fmt(col.max)} | Mean: ${fmt(col.mean)} | Median: ${fmt(col.median)} | StdDev: ${fmt(col.stdDev)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "Missing: ${col.missingCount} • Trend: ${col.trendDirection ?: "stable"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.accentGlow
                                    )
                                } else {
                                    val topStr = col.topValues.take(4).joinToString { "${it.first} (${it.second})" }
                                    Text("Unique: ${col.uniqueCount} | Missing: ${col.missingCount}", style = MaterialTheme.typography.bodySmall)
                                    Text("Top values: $topStr", style = MaterialTheme.typography.labelSmall, color = ext.accentGlow)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Data Cleaning Suggestions", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    GlassCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            csv.cleaningSuggestions.forEach { sug ->
                                Text("• $sug", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Data Preview (First ${csv.previewRows.size} Rows)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    GlassCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp)) {
                            Row {
                                csv.headers.forEach { h ->
                                    Text(h, style = MaterialTheme.typography.labelLarge, color = ext.accentGlow, modifier = Modifier.width(110.dp))
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = ext.glassBorder)
                            csv.previewRows.take(10).forEach { row ->
                                Row(modifier = Modifier.padding(vertical = 3.dp)) {
                                    row.forEach { cell ->
                                        Text(cell, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(110.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumericSeriesChartCard(col: ColumnStats) {
    val ext = LocalOrbitxColors.current
    val primary = MaterialTheme.colorScheme.primary
    val series = col.numericSeries
    GlassCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${col.name} (${series.size} pts)", style = MaterialTheme.typography.titleSmall)
                Text("Trend: ${col.trendDirection ?: "stable"}", style = MaterialTheme.typography.labelSmall, color = ext.accentGlow)
            }
            Spacer(Modifier.height(10.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                val minVal = series.minOrNull() ?: 0.0
                val maxVal = series.maxOrNull() ?: 1.0
                val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0

                val barWidth = (size.width / series.size.coerceAtLeast(1)) * 0.65f
                val stepX = size.width / series.size.coerceAtLeast(1)
                val path = Path()

                series.forEachIndexed { idx, value ->
                    val norm = ((value - minVal) / range).toFloat()
                    val x = idx * stepX + stepX / 2f
                    val y = size.height - (norm * (size.height * 0.85f)) - size.height * 0.08f
                    drawRect(
                        color = primary.copy(alpha = 0.28f),
                        topLeft = Offset(x - barWidth / 2f, y),
                        size = Size(barWidth, size.height - y)
                    )
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = ext.accentGlow,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun fmt(v: Double?): String =
    if (v == null) "—" else String.format(Locale.US, "%.2f", v)
