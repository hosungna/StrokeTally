package com.hosungna.golfscorecard

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/** System share sheet helpers: plain-text summary and a rendered PNG scorecard. */
object Sharing {

    fun shareText(ctx: Context, chooserTitle: String, subject: String, text: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            ctx.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
        }
    }

    /** Renders the scorecard PNG into cache/shared/ and opens the system share sheet. */
    fun shareScorecardImage(ctx: Context, round: Round, chooserTitle: String, lang: Lang): Boolean {
        return try {
            val bitmap = ScorecardImage.render(ctx.resources, round)
            val dir = File(ctx.cacheDir, "shared")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "stroketally-" + round.dateIso + "-" + round.id.takeLast(4) + ".png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, Core.shareText(round, lang))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Throwable) {
            false
        }
    }
}

/** Draws the shareable scorecard PNG (1080 px wide, Masters Emerald + Cream). */
object ScorecardImage {
    private const val W = 1080
    private val BG = Color.parseColor("#FAF8F3")
    private val EMERALD = Color.parseColor("#0E4B32")
    private val EMERALD_SOFT = Color.parseColor("#E3EFE6")
    private val INK = Color.parseColor("#1F2937")
    private val MUTED = Color.parseColor("#6B7280")
    private val GOLD = Color.parseColor("#B8933B")
    private val BORDER = Color.parseColor("#E2DCCD")
    private val WHITE = Color.WHITE

    private fun paint(color: Int, size: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color
        p.textSize = size
        p.textAlign = align
        p.typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        return p
    }

    fun render(res: Resources, round: Round): Bitmap {
        val holes = round.holes
        val nines = if (holes > 9) 2 else 1
        val hasPar = round.pars.any { it != null }
        val hasYds = round.yards.any { it != null }
        val hasGross = Core.grossTotal(round) != null
        val hasPutts = Core.puttsTotal(round) != null
        val rowCount = (if (hasPar) 1 else 0) + (if (hasYds) 1 else 0) + 1 + (if (hasGross) 1 else 0) + (if (hasPutts) 1 else 0)
        val rowH = 60f
        val tableH = 78f + rowCount * rowH + 64f
        val totalH = (300f + 190f + nines * (tableH + 28f) + 190f).toInt()
        val bmp = Bitmap.createBitmap(W, totalH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(BG)

        val pad = 48f
        // Header card
        val header = RectF(pad, pad, W - pad, pad + 220f)
        c.drawRoundRect(header, 36f, 36f, paint(EMERALD, 1f))
        c.drawText(res.getString(R.string.app_name), pad + 40f, pad + 66f, paint(GOLD, 30f, true))
        val namePaint = paint(WHITE, 52f, true)
        var nameSize = 52f
        namePaint.textSize = nameSize
        while (namePaint.measureText(round.courseName) > W - pad * 2 - 80f && nameSize > 30f) {
            nameSize -= 2f
            namePaint.textSize = nameSize
        }
        c.drawText(round.courseName, pad + 40f, pad + 130f, namePaint)
        val sub = mutableListOf(round.dateIso)
        if (round.teeName.isNotEmpty()) sub.add(round.teeName)
        sub.add(res.getString(R.string.holes_short, round.holes))
        c.drawText(sub.joinToString(" · "), pad + 40f, pad + 180f, paint(Color.parseColor("#CFE3D6"), 30f, false))

        // Summary tiles
        val ty = pad + 250f
        val gap = 18f
        val tileW = (W - pad * 2 - gap * 3) / 4f
        val tiles = listOf(
            res.getString(R.string.net_total) to Core.dispToPar(Core.netTotal(round)),
            res.getString(R.string.gross_total) to (Core.grossTotal(round)?.toString() ?: "—"),
            res.getString(R.string.putts_total) to (Core.puttsTotal(round)?.toString() ?: "—"),
            "GIR" to (Core.girStats(round).pct?.let { "$it%" } ?: "—")
        )
        for ((i, t) in tiles.withIndex()) {
            val x = pad + i * (tileW + gap)
            val r = RectF(x, ty, x + tileW, ty + 120f)
            c.drawRoundRect(r, 22f, 22f, paint(WHITE, 1f))
            val bp = paint(BORDER, 2f)
            bp.style = Paint.Style.STROKE
            c.drawRoundRect(r, 22f, 22f, bp)
            c.drawText(t.first, x + tileW / 2, ty + 42f, paint(MUTED, 22f, true, Paint.Align.CENTER))
            c.drawText(t.second, x + tileW / 2, ty + 92f, paint(INK, 40f, true, Paint.Align.CENTER))
        }

        // Nine tables
        var y = ty + 154f
        fun table(from: Int, to: Int, title: String) {
            val left = pad
            val right = W - pad
            val labelW = 120f
            val n = to - from + 1
            val cellW = (right - left - labelW) / n
            val top = y
            // header
            val head = RectF(left, top, right, top + 78f)
            c.drawRoundRect(head, 26f, 26f, paint(EMERALD, 1f))
            c.drawRect(left, top + 40f, right, top + 78f, paint(EMERALD, 1f))
            val hp = paint(WHITE, 26f, true)
            c.drawText(title, left + labelW / 2, top + 50f, paint(WHITE, 24f, true, Paint.Align.CENTER))
            for (k in 0 until n) {
                val cx = left + labelW + cellW * (k + 0.5f)
                c.drawText("${from + k}", cx, top + 52f, paint(WHITE, 26f, true, Paint.Align.CENTER))
            }
            var ry = top + 78f
            fun row(label: String, cells: List<String>, bold: Boolean = false, shade: Boolean = false) {
                if (shade) c.drawRect(left + 2f, ry, right - 2f, ry + rowH, paint(Color.WHITE, 1f))
                c.drawText(label, left + labelW / 2, ry + rowH * 0.64f, paint(MUTED, 22f, true, Paint.Align.CENTER))
                for (k in 0 until n) {
                    val cx = left + labelW + cellW * (k + 0.5f)
                    val txt = cells[k]
                    c.drawText(txt, cx, ry + rowH * 0.66f, paint(if (txt == "·") Color.parseColor("#B9BFC7") else INK, 25f, bold, Paint.Align.CENTER))
                }
                ry += rowH
            }
            val pars = (from..to).map { Core.parAt(round, it - 1) }
            val yds = (from..to).map { Core.yardAt(round, it - 1) }
            val scores = (from..to).map { round.scores.getOrNull(it - 1) }
            val grosses = (from..to).mapIndexed { k, _ -> Core.grossFor(scores[k]?.net, pars[k]) }
            if (hasPar) row(res.getString(R.string.row_par), pars.map { it?.toString() ?: "·" })
            if (hasYds) row(res.getString(R.string.row_yd), yds.map { it?.toString() ?: "·" })
            row(res.getString(R.string.row_net), scores.map { sc -> if (sc != null && sc.entered) Core.dispToPar(sc.net) else "·" }, bold = true, shade = true)
            if (hasGross) row(res.getString(R.string.row_gross), grosses.map { it?.toString() ?: "·" })
            if (hasPutts) row(res.getString(R.string.row_putts), scores.map { it?.putts?.toString() ?: "·" })
            // subtotal
            val st = Core.subtotal(round, from, to)
            val parts = mutableListOf<String>()
            st.net?.let { parts.add(res.getString(R.string.subtotal_net, Core.dispToPar(it))) }
            st.gross?.let { parts.add(res.getString(R.string.subtotal_gross, it.toString())) }
            if (st.par != null) parts.add(res.getString(R.string.subtotal_par_yards, st.par, st.yards?.let { Core.fmtInt(it) } ?: "—"))
            c.drawText(parts.joinToString(" · "), right - 20f, ry + 42f, paint(INK, 25f, true, Paint.Align.RIGHT))
            ry += 64f
            // card outline
            val op = paint(BORDER, 2f)
            op.style = Paint.Style.STROKE
            c.drawRoundRect(RectF(left, top, right, ry), 26f, 26f, op)
            y = ry + 28f
        }
        val frontTitle = res.getString(R.string.front_9)
        table(1, 9, frontTitle)
        if (holes > 9) table(10, 18, res.getString(R.string.back_9))

        // Footer
        c.drawText(res.getString(R.string.app_tagline), pad, y + 40f, paint(EMERALD, 28f, true))
        val fp = paint(MUTED, 20f, false)
        fp.textSize = 20f
        c.drawText(res.getString(R.string.attribution), pad, y + 74f, fp)
        return bmp
    }

}
