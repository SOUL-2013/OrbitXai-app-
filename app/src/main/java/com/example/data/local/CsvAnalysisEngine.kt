package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow
import kotlin.math.sqrt

data class ColumnStats(
    val name: String,
    val isNumeric: Boolean,
    val nonMissingCount: Int,
    val missingCount: Int,
    val uniqueCount: Int,
    val min: Double? = null,
    val max: Double? = null,
    val mean: Double? = null,
    val median: Double? = null,
    val stdDev: Double? = null,
    val trendDirection: String? = null,
    val topValues: List<Pair<String, Int>> = emptyList(),
    val numericSeries: List<Double> = emptyList()
)

data class CsvAnalysisResult(
    val fileName: String,
    val headers: List<String>,
    val previewRows: List<List<String>>,
    val totalRows: Int,
    val duplicateRowCount: Int,
    val columns: List<ColumnStats>,
    val cleaningSuggestions: List<String>
) {
    fun toSummaryMarkdown(): String = buildString {
        appendLine("# CSV Analysis Report: $fileName")
        appendLine("- **Rows:** $totalRows | **Columns:** ${headers.size} | **Duplicate Rows:** $duplicateRowCount")
        appendLine()
        appendLine("## Column Statistics")
        columns.forEach { col ->
            if (col.isNumeric) {
                appendLine(
                    "- **${col.name}** (Numeric): valid=${col.nonMissingCount}, missing=${col.missingCount}, " +
                        "min=${formatNum(col.min)}, max=${formatNum(col.max)}, mean=${formatNum(col.mean)}, " +
                        "median=${formatNum(col.median)}, std=${formatNum(col.stdDev)}, trend=${col.trendDirection ?: "stable"}"
                )
            } else {
                val top = col.topValues.take(3).joinToString { "${it.first} (${it.second})" }
                appendLine("- **${col.name}** (Categorical): valid=${col.nonMissingCount}, missing=${col.missingCount}, unique=${col.uniqueCount}, top=[$top]")
            }
        }
        if (cleaningSuggestions.isNotEmpty()) {
            appendLine()
            appendLine("## Data Cleaning Suggestions")
            cleaningSuggestions.forEach { appendLine("- $it") }
        }
    }

    private fun formatNum(value: Double?): String =
        if (value == null) "—" else String.format(java.util.Locale.US, "%.2f", value)
}

class CsvAnalysisEngine {

    suspend fun analyzeUri(context: Context, uri: Uri): Result<CsvAnalysisResult> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveFileName(context, uri)
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: throw IllegalStateException("Unable to read CSV file.")
            analyzeText(fileName, text)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun analyzeText(fileName: String, rawCsv: String): Result<CsvAnalysisResult> {
        return try {
            val rows = parseCsvRows(rawCsv)
            if (rows.isEmpty()) {
                return Result.failure(IllegalArgumentException("CSV file is empty."))
            }
            val headers = rows.first().mapIndexed { idx, h -> h.trim().ifBlank { "Column_${idx + 1}" } }
            val dataRows = rows.drop(1).filter { row -> row.any { it.isNotBlank() } }
            if (dataRows.isEmpty()) {
                return Result.failure(IllegalArgumentException("CSV has headers but no data rows."))
            }

            val normalizedRows = dataRows.map { row ->
                if (row.size >= headers.size) row.take(headers.size)
                else row + List(headers.size - row.size) { "" }
            }

            val duplicateCount = normalizedRows.size - normalizedRows.distinct().size
            val suggestions = mutableListOf<String>()
            if (duplicateCount > 0) {
                suggestions.add("Remove $duplicateCount duplicate row(s) to prevent skewed aggregates.")
            }

            val columnStats = headers.mapIndexed { colIdx, colName ->
                val rawVals = normalizedRows.map { it[colIdx].trim() }
                val nonMissing = rawVals.filter { it.isNotEmpty() && !it.equals("null", true) && !it.equals("na", true) }
                val missingCount = rawVals.size - nonMissing.size
                if (missingCount > 0) {
                    suggestions.add("Column '$colName' has $missingCount missing value(s); consider imputation or filtering.")
                }

                val parsedNums = nonMissing.mapNotNull { it.replace(",", "").toDoubleOrNull() }
                val isNumeric = nonMissing.isNotEmpty() && parsedNums.size >= (nonMissing.size * 0.8)

                if (isNumeric && parsedNums.isNotEmpty()) {
                    if (parsedNums.size < nonMissing.size) {
                        suggestions.add("Column '$colName' contains ${nonMissing.size - parsedNums.size} non-numeric entries mixed with numbers.")
                    }
                    val sorted = parsedNums.sorted()
                    val min = sorted.first()
                    val max = sorted.last()
                    val mean = parsedNums.average()
                    val median = if (sorted.size % 2 == 0) {
                        (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
                    } else {
                        sorted[sorted.size / 2]
                    }
                    val variance = parsedNums.map { (it - mean).pow(2) }.average()
                    val stdDev = sqrt(variance)
                    val trend = computeTrendDirection(parsedNums)

                    ColumnStats(
                        name = colName,
                        isNumeric = true,
                        nonMissingCount = nonMissing.size,
                        missingCount = missingCount,
                        uniqueCount = nonMissing.distinct().size,
                        min = min,
                        max = max,
                        mean = mean,
                        median = median,
                        stdDev = stdDev,
                        trendDirection = trend,
                        numericSeries = parsedNums.take(40)
                    )
                } else {
                    val freq = nonMissing.groupingBy { it }.eachCount()
                        .entries.sortedByDescending { it.value }
                        .map { it.key to it.value }
                    ColumnStats(
                        name = colName,
                        isNumeric = false,
                        nonMissingCount = nonMissing.size,
                        missingCount = missingCount,
                        uniqueCount = freq.size,
                        topValues = freq.take(8)
                    )
                }
            }

            if (suggestions.isEmpty()) {
                suggestions.add("Dataset looks clean: zero missing values or duplicate rows detected.")
            }

            Result.success(
                CsvAnalysisResult(
                    fileName = fileName,
                    headers = headers,
                    previewRows = normalizedRows.take(25),
                    totalRows = normalizedRows.size,
                    duplicateRowCount = duplicateCount,
                    columns = columnStats,
                    cleaningSuggestions = suggestions
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun computeTrendDirection(values: List<Double>): String {
        if (values.size < 3) return "stable"
        val n = values.size.toDouble()
        val xMean = (n - 1.0) / 2.0
        val yMean = values.average()
        var num = 0.0
        var den = 0.0
        values.forEachIndexed { idx, y ->
            val dx = idx - xMean
            num += dx * (y - yMean)
            den += dx * dx
        }
        val slope = if (den > 0.0) num / den else 0.0
        val threshold = (values.max() - values.min()) * 0.015 / values.size.coerceAtLeast(1)
        return when {
            slope > threshold -> "upward (+)"
            slope < -threshold -> "downward (-)"
            else -> "flat / stable"
        }
    }

    private fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < input.length && input[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < input.length && input[i + 1] == '\n') i++
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> currentField.append(ch)
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx != -1 && cursor.moveToFirst()) {
                return cursor.getString(idx) ?: "dataset.csv"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "dataset.csv"
    }
}
