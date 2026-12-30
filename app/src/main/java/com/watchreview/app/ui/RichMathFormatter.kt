package com.watchreview.app.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Html
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ReplacementSpan
import android.text.style.SubscriptSpan
import android.text.style.UnderlineSpan
import com.watchreview.app.data.Question
import com.watchreview.app.data.SubjectBank
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern

object RichMathFormatter {
    @Volatile
    private var mathTypefaceNormal: Typeface? = null

    @Volatile
    private var mathTypefaceBold: Typeface? = null

    private val formatCache = ConcurrentHashMap<String, CharSequence>()
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun ensureFont(context: Context): Typeface {
        mathTypefaceNormal?.let { return it }
        synchronized(this) {
            mathTypefaceNormal?.let { return it }
            val normal = Typeface.createFromAsset(context.applicationContext.assets, "fonts/math_symbols.ttf")
            val bold = Typeface.create(normal, Typeface.BOLD)
            mathTypefaceNormal = normal
            mathTypefaceBold = bold
            return normal
        }
    }

    private val U_BLANK_PATTERN = Pattern.compile(
        "<u>(.*?)</u>",
        Pattern.CASE_INSENSITIVE or Pattern.DOTALL
    )
    private val BR_PATTERN = Pattern.compile("<br\\s*/?>", Pattern.CASE_INSENSITIVE)
    private val TOKEN_PATTERN = Pattern.compile(
        "<span\\s+class=[\"']ov[\"']>(.*?)</span>|<sub>(.*?)</sub>|__BLANK__",
        Pattern.CASE_INSENSITIVE or Pattern.DOTALL
    )
    // Match electrical subscripts like I_S, R_B1, U_AB, X_L, A_u
    private val PLAIN_SUB_PATTERN = Pattern.compile("(?<![A-Za-z0-9_])([A-Za-z])_([A-Za-z0-9]{1,3})(?![A-Za-z0-9_])")

    fun formatCached(
        context: Context,
        cacheKey: String,
        raw: String,
        convertPlainSubscripts: Boolean = true
    ): CharSequence {
        if (raw.isEmpty()) return ""
        formatCache[cacheKey]?.let { return it }
        val built = format(context, raw, convertPlainSubscripts)
        formatCache[cacheKey] = built
        return built
    }

    fun formatFillAnswerText(raw: String): String {
        val parts = raw.split("；").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size <= 1) return raw
        val circled = arrayOf("①", "②", "③", "④", "⑤", "⑥", "⑦", "⑧")
        return parts.mapIndexed { idx, p ->
            val prefix = if (idx < circled.size) circled[idx] else "${idx + 1}."
            "$prefix $p"
        }.joinToString("\n")
    }

    fun formatStepsCached(context: Context, questionId: String, rawSteps: String): CharSequence {
        val key = "steps:$questionId"
        formatCache[key]?.let { return it }
        val normalized = rawSteps.split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
        val built = format(context, normalized, convertPlainSubscripts = true)
        formatCache[key] = built
        return built
    }

    fun formatSubjectiveAnswerCached(context: Context, q: Question): CharSequence {
        val key = "subjans:${q.id}"
        formatCache[key]?.let { return it }
        val raw = q.referenceSteps.ifBlank { q.referenceAnswer }
        val normalized = raw.split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
        val built = format(context, normalized, convertPlainSubscripts = true)
        formatCache[key] = built
        return built
    }

    fun buildMultiChoiceSubRaw(q: Question): String {
        return q.matchingOptions().joinToString("\n") { "${it.key}. ${it.html}" }
    }

    fun buildListAnswerRaw(q: Question): String = when (q.category) {
        "choice" -> {
            val optHtml = q.matchingOptionHtml()
            if (!optHtml.isNullOrBlank()) "答案：${q.referenceAnswer.trim()} · $optHtml"
            else "答案：${q.referenceAnswer.trim()}"
        }
        "multi_choice" -> {
            val summary = q.matchingOptions().joinToString(" / ") { it.html }
            if (summary.isNotBlank()) "答案：${q.referenceAnswer.trim()} · $summary"
            else "答案：${q.referenceAnswer.trim()}"
        }
        "judge" -> if (q.isJudgeTrue()) "✓ 正确" else "✗ 错误"
        else -> "答案：${q.referenceAnswer.trim()}"
    }

    fun prewarmAll(context: Context, subjects: List<SubjectBank>) {
        ensureFont(context)
        for (bank in subjects) {
            for (q in bank.questions) {
                formatCached(context, "stem:${q.id}", q.stemHtml, convertPlainSubscripts = false)
                if (q.plainPreview.isNotBlank()) {
                    formatCached(context, "prev:${q.id}", q.plainPreview, convertPlainSubscripts = false)
                }
                if (!q.isSubjectiveCategory()) {
                    formatCached(
                        context,
                        "listans:${q.id}",
                        buildListAnswerRaw(q),
                        convertPlainSubscripts = q.category != "judge"
                    )
                }
                when (q.category) {
                    "multi_choice" -> {
                        val subRaw = buildMultiChoiceSubRaw(q)
                        if (subRaw.isNotBlank()) {
                            formatCached(context, "choiceans:${q.id}", subRaw, convertPlainSubscripts = true)
                        }
                        for (opt in q.options) {
                            formatCached(context, "opt:${q.id}:${opt.key}", opt.html, convertPlainSubscripts = true)
                        }
                    }
                    "fill" -> {
                        formatCached(
                            context,
                            "ans:${q.id}",
                            formatFillAnswerText(q.referenceAnswer),
                            convertPlainSubscripts = true
                        )
                    }
                    "choice" -> {
                        val optHtml = q.matchingOptionHtml()
                        if (!optHtml.isNullOrBlank()) {
                            formatCached(context, "choiceans:${q.id}", optHtml, convertPlainSubscripts = true)
                        }
                        for (opt in q.options) {
                            formatCached(context, "opt:${q.id}:${opt.key}", opt.html, convertPlainSubscripts = true)
                        }
                    }
                    "judge" -> {
                        val raw = if (q.isJudgeTrue()) "✓ 正确" else "✗ 错误"
                        formatCached(context, "ans:${q.id}", raw, convertPlainSubscripts = false)
                    }
                    else -> {
                        if (q.referenceSteps.isNotBlank() || q.referenceAnswer.isNotBlank()) {
                            formatSubjectiveAnswerCached(context, q)
                        }
                    }
                }
            }
        }
    }

    fun splitTerms(query: String): List<String> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return emptyList()
        return trimmed.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
    }

    fun highlightWithTerms(
        context: Context,
        cacheKey: String,
        plainText: String,
        terms: List<String>,
        highlightBg: Int,
        highlightFg: Int
    ): CharSequence {
        if (terms.isEmpty()) {
            return formatCached(context, cacheKey, plainText, convertPlainSubscripts = false)
        }
        val normal = ensureFont(context)
        val bold = mathTypefaceBold ?: normal
        val ssb = SpannableStringBuilder(plainText)
        applySymbolFont(ssb, normal, bold)
        val lower = plainText.lowercase()
        for (term in terms) {
            var from = 0
            while (from < lower.length) {
                val found = lower.indexOf(term, from)
                if (found < 0) break
                val end = found + term.length
                ssb.setSpan(BackgroundColorSpan(highlightBg), found, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(ForegroundColorSpan(highlightFg), found, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                from = end
            }
        }
        return ssb
    }

    fun format(context: Context, raw: String, convertPlainSubscripts: Boolean = true): CharSequence {
        val normal = ensureFont(context)
        val bold = mathTypefaceBold ?: normal
        if (raw.isEmpty()) return ""

        var text = BR_PATTERN.matcher(raw).replaceAll("\n")
        val blankMatcher = U_BLANK_PATTERN.matcher(text)
        val blankBuf = StringBuffer()
        while (blankMatcher.find()) {
            blankMatcher.appendReplacement(blankBuf, " __BLANK__ ")
        }
        blankMatcher.appendTail(blankBuf)
        text = blankBuf.toString()

        val ssb = SpannableStringBuilder()
        var idx = 0
        val m = TOKEN_PATTERN.matcher(text)
        while (m.find()) {
            if (m.start() > idx) {
                appendDecoded(ssb, text.substring(idx, m.start()))
            }
            val ovContent = m.group(1)
            val subContent = m.group(2)
            when {
                ovContent != null -> {
                    val decoded = decodeEntities(ovContent)
                    val start = ssb.length
                    ssb.append(decoded)
                    ssb.setSpan(OverlineSpan(), start, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                subContent != null -> {
                    val decoded = decodeEntities(subContent)
                    val start = ssb.length
                    ssb.append(decoded)
                    ssb.setSpan(SubscriptSpan(), start, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    ssb.setSpan(RelativeSizeSpan(0.747f), start, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                else -> {
                    val start = ssb.length
                    ssb.append("    ")
                    ssb.setSpan(UnderlineSpan(), start, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            idx = m.end()
        }
        if (idx < text.length) {
            appendDecoded(ssb, text.substring(idx))
        }

        // Replace combining overlines like B\u0305 with crisp OverlineSpan
        var pos = 0
        while (pos < ssb.length - 1) {
            if (ssb[pos + 1] == '\u0305') {
                ssb.delete(pos + 1, pos + 2)
                ssb.setSpan(OverlineSpan(), pos, pos + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else {
                pos++
            }
        }

        if (convertPlainSubscripts) {
            val snapshot = ssb.toString()
            val sm = PLAIN_SUB_PATTERN.matcher(snapshot)
            val ranges = mutableListOf<IntArray>()
            while (sm.find()) {
                ranges.add(intArrayOf(sm.start(2) - 1, sm.end(2)))
            }
            for (i in ranges.indices.reversed()) {
                val underscoreIdx = ranges[i][0]
                val subEnd = ranges[i][1]
                ssb.delete(underscoreIdx, underscoreIdx + 1)
                val adjustedEnd = subEnd - 1
                if (underscoreIdx < adjustedEnd) {
                    ssb.setSpan(SubscriptSpan(), underscoreIdx, adjustedEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    ssb.setSpan(RelativeSizeSpan(0.747f), underscoreIdx, adjustedEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }

        applySymbolFont(ssb, normal, bold)
        return ssb
    }

    private fun appendDecoded(ssb: SpannableStringBuilder, chunk: String) {
        if (chunk.isEmpty()) return
        ssb.append(decodeEntities(chunk))
    }

    private fun decodeEntities(s: String): String {
        if (!s.contains('&') && !s.contains('<')) return s
        val cleaned = s.replace(Regex("</?[^>]+>"), "")
        return Html.fromHtml(cleaned, Html.FROM_HTML_MODE_LEGACY).toString()
            .replace('\u00A0', ' ')
    }

    private fun needsMathFont(ch: Char): Boolean {
        val code = ch.code
        if (code <= 0x7E || ch == '\n' || ch == '\t' || ch == '\r') return false
        if (code in 0x4E00..0x9FFF) return false
        if (ch in "《》：—【】；、…“”·。（），！？‘’") return false
        return true
    }

    private fun applySymbolFont(ssb: SpannableStringBuilder, normal: Typeface, bold: Typeface) {
        var i = 0
        val len = ssb.length
        while (i < len) {
            if (needsMathFont(ssb[i])) {
                val start = i
                i++
                while (i < len && (needsMathFont(ssb[i]) || ssb[i] == '\u0307')) {
                    i++
                }
                val spanStart = if (start > 0 && ssb[start] == '\u0307') start - 1 else start
                ssb.setSpan(MathTypefaceSpan(normal, bold), spanStart, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else {
                i++
            }
        }
    }

    /**
     * Uses pre-cached normal & bold Typefaces — ZERO allocations during onDraw/onMeasure.
     */
    private class MathTypefaceSpan(
        private val normal: Typeface,
        private val bold: Typeface
    ) : MetricAffectingSpan() {
        override fun updateDrawState(tp: TextPaint) {
            val isBold = tp.typeface?.isBold == true
            tp.typeface = if (isBold) bold else normal
        }

        override fun updateMeasureState(tp: TextPaint) {
            val isBold = tp.typeface?.isBold == true
            tp.typeface = if (isBold) bold else normal
        }
    }

    private class OverlineSpan : ReplacementSpan() {
        override fun getSize(
            paint: Paint,
            text: CharSequence,
            start: Int,
            end: Int,
            fm: Paint.FontMetricsInt?
        ): Int {
            if (fm != null) {
                val orig = paint.fontMetricsInt
                fm.ascent = orig.ascent - (paint.textSize * 0.14f).toInt()
                fm.top = orig.top - (paint.textSize * 0.14f).toInt()
                fm.descent = orig.descent
                fm.bottom = orig.bottom
                fm.leading = orig.leading
            }
            return paint.measureText(text, start, end).toInt() + 2
        }

        override fun draw(
            canvas: Canvas,
            text: CharSequence,
            start: Int,
            end: Int,
            x: Float,
            top: Int,
            y: Int,
            bottom: Int,
            paint: Paint
        ) {
            val width = paint.measureText(text, start, end)
            val pad = 1f
            canvas.drawText(text, start, end, x + pad, y.toFloat(), paint)
            val barY = y + paint.ascent() * 0.885f
            val prevStroke = paint.strokeWidth
            val prevStyle = paint.style
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (paint.textSize * 0.085f).coerceAtLeast(1.8f)
            canvas.drawLine(x + pad, barY, x + pad + width, barY, paint)
            paint.strokeWidth = prevStroke
            paint.style = prevStyle
        }
    }
}
