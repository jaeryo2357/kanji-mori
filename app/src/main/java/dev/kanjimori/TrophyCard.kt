package dev.kanjimori

import android.content.Context
import android.graphics.*
import kotlin.math.cos
import kotlin.math.sin

internal data class Cabinet(val days: Days, val best: Int, val correct: Long) {
    val earned get() = streakAwards.count { best >= it } + answerAwards.count { correct >= it }
    val next get() = streakAwards.firstOrNull { it > best }
}
internal val streakAwards = listOf(1, 3, 7, 14, 30, 100)
internal val answerAwards = listOf(10, 50, 100, 300, 500, 1000)

internal fun cabinet(scores: Map<Long, Score>, day: Long, days: Days = studyDays(scores, day)): Cabinet {
    var last: Long? = null
    var count = 0
    var best = 0
    var hits = 0L
    for ((date, score) in scores.toSortedMap()) {
        if (date > day || score.total <= 0) continue
        count = if (last == date - 1) count + 1 else 1
        best = maxOf(best, count)
        last = date
        hits += score.correct
    }
    return Cabinet(days, best, hits)
}

private fun ink(hex: String) = Color.parseColor("#" + hex)
private fun gold() = LinearGradient(135f, 0f, 465f, 0f,
    intArrayOf(ink("F59314"), ink("FFF28D"), ink("FFCA29"), ink("FF9911"), ink("FFF092")),
    null, Shader.TileMode.CLAMP)

// A 600 x 520 drawing shared by the home badge, the cabinet and the exported card.
internal fun Canvas.drawCup() {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    fun solid(hex: String) { p.shader = null; p.color = ink(hex) }
    fun box(x: Float, y: Float, w: Float, h: Float, r: Float) =
        drawRoundRect(x, y, x+w, y+h, r, r, p)
    solid("141248")
    drawOval(131f, 446f, 469f, 483f, p)
    for (mirror in listOf(1f, -1f)) {
        save()
        scale(mirror, 1f, 300f, 0f)
        val handle = Path().apply {
            moveTo(179f, 112f); lineTo(79f, 112f)
            cubicTo(79f, 228f, 139f, 267f, 223f, 269f)
        }
        p.style = Paint.Style.STROKE
        p.strokeJoin = Paint.Join.ROUND
        p.strokeWidth = 34f
        solid("DB710B")
        drawPath(handle, p)
        p.strokeWidth = 20f
        solid("FFDD57")
        drawPath(handle, p)
        p.style = Paint.Style.FILL
        restore()
    }
    p.shader = gold()
    drawPath(Path().apply {
        moveTo(268f, 290f); quadTo(298f, 373f, 207f, 397f)
        lineTo(393f, 397f); quadTo(302f, 373f, 332f, 290f); close()
    }, p)
    box(193f, 385f, 214f, 33f, 16f)
    solid("E47709")
    box(167f, 406f, 266f, 56f, 15f)
    p.shader = gold()
    box(167f, 400f, 266f, 52f, 15f)
    solid("37227E")
    box(205f, 411f, 190f, 30f, 8f)
    solid("FFF9C8")
    box(257f, 422f, 86f, 8f, 4f)
    val bowl = Path().apply {
        moveTo(139f, 77f); cubicTo(139f, 407f, 461f, 407f, 461f, 77f); close()
    }
    solid("ED7906")
    save(); translate(0f, 12f); drawPath(bowl, p); restore()
    p.shader = gold()
    drawPath(bowl, p)
    solid("ED810B")
    box(114f, 53f, 372f, 52f, 25f)
    p.shader = gold()
    box(114f, 45f, 372f, 48f, 24f)
    solid("FFFACF")
    box(137f, 52f, 207f, 10f, 5f)
    solid("FFF7AE")
    drawCircle(300f, 206f, 78f, p)
    solid("E9810F")
    drawCircle(300f, 206f, 68f, p)
    solid("FFF4AA")
    box(268f, 164f, 64f, 84f, 9f)
    solid("E9810F")
    box(281f, 177f, 38f, 22f, 2f)
    box(281f, 212f, 38f, 22f, 2f)
    for ((x,y,r) in listOf(Triple(65f,340f,34f),Triple(502f,65f,47f),Triple(478f,321f,25f))) {
        solid("FFFACC")
        drawPath(Path().apply {
            moveTo(x,y-r); quadTo(x+4,y-5,x+r,y); quadTo(x+4,y+5,x,y+r)
            quadTo(x-4,y+5,x-r,y); quadTo(x-4,y-5,x,y-r)
        },p)
    }
}

internal fun awardCard(context: Context, stats: Cabinet, record: Boolean): Bitmap {
    val image = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888)
    val c = Canvas(image)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = RadialGradient(540f, 466f, 912f, ink("6744FA"), ink("100F46"), Shader.TileMode.CLAMP)
    c.drawPaint(p)
    p.shader = null
    c.save()
    c.translate(540f, 470f)
    p.color = 0x0FFFFFFF
    repeat(18) {
        c.rotate(20f)
        c.drawPath(Path().apply { moveTo(0f,0f); lineTo(-48f,-619f); lineTo(48f,-619f); close() },p)
    }
    c.restore()
    val colors = listOf("FFD956","89F9ED","FF87BA","FFFFFF")
    repeat(32) { i ->
        if (i in 7..9) return@repeat
        val angle = i * Math.PI / 16
        c.save()
        c.translate(540f + cos(angle).toFloat() * (405 + i%3*31), 474f + sin(angle).toFloat() * (294 + i%4*25))
        c.rotate(47f*i)
        p.color = ink(colors[i%4])
        c.drawRoundRect(-6f,-14f,6f,14f,5f,5f,p)
        c.restore()
    }
    fun label(text: String, y: Float, size: Float, hex: String) {
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        p.color = ink(hex)
        p.textSize = size
        if (p.measureText(text) > 940) p.textSize *= 940 / p.measureText(text)
        c.drawText(text, 540f, y, p)
    }
    c.save(); c.translate(192f, 159f); c.scale(1.16f,1.16f); c.drawCup(); c.restore()
    label(context.getString(R.string.app_name), 102f, 41f, "FFFFFF")
    val d = stats.days
    label(context.getString(if (record) R.string.best_label else R.string.streak_label), 795f, 54f, "FFF6A0")
    val number = context.getString(R.string.streak_reward, if (record) stats.best else d.streak)
    label(number, 1035f, 232f, "3A209E")
    label(number, 1023f, 232f, "FFFFFF")
    p.color = 0x25FFFFFF
    c.drawRoundRect(83f,1090f,997f,1285f,48f,48f,p)
    label(context.getString(R.string.card_info,d.elapsed,d.total),1174f,46f,"FFFFFF")
    label(context.getString(R.string.card_summary,stats.best,stats.correct),1241f,39f,"D6D1FF")
    return image
}
