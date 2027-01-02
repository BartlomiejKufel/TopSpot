package pl.pum.topspot.ui.qr

import android.graphics.Bitmap
import androidx.compose.ui.graphics.toArgb
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject
import pl.pum.topspot.data.local.entity.SpotEntity
import pl.pum.topspot.data.model.GradeConverter
import pl.pum.topspot.data.model.SpotCategory
import pl.pum.topspot.ui.theme.CardWhite
import pl.pum.topspot.ui.theme.InkText

/**
 * Serializacja, walidacja i generowanie kodu QR dla metadanych punktu TopSpot (bez zdjęć).
 */
object SpotQrCodec {

    private const val TYPE_TAG = "topspot"
    private const val FORMAT_VERSION = 1
    private const val MAX_NOTE_LENGTH = 250

    fun encodeSpot(spot: SpotEntity): String {
        val json = JSONObject().apply {
            put("t", TYPE_TAG)
            put("v", FORMAT_VERSION)
            put("n", spot.name.trim())
            put("c", if (spot.category == SpotCategory.BOULDER) "B" else "R")
            put("lat", spot.latitude)
            put("lng", spot.longitude)
            put("gv", spot.gradeV)
            put("gf", spot.gradeFr)
            put("l", spot.gradeLevel)
            put("note", spot.notes.trim().take(MAX_NOTE_LENGTH))
        }
        return json.toString()
    }

    fun decodeToSpot(rawText: String, userId: Long): SpotEntity? {
        return try {
            val json = JSONObject(rawText)
            if (json.optString("t") != TYPE_TAG) return null
            if (json.optInt("v", -1) != FORMAT_VERSION) return null

            val name = json.optString("n").trim()
            if (name.isEmpty()) return null

            val category = when (json.optString("c")) {
                "B" -> SpotCategory.BOULDER
                "R" -> SpotCategory.ROPE
                else -> return null
            }

            val lat = json.optDouble("lat", Double.NaN)
            val lng = json.optDouble("lng", Double.NaN)
            if (lat.isNaN() || lng.isNaN() || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
                return null
            }

            val rawGradeV = json.optString("gv").trim()
            val rawGradeFr = json.optString("gf").trim()

            val (gradeV, gradeFr, gradeLevel) = when {
                GradeConverter.entryForVScale(rawGradeV) != null -> {
                    val entry = GradeConverter.entryForVScale(rawGradeV)!!
                    val validatedFr = if (GradeConverter.isValidFrench(rawGradeFr, category)) {
                        rawGradeFr
                    } else {
                        GradeConverter.vToDefaultFrench(entry.vScale, category)
                    }
                    Triple(entry.vScale, validatedFr, entry.level)
                }
                GradeConverter.isValidFrench(rawGradeFr, category) -> {
                    val (mappedV, mappedLevel) = GradeConverter.frenchToV(rawGradeFr, category)
                    Triple(mappedV, rawGradeFr, mappedLevel)
                }
                else -> {
                    val fallback = GradeConverter.entryForLevel(json.optInt("l", 0))
                    val fallbackFr = GradeConverter.vToDefaultFrench(fallback.vScale, category)
                    Triple(fallback.vScale, fallbackFr, fallback.level)
                }
            }

            val note = json.optString("note", "").trim().take(MAX_NOTE_LENGTH)
            val now = System.currentTimeMillis()

            SpotEntity(
                userId = userId,
                name = name,
                category = category,
                latitude = lat,
                longitude = lng,
                gradeV = gradeV,
                gradeFr = gradeFr,
                gradeLevel = gradeLevel,
                notes = note,
                attempts = 0,
                tops = 0,
                isFavorite = false,
                createdAt = now,
                updatedAt = now
            )
        } catch (_: Exception) {
            null
        }
    }

    fun generateQrBitmap(content: String, sizePx: Int = 720): Bitmap {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val darkColor = InkText.toArgb()
        val lightColor = CardWhite.toArgb()

        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
            }
        }
        return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }
}
