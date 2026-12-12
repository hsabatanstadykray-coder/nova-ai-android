package app.nova.chat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalUriHandler

private sealed interface MarkdownSegment {
    data class TextPart(val text: String) : MarkdownSegment
    data class CodePart(val language: String, val code: String) : MarkdownSegment
}

@Composable
fun MarkdownContent(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val segments = remember(text) { segmentMarkdown(text) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        segments.forEach { segment ->
            when (segment) {
                is MarkdownSegment.CodePart -> CodeBlock(segment.language, segment.code)
                is MarkdownSegment.TextPart -> {
                    if (segment.text.isNotBlank()) {
                        MarkdownRichText(
                            text = segment.text.trimEnd(),
                            color = color
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkdownRichText(
    text: String,
    color: Color
) {
    val uriHandler = LocalUriHandler.current
    val annotated = remember(text, color) { buildMarkdownAnnotated(text, color) }
    ClickableText(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge.copy(color = color),
        onClick = { offset ->
            annotated.getStringAnnotations("URL", offset, offset)
                .firstOrNull()
                ?.let { annotation ->
                    runCatching { uriHandler.openUri(annotation.item) }
                }
        }
    )
}

@Composable
private fun CodeBlock(language: String, code: String) {
    val clipboard = LocalClipboardManager.current
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceVariant.copy(alpha = 0.68f),
        shape = RoundedCornerShape(15.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.06f))
                        .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = language.ifBlank { "code" },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            color = scheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(code)) },
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "نسخ الكود",
                            tint = scheme.onSurfaceVariant
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = code.trimEnd(),
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = scheme.onSurface
                        )
                    )
                }
            }
        }
    }
}

private fun segmentMarkdown(text: String): List<MarkdownSegment> {
    val segments = mutableListOf<MarkdownSegment>()
    val buffer = StringBuilder()
    var inCode = false
    var language = ""

    fun flushText() {
        if (buffer.isNotEmpty()) {
            segments.add(MarkdownSegment.TextPart(buffer.toString()))
            buffer.clear()
        }
    }

    text.lines().forEach { line ->
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (inCode) {
                segments.add(MarkdownSegment.CodePart(language, buffer.toString()))
                buffer.clear()
                inCode = false
                language = ""
            } else {
                flushText()
                inCode = true
                language = trimmed.removePrefix("```").trim()
            }
            return@forEach
        }
        if (inCode) {
            if (buffer.isNotEmpty()) buffer.append('\n')
            buffer.append(line)
        } else {
            if (buffer.isNotEmpty()) buffer.append('\n')
            buffer.append(line)
        }
    }

    if (inCode && buffer.isNotEmpty()) {
        segments.add(MarkdownSegment.CodePart(language, buffer.toString()))
        buffer.clear()
    } else {
        flushText()
    }
    return segments.ifEmpty { listOf(MarkdownSegment.TextPart(text)) }
}

private fun buildMarkdownAnnotated(text: String, color: Color): AnnotatedString = buildAnnotatedString {
    val lines = text.lines()
    lines.forEachIndexed { index, rawLine ->
        val line = rawLine.trimEnd()
        val heading = Regex("^(#{1,3})\\s+(.*)$").find(line)
        val bullet = Regex("^\\s*[-*]\\s+(.*)$").find(line)
        val quote = Regex("^\\s*>\\s?(.*)$").find(line)
        when {
            heading != null -> {
                val level = heading.groupValues[1].length
                val start = length
                appendInline(heading.groupValues[2], color)
                addStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = when (level) {
                            1 -> 24.sp
                            2 -> 20.sp
                            else -> 18.sp
                        }
                    ),
                    start,
                    length
                )
            }
            bullet != null -> {
                append("• ")
                appendInline(bullet.groupValues[1], color)
            }
            quote != null -> {
                val start = length
                appendInline(quote.groupValues[1], color)
                addStyle(
                    SpanStyle(
                        color = color.copy(alpha = 0.72f),
                        fontStyle = FontStyle.Italic
                    ),
                    start,
                    length
                )
            }
            else -> appendInline(line, color)
        }
        if (index != lines.lastIndex) append('\n')
    }
}

private fun AnnotatedString.Builder.appendInline(raw: String, color: Color) {
    var index = 0
    val patterns = listOf(
        Regex("`([^`]+)`"),
        Regex("\\[([^]]+)]\\((https?://[^)\\s]+|mailto:[^)\\s]+)\\)"),
        Regex("\\*\\*([^*]+)\\*\\*"),
        Regex("__([^_]+)__"),
        Regex("(?<!\\*)\\*([^*\\n]+)\\*(?!\\*)"),
        Regex("(?<!_)_([^_\\n]+)_(?!_)"),
        Regex("~~([^~]+)~~")
    )
    while (index < raw.length) {
        var bestStart = -1
        var bestEnd = -1
        var bestMatch: MatchResult? = null
        var bestKind = 0
        patterns.forEachIndexed { kind, regex ->
            val match = regex.find(raw, index) ?: return@forEachIndexed
            if (bestStart == -1 || match.range.first < bestStart) {
                bestStart = match.range.first
                bestEnd = match.range.last + 1
                bestMatch = match
                bestKind = kind
            }
        }
        val match = bestMatch
        if (match == null) {
            append(raw.substring(index))
            break
        }
        if (bestStart > index) append(raw.substring(index, bestStart))
        when (bestKind) {
            0 -> {
                val start = length
                append(match.groupValues[1])
                addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = color.copy(alpha = 0.08f),
                        color = color
                    ),
                    start,
                    length
                )
            }
            1 -> {
                val start = length
                append(match.groupValues[1])
                addStyle(
                    SpanStyle(color = MaterialThemeAccent, textDecoration = TextDecoration.Underline),
                    start,
                    length
                )
                addStringAnnotation("URL", match.groupValues[2], start, length)
            }
            2, 3 -> {
                val start = length
                appendInline(match.groupValues[1], color)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
            }
            4, 5 -> {
                val start = length
                appendInline(match.groupValues[1], color)
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
            }
            else -> {
                val start = length
                append(match.groupValues[1])
                addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, length)
            }
        }
        index = bestEnd
    }
}

private val MaterialThemeAccent = Color(0xFF8B7CFF)
