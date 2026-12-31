package pl.pum.topspot.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.toArgb
import pl.pum.topspot.ui.theme.PineGreen
import pl.pum.topspot.ui.theme.Terracotta

/**
 * Rysuje piny mapy osmdroid z etykietą wyceny.
 * - Zielony - zaliczony punkt
 * - Terakota - niezaliczony punkt
 */
object MapMarkerFactory {

    fun createGradePin(
        context: Context,
        gradeLabel: String,
        isTopped: Boolean
    ): Drawable {
        val density = context.resources.displayMetrics.density
        val textSizePx = 13f * density
        val horizontalPadding = 10f * density
        val pillHeight = 26f * density
        val pointerHeight = 7f * density
        val pointerHalfWidth = 6f * density
        val strokeWidth = 2f * density

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = textSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val textWidth = textPaint.measureText(gradeLabel)
        val pillWidth = maxOf(40f * density, textWidth + horizontalPadding * 2f)
        val totalWidth = (pillWidth + strokeWidth * 2f).toInt()
        val totalHeight = (pillHeight + pointerHeight + strokeWidth * 2f).toInt()

        val bitmap = Bitmap.createBitmap(totalWidth, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val pillRect = RectF(
            strokeWidth,
            strokeWidth,
            strokeWidth + pillWidth,
            strokeWidth + pillHeight
        )
        val cornerRadius = pillHeight / 2f
        val centerX = pillRect.centerX()

        val fillColor = if (isTopped) PineGreen.toArgb() else Terracotta.toArgb()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
        }

        val pointerPath = Path().apply {
            moveTo(centerX - pointerHalfWidth, pillRect.bottom - 1f * density)
            lineTo(centerX, pillRect.bottom + pointerHeight)
            lineTo(centerX + pointerHalfWidth, pillRect.bottom - 1f * density)
            close()
        }

        // Obrys biały (dla czytelności na mapie topograficznej)
        canvas.drawRoundRect(pillRect, cornerRadius, cornerRadius, borderPaint)
        canvas.drawPath(pointerPath, borderPaint)

        // Wypełnienie pina
        canvas.drawRoundRect(pillRect, cornerRadius, cornerRadius, fillPaint)
        canvas.drawPath(pointerPath, fillPaint)

        // Tekst wyceny
        val fontMetrics = textPaint.fontMetrics
        val baseline = pillRect.centerY() - (fontMetrics.ascent + fontMetrics.descent) / 2f
        canvas.drawText(gradeLabel, centerX, baseline, textPaint)

        return BitmapDrawable(context.resources, bitmap)
    }
}
