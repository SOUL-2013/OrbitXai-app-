package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.local.ExportShareHelper
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOrbitxColors

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class BulletItem(val bullet: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data class MathBlock(val formula: String) : MdBlock
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : MdBlock
}

@Composable
fun MarkdownRenderer(
    markdown: String,
    modifier: Modifier = Modifier,
    collapsibleLongText: Boolean = true
) {
    val isLong = collapsibleLongText && markdown.length > 1600
    var expanded by remember(markdown.length > 1600) { mutableStateOf(!isLong) }
    val displaySource = if (expanded || !isLong) markdown else markdown.take(1250) + "\n\n..."
    val blocks = remember(displaySource) { parseMarkdownBlocks(displaySource) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    Text(
                        text = formatInlineMarkdown(block.text, LocalOrbitxColors.current.accentGlow),
                        style = style.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is MdBlock.Paragraph -> {
                    InlineRichText(text = block.text)
                }
                is MdBlock.BulletItem -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = block.bullet,
                            style = MaterialTheme.typography.bodyLarge,
                            color = LocalOrbitxColors.current.accentGlow,
                            modifier = Modifier.width(22.dp)
                        )
                        InlineRichText(text = block.text, modifier = Modifier.weight(1f))
                    }
                }
                is MdBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                            .padding(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(22.dp)
                                .background(LocalOrbitxColors.current.accentGlow)
                        )
                        Spacer(Modifier.width(10.dp))
                        InlineRichText(text = block.text, modifier = Modifier.weight(1f))
                    }
                }
                is MdBlock.CodeBlock -> {
                    CodeBlockCard(language = block.language, code = block.code)
                }
                is MdBlock.MathBlock -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LocalOrbitxColors.current.codeBackground,
                        border = BorderStroke(1.dp, LocalOrbitxColors.current.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = block.formula,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = LocalOrbitxColors.current.accentGlow,
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }
                is MdBlock.TableBlock -> {
                    MarkdownTable(headers = block.headers, rows = block.rows)
                }
            }
        }

        if (isLong) {
            TextButton(onClick = { expanded = !expanded }) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (expanded) "Collapse long response" else "Expand full response (${markdown.length} chars)")
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun InlineRichText(text: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val accent = LocalOrbitxColors.current.accentGlow
    val textColor = MaterialTheme.colorScheme.onSurface
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor)
    val annotated = remember(text, accent, textColor) { formatInlineMarkdown(text, accent) }

    ClickableText(
        text = annotated,
        style = bodyStyle,
        modifier = modifier,
        onClick = { offset ->
            annotated.getStringAnnotations("URL", offset, offset).firstOrNull()?.let { ann ->
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ann.item))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                } catch (_: Exception) {
                }
            }
        }
    )
}

@Composable
private fun CodeBlockCard(language: String, code: String) {
    val context = LocalContext.current
    val ext = LocalOrbitxColors.current
    var copied by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ext.codeBackground)
            .border(1.dp, ext.glassBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Code, contentDescription = null, tint = ext.accentGlow, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = language.ifBlank { "code" }.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = ext.accentGlow,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    ExportShareHelper.copyToClipboard(context, "ORBITX Code", code)
                    copied = true
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = "Copy code",
                    tint = if (copied) ext.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = { ExportShareHelper.shareText(context, "ORBITX Code ($language)", code) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "Share or export code",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = highlightSyntax(code),
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        )
    }
}

@Composable
private fun MarkdownTable(headers: List<String>, rows: List<List<String>>) {
    val ext = LocalOrbitxColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, ext.glassBorder, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                .padding(vertical = 8.dp, horizontal = 10.dp)
        ) {
            headers.forEach { h ->
                Text(
                    text = h,
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.accentGlow,
                    modifier = Modifier.width(128.dp).padding(end = 8.dp)
                )
            }
        }
        HorizontalDivider(color = ext.glassBorder)
        rows.forEachIndexed { idx, row ->
            Row(
                modifier = Modifier
                    .background(if (idx % 2 == 0) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                    .padding(vertical = 7.dp, horizontal = 10.dp)
            ) {
                headers.indices.forEach { col ->
                    Text(
                        text = row.getOrElse(col) { "" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(128.dp).padding(end = 8.dp)
                    )
                }
            }
        }
    }
}

private fun highlightSyntax(code: String): AnnotatedString {
    val keywords = setOf(
        "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when", "for", "while",
        "import", "package", "suspend", "private", "public", "def", "async", "await", "const", "let", "function",
        "SELECT", "FROM", "WHERE", "JOIN", "GROUP", "ORDER", "BY", "fn", "pub", "struct", "impl", "int", "void"
    )
    return buildAnnotatedString {
        code.lines().forEachIndexed { idx, line ->
            val trimmed = line.trimStart()
            if (trimmed.startsWith("//") || trimmed.startsWith("#") || trimmed.startsWith("--")) {
                withStyle(SpanStyle(color = Color(0xFF64748B), fontStyle = FontStyle.Italic)) { append(line) }
            } else {
                val tokens = Regex("(\"[^\"]*\"|'[^']*'|\\b[A-Za-z_][A-Za-z0-9_]*\\b|\\d+(?:\\.\\d+)?|\\s+|.)")
                    .findAll(line)
                tokens.forEach { m ->
                    val tok = m.value
                    when {
                        tok.startsWith("\"") || tok.startsWith("'") ->
                            withStyle(SpanStyle(color = Color(0xFF34D399))) { append(tok) }
                        tok in keywords ->
                            withStyle(SpanStyle(color = Color(0xFF38BDF8), fontWeight = FontWeight.SemiBold)) { append(tok) }
                        tok.firstOrNull()?.isDigit() == true ->
                            withStyle(SpanStyle(color = Color(0xFFFBBF24))) { append(tok) }
                        else ->
                            withStyle(SpanStyle(color = Color(0xFFE2E8F0))) { append(tok) }
                    }
                }
            }
            if (idx < code.lines().lastIndex) append("\n")
        }
    }
}

private fun formatInlineMarkdown(text: String, accent: Color): AnnotatedString {
    return buildAnnotatedString {
        val pattern = Regex("(\\*\\*[^*]+\\*\\*|`[^`]+`|\\[[^\\]]+]\\([^)]+\\)|https?://\\S+)")
        var cursor = 0
        pattern.findAll(text).forEach { match ->
            if (match.range.first > cursor) {
                append(text.substring(cursor, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("**") && token.endsWith("**") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(token.removeSurrounding("**"))
                    }
                }
                token.startsWith("`") && token.endsWith("`") -> {
                    withStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = accent,
                            background = accent.copy(alpha = 0.14f)
                        )
                    ) {
                        append(" ${token.removeSurrounding("`")} ")
                    }
                }
                token.startsWith("[") && token.contains("](") -> {
                    val label = token.substringAfter("[").substringBefore("]")
                    val url = token.substringAfter("](").substringBeforeLast(")")
                    pushStringAnnotation("URL", url)
                    withStyle(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)) {
                        append(label)
                    }
                    pop()
                }
                token.startsWith("http") -> {
                    pushStringAnnotation("URL", token)
                    withStyle(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)) {
                        append(token)
                    }
                    pop()
                }
                else -> append(token)
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.lines()
    val blocks = mutableListOf<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        when {
            trimmed.isEmpty() -> i++
            trimmed.startsWith("```") -> {
                val lang = trimmed.removePrefix("```").trim()
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                if (i < lines.size) i++
                blocks.add(MdBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            }
            trimmed.startsWith("$$") -> {
                val mathLines = mutableListOf<String>()
                if (trimmed.length > 2 && trimmed.endsWith("$$")) {
                    blocks.add(MdBlock.MathBlock(trimmed.removeSurrounding("$$").trim()))
                    i++
                } else {
                    i++
                    while (i < lines.size && !lines[i].trim().endsWith("$$")) {
                        mathLines.add(lines[i])
                        i++
                    }
                    if (i < lines.size) i++
                    blocks.add(MdBlock.MathBlock(mathLines.joinToString("\n")))
                }
            }
            trimmed.startsWith("|") && i + 1 < lines.size && lines[i + 1].trim().matches(Regex("^\\|[\\s:\\-|]+$")) -> {
                val headers = trimmed.trim('|').split('|').map { it.trim() }
                i += 2
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    rows.add(lines[i].trim().trim('|').split('|').map { it.trim() })
                    i++
                }
                blocks.add(MdBlock.TableBlock(headers, rows))
            }
            trimmed.startsWith("### ") -> {
                blocks.add(MdBlock.Heading(3, trimmed.removePrefix("### ").trim()))
                i++
            }
            trimmed.startsWith("## ") -> {
                blocks.add(MdBlock.Heading(2, trimmed.removePrefix("## ").trim()))
                i++
            }
            trimmed.startsWith("# ") -> {
                blocks.add(MdBlock.Heading(1, trimmed.removePrefix("# ").trim()))
                i++
            }
            trimmed.startsWith("> ") -> {
                blocks.add(MdBlock.Quote(trimmed.removePrefix("> ").trim()))
                i++
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                blocks.add(MdBlock.BulletItem("•", trimmed.drop(2).trim()))
                i++
            }
            trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                val num = trimmed.substringBefore('.')
                blocks.add(MdBlock.BulletItem("$num.", trimmed.substringAfter('.').trim()))
                i++
            }
            else -> {
                val para = StringBuilder(trimmed)
                i++
                while (i < lines.size) {
                    val nxt = lines[i].trim()
                    if (nxt.isEmpty() || nxt.startsWith("#") || nxt.startsWith("```") || nxt.startsWith("- ") ||
                        nxt.startsWith("* ") || nxt.startsWith("> ") || nxt.startsWith("|") || nxt.startsWith("$$") ||
                        nxt.matches(Regex("^\\d+\\.\\s+.*"))
                    ) break
                    para.append(" ").append(nxt)
                    i++
                }
                blocks.add(MdBlock.Paragraph(para.toString()))
            }
        }
    }
    return blocks
}
