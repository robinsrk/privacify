package dev.robin.privacify.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ShareCardRenderer {

    suspend fun renderShareCard(
        score: Int,
        type: String,
        sensorStats: Map<String, Int>
    ): Bitmap = withContext(Dispatchers.Default) {
        val (width, height) = when (type.lowercase()) {
            "story" -> 1080 to 1920
            "post" -> 1080 to 1350
            else -> 1080 to 1080
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val gradient = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(0xFF6750A4.toInt(), 0xFF7D5260.toInt(), 0xFF1C1B1F.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        bgPaint.shader = gradient
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val cardRect = RectF(width * 0.06f, height * 0.08f, width * 0.94f, height * 0.92f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            setShadowLayer(32f, 0f, 16f, 0x40000000)
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF6750A4.toInt()
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("PRIVACIFY", width / 2f, cardRect.top + 90f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF49454F.toInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Privacy Score", width / 2f, cardRect.top + 135f, subtitlePaint)

        val scoreText = score.coerceIn(0, 100).toString()
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                score >= 80 -> 0xFF2A9D8F.toInt()
                score >= 50 -> 0xFF7D5260.toInt()
                else -> 0xFFB3261E.toInt()
            }
            textSize = if (width >= 1080) 220f else 160f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val scoreY = cardRect.top + 340f
        canvas.drawText(scoreText, width / 2f, scoreY, scorePaint)

        val outOfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF938F99.toInt()
            textSize = 32f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("/ 100", width / 2f, scoreY + 50f, outOfPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f
            color = scorePaint.color
            alpha = 60
        }
        val ringRect = RectF(width / 2f - 180f, scoreY - 170f, width / 2f + 180f, scoreY + 90f)
        canvas.drawArc(ringRect, -90f, 360f * (score / 100f), false, ringPaint)
        ringPaint.alpha = 255
        ringPaint.strokeCap = Paint.Cap.ROUND
        canvas.drawArc(ringRect, -90f, 360f * (score / 100f), false, ringPaint)

        var statsTop = scoreY + 110f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE6E0E9.toInt()
            strokeWidth = 2f
        }
        canvas.drawLine(cardRect.left + 40f, statsTop, cardRect.right - 40f, statsTop, dividerPaint)
        statsTop += 50f

        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF49454F.toInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1D1B20.toInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val typeLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF79747E.toInt()
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(type.uppercase(), width / 2f, cardRect.bottom - 40f, typeLabelPaint)

        if (sensorStats.isEmpty()) {
            val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF938F99.toInt()
                textSize = 26f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("No sensor activity", width / 2f, statsTop + 20f, emptyPaint)
        } else {
            var y = statsTop
            val maxRows = 6
            sensorStats.entries.take(maxRows).forEach { (key, value) ->
                if (y > cardRect.bottom - 80f) return@forEach
                canvas.drawText(key, cardRect.left + 48f, y, statLabelPaint)
                canvas.drawText(value.toString(), cardRect.right - 48f, y, statValuePaint)
                y += 52f
            }
        }

        bitmap
    }
}
