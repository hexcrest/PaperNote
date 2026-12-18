package com.papernote.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.papernote.app.domain.model.FormatStyle
import com.papernote.app.domain.model.RichSpan

fun buildStyledAnnotatedString(text: String, spans: List<RichSpan>): AnnotatedString {
    return buildAnnotatedString {
        append(text)
        val length = text.length
        for (span in spans) {
            val start = span.start.coerceIn(0, length)
            val end = span.end.coerceIn(0, length)
            if (start >= end) continue
            val style = when (span.style) {
                FormatStyle.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
                FormatStyle.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                FormatStyle.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
                FormatStyle.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                FormatStyle.H1 -> SpanStyle(fontSize = 23.sp, fontWeight = FontWeight.Bold)
                FormatStyle.H2 -> SpanStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                FormatStyle.BULLET, FormatStyle.NUMBERED -> SpanStyle(fontWeight = FontWeight.Medium)
            }
            addStyle(style, start, end)
        }
    }
}

class RichTextVisualTransformation(
    private val spans: List<RichSpan>
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            buildStyledAnnotatedString(text.text, spans),
            OffsetMapping.Identity
        )
    }
}

object RichTextEditorHelper {

    fun adjustSpansForTextChange(
        oldText: String,
        newText: String,
        spans: List<RichSpan>
    ): List<RichSpan> {
        if (oldText == newText || spans.isEmpty()) return spans
        val prefixLen = commonPrefixLength(oldText, newText)
        val oldRem = oldText.length - prefixLen
        val newRem = newText.length - prefixLen
        val suffixLen = commonSuffixLength(
            oldText.substring(prefixLen),
            newText.substring(prefixLen)
        ).coerceAtMost(minOf(oldRem, newRem))

        val oldChangedEnd = oldText.length - suffixLen
        val delta = newText.length - oldText.length

        return spans.mapNotNull { span ->
            val s = span.start
            val e = span.end
            val newS = when {
                s <= prefixLen -> s
                s >= oldChangedEnd -> (s + delta).coerceAtLeast(prefixLen)
                else -> prefixLen
            }
            val newE = when {
                e <= prefixLen -> e
                e >= oldChangedEnd -> (e + delta).coerceAtLeast(prefixLen)
                else -> (prefixLen + (newText.length - oldText.length + (oldChangedEnd - prefixLen))).coerceAtLeast(newS)
            }
            if (newS < newE && newE <= newText.length) {
                span.copy(start = newS, end = newE)
            } else {
                null
            }
        }
    }

    fun toggleStyleSpan(
        text: String,
        selection: TextRange,
        style: FormatStyle,
        currentSpans: List<RichSpan>
    ): List<RichSpan> {
        val start: Int
        val end: Int
        if (selection.collapsed) {
            // Apply to current line for H1/H2, or current word for inline styles
            if (style == FormatStyle.H1 || style == FormatStyle.H2) {
                val lineStart = text.lastIndexOf('\n', (selection.start - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
                val lineEnd = text.indexOf('\n', selection.start).let { if (it == -1) text.length else it }
                start = lineStart
                end = lineEnd
            } else {
                return currentSpans
            }
        } else {
            start = minOf(selection.start, selection.end)
            end = maxOf(selection.start, selection.end)
        }
        if (start >= end) return currentSpans

        val alreadyApplied = currentSpans.any { it.style == style && it.start <= start && it.end >= end }
        return if (alreadyApplied) {
            currentSpans.filterNot { it.style == style && it.start <= start && it.end >= end }
        } else {
            val cleaned = if (style == FormatStyle.H1 || style == FormatStyle.H2) {
                currentSpans.filterNot { (it.style == FormatStyle.H1 || it.style == FormatStyle.H2) && it.start < end && it.end > start }
            } else {
                currentSpans
            }
            cleaned + RichSpan(start = start, end = end, style = style)
        }
    }

    fun insertListPrefix(
        value: TextFieldValue,
        numbered: Boolean
    ): TextFieldValue {
        val text = value.text
        val cursor = value.selection.start.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        val prefix = if (numbered) {
            val linesBefore = text.substring(0, lineStart).lines().filter { it.isNotBlank() }
            val lastNum = linesBefore.lastOrNull()?.let { Regex("^(\\d+)\\.\\s").find(it)?.groupValues?.get(1)?.toIntOrNull() } ?: 0
            "${lastNum + 1}. "
        } else {
            "• "
        }
        val newText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
        val newCursor = cursor + prefix.length
        return value.copy(text = newText, selection = TextRange(newCursor))
    }

    private fun commonPrefixLength(a: String, b: String): Int {
        val max = minOf(a.length, b.length)
        var i = 0
        while (i < max && a[i] == b[i]) i++
        return i
    }

    private fun commonSuffixLength(a: String, b: String): Int {
        val max = minOf(a.length, b.length)
        var i = 0
        while (i < max && a[a.length - 1 - i] == b[b.length - 1 - i]) i++
        return i
    }
}
