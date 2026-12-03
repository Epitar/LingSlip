package com.lingslip.app.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration

data class CharStyle(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false
)

fun styleAt(spans: List<Span>, index: Int): CharStyle {
    var bold = false
    var italic = false
    var underline = false
    var strike = false
    spans.forEach { span ->
        if (index in span.start until span.end) {
            bold = bold || span.bold
            italic = italic || span.italic
            underline = underline || span.underline
            strike = strike || span.strike
        }
    }
    return CharStyle(bold, italic, underline, strike)
}

fun stylesOf(textLength: Int, spans: List<Span>): Array<CharStyle> =
    Array(textLength) { i -> styleAt(spans, i) }

fun spansFrom(styles: Array<CharStyle>): List<Span> {
    val out = mutableListOf<Span>()
    var start = 0
    while (start < styles.size) {
        val style = styles[start]
        var end = start + 1
        while (end < styles.size && styles[end] == style) end++
        if (style.bold || style.italic || style.underline || style.strike) {
            out += Span(start, end, style.bold, style.italic, style.underline, style.strike)
        }
        start = end
    }
    return out
}

/**
 * ?????? [start, end) ???
 * ?????? null ?????????????????????????
 */
fun toggleStyle(
    text: String,
    spans: List<Span>,
    start: Int,
    end: Int,
    bold: Boolean? = null,
    italic: Boolean? = null,
    underline: Boolean? = null,
    strike: Boolean? = null
): List<Span> {
    if (text.isEmpty()) return spans
    val s = start.coerceIn(0, text.length)
    val e = end.coerceIn(0, text.length)
    if (s >= e) return spans
    val styles = stylesOf(text.length, spans)
    var allOn = true
    for (i in s until e) {
        if (bold == true && !styles[i].bold) allOn = false
        if (italic == true && !styles[i].italic) allOn = false
        if (underline == true && !styles[i].underline) allOn = false
        if (strike == true && !styles[i].strike) allOn = false
    }
    val turnOn = !allOn
    for (i in s until e) {
        var st = styles[i]
        if (bold != null) st = st.copy(bold = turnOn)
        if (italic != null) st = st.copy(italic = turnOn)
        if (underline != null) st = st.copy(underline = turnOn)
        if (strike != null) st = st.copy(strike = turnOn)
        styles[i] = st
    }
    return spansFrom(styles)
}

/** ?????????????????/???????? */
fun remapSpans(spans: List<Span>, oldText: String, newText: String): List<Span> {
    if (spans.isEmpty()) return spans
    if (oldText == newText) return spans
    val minLen = minOf(oldText.length, newText.length)
    var prefix = 0
    while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++
    var suffix = 0
    while (suffix < minLen - prefix && oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]) suffix++
    val removedStart = prefix
    val removedEnd = oldText.length - suffix
    val delta = newText.length - oldText.length
    val out = mutableListOf<Span>()
    spans.forEach { span ->
        var s = span.start
        var e = span.end
        when {
            e <= removedStart -> Unit
            s >= removedEnd -> {
                s += delta
                e += delta
            }
            else -> {
                s = minOf(s, removedStart)
                e = if (removedEnd >= e) removedStart else e + delta
            }
        }
        s = s.coerceIn(0, newText.length)
        e = e.coerceIn(0, newText.length)
        if (e > s) out += span.copy(start = s, end = e)
    }
    return out
}

private fun decoration(underline: Boolean, strike: Boolean): TextDecoration? = when {
    underline && strike -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
    underline -> TextDecoration.Underline
    strike -> TextDecoration.LineThrough
    else -> null
}

fun annotated(text: String, spans: List<Span>): AnnotatedString = buildAnnotatedString {
    append(text)
    spans.forEach { span ->
        val start = span.start.coerceIn(0, text.length)
        val end = span.end.coerceIn(0, text.length)
        if (end > start) {
            addStyle(
                SpanStyle(
                    fontWeight = if (span.bold) FontWeight.Bold else null,
                    fontStyle = if (span.italic) FontStyle.Italic else null,
                    textDecoration = decoration(span.underline, span.strike)
                ),
                start,
                end
            )
        }
    }
}

class SpanVisualTransformation(private val spans: List<Span>) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(annotated(text.text, spans), OffsetMapping.Identity)
    }
}
