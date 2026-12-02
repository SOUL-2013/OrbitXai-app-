package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlin.math.sqrt

data class DocumentChunk(
    val docId: String,
    val docName: String,
    val chunkIndex: Int,
    val text: String,
    val vector: Map<String, Double>
)

data class IndexedDocument(
    val id: String,
    val name: String,
    val extension: String,
    val rawText: String,
    val chunks: List<DocumentChunk>,
    val wordCount: Int
)

data class RetrievedChunk(
    val chunk: DocumentChunk,
    val score: Double
)

class DocumentRagEngine {

    private val documents = mutableListOf<IndexedDocument>()

    fun getDocuments(): List<IndexedDocument> = documents.toList()

    fun removeDocument(docId: String) {
        documents.removeAll { it.id == docId }
    }

    fun clearAll() {
        documents.clear()
    }

    suspend fun ingestUri(context: Context, uri: Uri): Result<IndexedDocument> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveFileName(context, uri)
            val ext = fileName.substringAfterLast('.', "").lowercase()
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(chunk)
                    if (read == -1) break
                    total += read
                    if (total > 8 * 1024 * 1024) {
                        throw IllegalArgumentException("File exceeds 8 MB on-device processing limit.")
                    }
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            } ?: throw IllegalStateException("Unable to open selected file.")

            val extractedText = when (ext) {
                "txt", "md", "csv", "json", "log", "xml", "html", "py", "kt", "js", "sql" -> {
                    bytes.toString(Charsets.UTF_8)
                }
                "docx" -> extractDocxText(bytes)
                "pdf" -> extractPdfText(bytes)
                else -> {
                    val textAttempt = bytes.toString(Charsets.UTF_8)
                    if (textAttempt.count { it.isLetterOrDigit() || it.isWhitespace() } > textAttempt.length * 0.6) {
                        textAttempt
                    } else {
                        throw IllegalArgumentException("Unsupported binary format '.$ext'. Supported: PDF, DOCX, TXT, CSV, Markdown, JSON.")
                    }
                }
            }.trim()

            if (extractedText.isBlank()) {
                throw IllegalStateException(
                    if (ext == "pdf") {
                        "No selectable text found in '$fileName'. Scanned/image-only PDFs can be captured as a screenshot and analyzed in Vision Q&A."
                    } else {
                        "The file '$fileName' contains no readable text."
                    }
                )
            }

            val docId = "doc_${System.currentTimeMillis()}"
            val rawChunks = chunkText(extractedText, chunkSize = 650, overlap = 110)
            val indexedChunks = rawChunks.mapIndexed { idx, chunkStr ->
                DocumentChunk(
                    docId = docId,
                    docName = fileName,
                    chunkIndex = idx + 1,
                    text = chunkStr,
                    vector = termVector(chunkStr)
                )
            }

            val wordCount = extractedText.split(Regex("\\s+")).count { it.isNotBlank() }
            val doc = IndexedDocument(
                id = docId,
                name = fileName,
                extension = ext,
                rawText = extractedText,
                chunks = indexedChunks,
                wordCount = wordCount
            )
            documents.removeAll { it.name == fileName }
            documents.add(doc)
            Result.success(doc)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun retrieveTopChunks(query: String, topK: Int = 5): List<RetrievedChunk> {
        val allChunks = documents.flatMap { it.chunks }
        if (allChunks.isEmpty()) return emptyList()
        if (query.isBlank()) return allChunks.take(topK).map { RetrievedChunk(it, 1.0) }

        val qVec = termVector(query)
        if (qVec.isEmpty()) return allChunks.take(topK).map { RetrievedChunk(it, 0.5) }

        val docFreq = mutableMapOf<String, Int>()
        allChunks.forEach { chunk ->
            chunk.vector.keys.forEach { term ->
                docFreq[term] = (docFreq[term] ?: 0) + 1
            }
        }
        val n = allChunks.size.toDouble()

        val scored = allChunks.map { chunk ->
            var dot = 0.0
            var normA = 0.0
            var normB = 0.0
            qVec.forEach { (term, qTf) ->
                val idf = kotlin.math.ln((n + 1.0) / ((docFreq[term] ?: 0) + 1.0)) + 1.0
                val qw = qTf * idf
                normA += qw * qw
                val cTf = chunk.vector[term] ?: 0.0
                if (cTf > 0.0) {
                    dot += qw * (cTf * idf)
                }
            }
            chunk.vector.forEach { (term, cTf) ->
                val idf = kotlin.math.ln((n + 1.0) / ((docFreq[term] ?: 0) + 1.0)) + 1.0
                val cw = cTf * idf
                normB += cw * cw
            }
            val sim = if (normA > 0.0 && normB > 0.0) dot / (sqrt(normA) * sqrt(normB)) else 0.0
            RetrievedChunk(chunk, sim)
        }

        val ranked = scored.sortedByDescending { it.score }
        return if (ranked.firstOrNull()?.score == 0.0) {
            allChunks.take(topK).map { RetrievedChunk(it, 0.0) }
        } else {
            ranked.take(topK)
        }
    }

    private fun extractDocxText(bytes: ByteArray): String {
        val sb = StringBuilder()
        ZipInputStream(bytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xml = zis.readBytes().toString(Charsets.UTF_8)
                    val withBreaks = xml
                        .replace(Regex("</w:p>"), "\n")
                        .replace(Regex("<w:tab/>"), "\t")
                        .replace(Regex("<[^>]+>"), "")
                        .replace("&amp;", "&")
                        .replace("&lt;", "<")
                        .replace("&gt;", ">")
                        .replace("&quot;", "\"")
                        .replace("&apos;", "'")
                    sb.append(withBreaks)
                    break
                }
                entry = zis.nextEntry
            }
        }
        return sb.toString().replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private fun extractPdfText(bytes: ByteArray): String {
        // Extracts readable text literals from uncompressed PDF streams & TJ/Tj operators
        val raw = String(bytes, Charsets.ISO_8859_1)
        val extracted = StringBuilder()

        // 1. Decompress FlateDecode streams if present
        val streamRegex = Regex("stream\\r?\\n([\\s\\S]*?)\\r?\\nendstream")
        streamRegex.findAll(raw).forEach { match ->
            val streamBytes = match.groupValues[1].toByteArray(Charsets.ISO_8859_1)
            val content = tryInflate(streamBytes) ?: match.groupValues[1]
            extractPdfOperators(content, extracted)
        }

        if (extracted.isBlank()) {
            extractPdfOperators(raw, extracted)
        }
        return extracted.toString().replace(Regex("\\s{3,}"), " ").trim()
    }

    private fun tryInflate(data: ByteArray): String? {
        return try {
            val inflater = java.util.zip.Inflater()
            inflater.setInput(data)
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            while (!inflater.finished()) {
                val count = inflater.inflate(buf)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    out.write(buf, 0, count)
                }
            }
            inflater.end()
            out.toString(Charsets.UTF_8.name())
        } catch (_: Exception) {
            null
        }
    }

    private fun extractPdfOperators(textSource: String, out: StringBuilder) {
        val literalRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)\\s*(?:Tj|')")
        literalRegex.findAll(textSource).forEach { m ->
            val clean = m.groupValues[1]
                .replace("\\n", "\n")
                .replace("\\r", "")
                .replace("\\t", " ")
                .replace("\\(", "(")
                .replace("\\)", ")")
                .replace("\\\\", "\\")
            if (clean.any { it.isLetterOrDigit() }) {
                out.append(clean).append(' ')
            }
        }
        val tjArrayRegex = Regex("\\[(.*?)\\]\\s*TJ", setOf(RegexOption.DOT_MATCHES_ALL))
        tjArrayRegex.findAll(textSource).forEach { arrMatch ->
            val inner = arrMatch.groupValues[1]
            val itemRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)")
            itemRegex.findAll(inner).forEach { item ->
                val clean = item.groupValues[1]
                    .replace("\\(", "(")
                    .replace("\\)", ")")
                    .replace("\\\\", "\\")
                out.append(clean)
            }
            out.append('\n')
        }
    }

    private fun chunkText(text: String, chunkSize: Int, overlap: Int): List<String> {
        if (text.length <= chunkSize) return listOf(text)
        val chunks = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            val end = (start + chunkSize).coerceAtMost(text.length)
            chunks.add(text.substring(start, end).trim())
            if (end >= text.length) break
            start = (end - overlap).coerceAtLeast(start + 1)
        }
        return chunks
    }

    private fun termVector(text: String): Map<String, Double> {
        val tokens = text.lowercase()
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 2 }
        if (tokens.isEmpty()) return emptyMap()
        val counts = mutableMapOf<String, Int>()
        tokens.forEach { counts[it] = (counts[it] ?: 0) + 1 }
        val total = tokens.size.toDouble()
        return counts.mapValues { it.value / total }
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx != -1 && cursor.moveToFirst()) {
                return cursor.getString(idx) ?: "document.txt"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "document.txt"
    }
}
