package com.harsha.myapplication.ui.notes

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.toArgb
import com.harsha.myapplication.data.NoteImages
import com.harsha.myapplication.ui.editor.highlightColorOf
import com.harsha.myapplication.ui.editor.richtext.FmtType
import com.harsha.myapplication.ui.editor.richtext.FormatSpan
import com.harsha.myapplication.ui.editor.richtext.OBJ
import com.harsha.myapplication.ui.editor.richtext.TextSize
import com.harsha.myapplication.ui.editor.richtext.imgAlign
import com.harsha.myapplication.ui.editor.richtext.imgIdx
import com.harsha.myapplication.ui.editor.richtext.imgPct
import com.harsha.myapplication.ui.editor.richtext.markerOf
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Converts a whole note (title, date, formatted text, lists, alignment and pictures) into a paginated
 * A4 PDF. Pure Android framework APIs ([PdfDocument] + [StaticLayout]) - no extra libraries.
 *
 * Call [write] from a background thread.
 */
internal object NotePdfExporter {

    // A4 in PostScript points (1/72 inch)
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 48f
    private const val MARGIN_TOP = 52f
    private const val MARGIN_BOTTOM = 56f
    private const val BODY_PT = 12f          // the editor's "Normal" 16sp maps to 12pt
    private const val SP_TO_PT = 0.75f
    private const val IMAGE_GAP = 6f

    private val contentW = PAGE_W - 2 * MARGIN_X
    private val bottomLimit = PAGE_H - MARGIN_BOTTOM

    /** One thing to paint on a page (already positioned). */
    private fun interface Op {
        fun draw(canvas: Canvas)
    }

    private class Page {
        val ops = ArrayList<Op>()
    }

    /** Writes the note as a PDF to [out]. Returns false if there was nothing to write. */
    fun write(
        out: OutputStream,
        title: String?,
        date: String?,
        text: String,
        spans: List<FormatSpan>,
        aligns: List<Int>,
        images: List<String>,
    ): Boolean {
        val pages = ArrayList<Page>()
        var page = Page().also { pages.add(it) }
        var y = MARGIN_TOP

        fun newPage() {
            page = Page().also { pages.add(it) }
            y = MARGIN_TOP
        }

        fun addGap(h: Float) {
            y += h
            if (y >= bottomLimit) newPage()
        }

        // ---- header: title, date, divider ----
        if (!title.isNullOrBlank()) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                color = INK
            }
            val layout = buildLayout(SpannableStringBuilder(title.trim()), tp, Layout.Alignment.ALIGN_NORMAL)
            val ly = y
            page.ops.add(Op { c -> drawLayout(c, layout, 0, layout.lineCount - 1, ly) })
            y += layout.height + 4f
        }
        if (!date.isNullOrBlank()) {
            val dp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 10f
                color = MUTED
            }
            val layout = buildLayout(SpannableStringBuilder(date), dp, Layout.Alignment.ALIGN_NORMAL)
            val ly = y
            page.ops.add(Op { c -> drawLayout(c, layout, 0, layout.lineCount - 1, ly) })
            y += layout.height + 8f
        }
        if (!title.isNullOrBlank() || !date.isNullOrBlank()) {
            val ly = y
            page.ops.add(Op { c ->
                val p = Paint().apply { color = RULE; strokeWidth = 0.8f }
                c.drawLine(MARGIN_X, ly, MARGIN_X + contentW, ly, p)
            })
            y += 14f
        }

        // ---- body, one editor line (paragraph) at a time ----
        var lineStart = 0
        var lineNo = 0
        val n = text.length
        while (lineStart <= n) {
            val nl = text.indexOf('\n', lineStart).let { if (it < 0) n else it }
            val raw = text.substring(lineStart, nl)
            val align = aligns.getOrElse(lineNo) { 0 }

            val imgSpan = if (raw.indexOf(OBJ) >= 0) {
                spans.firstOrNull { it.type == FmtType.Image && it.start in lineStart until max(nl, lineStart + 1) }
            } else null

            if (imgSpan != null) {
                val name = images.getOrNull(imgIdx(imgSpan.arg))
                val bmp = name?.let { NoteImages.decode(it) }
                if (bmp != null) {
                    val pct = imgPct(imgSpan.arg).coerceIn(10, 100)
                    var w = contentW * pct / 100f
                    var h = w * bmp.height / bmp.width
                    val maxH = bottomLimit - MARGIN_TOP
                    if (h > maxH) {
                        w *= maxH / h
                        h = maxH
                    }
                    if (y + h > bottomLimit) newPage()
                    val x = when (imgAlign(imgSpan.arg)) {
                        1 -> MARGIN_X + (contentW - w) / 2f
                        2 -> MARGIN_X + contentW - w
                        else -> MARGIN_X
                    }
                    val iy = y
                    val fw = w
                    val fh = h
                    page.ops.add(Op { c -> drawImage(c, bmp, x, iy, fw, fh) })
                    y += h + IMAGE_GAP
                }
            }

            val clean = raw.replace(OBJ.toString(), "")
            if (clean.isNotEmpty() || imgSpan == null) {
                if (clean.isEmpty()) {
                    // blank line = one body line of vertical space
                    addGap(BODY_PT * 1.45f)
                } else {
                    val built = buildParagraph(clean, lineStart, raw, spans)
                    val layout = buildLayout(built, basePaint(), alignmentOf(align), justify = align == 3)
                    var first = 0
                    while (first < layout.lineCount) {
                        val avail = bottomLimit - y
                        var last = first
                        val base = layout.getLineTop(first)
                        while (last + 1 < layout.lineCount && layout.getLineBottom(last + 1) - base <= avail) last++
                        val fits = layout.getLineBottom(last) - base <= avail
                        if (!fits && y > MARGIN_TOP + 0.5f) {
                            newPage()
                            continue
                        }
                        val f = first
                        val l = last
                        val ly = y
                        page.ops.add(Op { c -> drawLayout(c, layout, f, l, ly) })
                        y += layout.getLineBottom(l) - base
                        first = last + 1
                        if (first < layout.lineCount) newPage()
                    }
                    y += 3f
                    if (y >= bottomLimit) newPage()
                }
            }

            lineStart = nl + 1
            lineNo++
        }

        // Nothing but an empty first page -> nothing to export
        if (pages.size == 1 && pages[0].ops.isEmpty()) return false

        // ---- render pages (footer needs the total) ----
        val doc = PdfDocument()
        try {
            val footer = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 9f
                color = MUTED
                textAlign = Paint.Align.CENTER
            }
            pages.forEachIndexed { i, pg ->
                val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, i + 1).create()
                val p = doc.startPage(info)
                pg.ops.forEach { it.draw(p.canvas) }
                p.canvas.drawText("${i + 1} / ${pages.size}", PAGE_W / 2f, PAGE_H - 26f, footer)
                doc.finishPage(p)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
        return true
    }

    // -----------------------------------------------------------------------------------------

    private val INK = AColor.parseColor("#1A1A1A")
    private val MUTED = AColor.parseColor("#7A7A7A")
    private val RULE = AColor.parseColor("#CCCCCC")

    private fun basePaint() = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = BODY_PT
        color = INK
    }

    private fun alignmentOf(a: Int) = when (a) {
        1 -> Layout.Alignment.ALIGN_CENTER
        2 -> Layout.Alignment.ALIGN_OPPOSITE
        else -> Layout.Alignment.ALIGN_NORMAL
    }

    @Suppress("DEPRECATION")
    private fun buildLayout(
        text: CharSequence,
        paint: TextPaint,
        align: Layout.Alignment,
        justify: Boolean = false,
    ): StaticLayout {
        val w = contentW.toInt()
        if (Build.VERSION.SDK_INT >= 23) {
            val b = StaticLayout.Builder.obtain(text, 0, text.length, paint, w)
                .setAlignment(align)
                .setLineSpacing(0f, 1.25f)
                .setIncludePad(false)
            if (justify && Build.VERSION.SDK_INT >= 26) b.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
            return b.build()
        }
        return StaticLayout(text, paint, w, align, 1.25f, 0f, false)
    }

    /**
     * The paragraph with the note's formatting applied. [lineStart] is the offset of [raw] inside the
     * whole note text; [clean] is [raw] without the image placeholder characters.
     */
    private fun buildParagraph(
        clean: String,
        lineStart: Int,
        raw: String,
        spans: List<FormatSpan>,
    ): SpannableStringBuilder {
        val sb = SpannableStringBuilder(clean)
        val lineEnd = lineStart + raw.length
        // Offsets move left when placeholder characters were removed.
        val objPos = raw.indices.filter { raw[it] == OBJ }
        fun map(abs: Int): Int {
            val rel = (abs - lineStart).coerceIn(0, raw.length)
            return (rel - objPos.count { it < rel }).coerceIn(0, clean.length)
        }

        val f = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        for (sp in spans) {
            if (sp.end <= lineStart || sp.start >= lineEnd) continue
            val s = map(max(sp.start, lineStart))
            val e = map(min(sp.end, lineEnd))
            if (s >= e) continue
            when (sp.type) {
                FmtType.Bold -> sb.setSpan(StyleSpan(Typeface.BOLD), s, e, f)
                FmtType.Italic -> sb.setSpan(StyleSpan(Typeface.ITALIC), s, e, f)
                FmtType.Underline -> sb.setSpan(UnderlineSpan(), s, e, f)
                FmtType.Strike -> sb.setSpan(StrikethroughSpan(), s, e, f)
                FmtType.Highlight -> sb.setSpan(
                    BackgroundColorSpan(highlightColorOf(sp.arg).toArgb()), s, e, f
                )
                FmtType.Size -> TextSize.entries.getOrNull(sp.arg)?.let {
                    sb.setSpan(AbsoluteSizeSpan((it.size.value * SP_TO_PT).toInt(), false), s, e, f)
                }
                FmtType.Color -> sb.setSpan(ForegroundColorSpan(readable(sp.arg)), s, e, f)
                FmtType.Quote -> {
                    sb.setSpan(StyleSpan(Typeface.ITALIC), s, e, f)
                    sb.setSpan(BackgroundColorSpan(AColor.argb(34, 128, 128, 128)), s, e, f)
                }
                else -> Unit // Image / Align are handled elsewhere
            }
        }

        // Hanging indent for list items so wrapped lines sit under the text, not the marker.
        markerOf(clean)?.let { m ->
            val len = m.length.coerceIn(0, clean.length)
            if (len > 0) {
                val rest = basePaint().measureText(clean, 0, len).toInt()
                sb.setSpan(LeadingMarginSpan.Standard(0, rest), 0, clean.length, Spanned.SPAN_PARAGRAPH)
            }
        }
        return sb
    }

    /** Stored colours were picked for a screen; very light ones disappear on white paper. */
    private fun readable(argb: Int): Int {
        val r = AColor.red(argb)
        val g = AColor.green(argb)
        val b = AColor.blue(argb)
        val lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        return if (lum > 0.85) INK else (argb or (0xFF shl 24))
    }

    private fun drawLayout(c: Canvas, layout: StaticLayout, first: Int, last: Int, y: Float) {
        val top = layout.getLineTop(first).toFloat()
        val bottom = layout.getLineBottom(last).toFloat()
        c.save()
        c.translate(MARGIN_X, y - top)
        c.clipRect(0f, top, contentW, bottom)
        layout.draw(c)
        c.restore()
    }

    private fun drawImage(c: Canvas, bmp: Bitmap, x: Float, y: Float, w: Float, h: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        c.drawBitmap(bmp, null, android.graphics.RectF(x, y, x + w, y + h), paint)
    }
}
