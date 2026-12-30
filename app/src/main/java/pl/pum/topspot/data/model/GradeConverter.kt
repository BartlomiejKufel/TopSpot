package pl.pum.topspot.data.model

import pl.pum.topspot.data.local.entity.SpotEntity

data class GradeEntry(
    val level: Int,
    val vScale: String,
    val defaultBoulderFr: String,
    val extraBoulderFr: List<String> = emptyList(),
    val defaultRopeFr: String,
    val extraRopeFr: List<String> = emptyList()
)

/**
 * Pełna tabela przeliczeniowa V-scale <-> skala francuska (Font/Fb dla boulderów,
 * francuska linowa dla dróg z liną), zgodna z plikiem `skala v - francuska.csv`
 * oraz ustaleniami z ZALOZENIA.md.
 */
object GradeConverter {

    val MIN_LEVEL = 0
    val MAX_LEVEL = 19

    val entries: List<GradeEntry> = listOf(
        GradeEntry(0, "VB", "4", listOf("3"), "4a", listOf("4b", "4c", "5a")),
        GradeEntry(1, "V0", "5A", listOf("4c"), "5b", listOf("5c")),
        GradeEntry(2, "V1", "5B", emptyList(), "6a"),
        GradeEntry(3, "V2", "5C", emptyList(), "6a+"),
        GradeEntry(4, "V3", "6A", listOf("6A+"), "6b", listOf("6b+")),
        GradeEntry(5, "V4", "6B", listOf("6B+"), "6c", listOf("6c+")),
        GradeEntry(6, "V5", "6C", listOf("6C+"), "7a", listOf("7a+")),
        GradeEntry(7, "V6", "7A", emptyList(), "7b"),
        GradeEntry(8, "V7", "7A+", emptyList(), "7c", listOf("7b+")),
        GradeEntry(9, "V8", "7B", listOf("7B+"), "7c+"),
        GradeEntry(10, "V9", "7C", emptyList(), "8a"),
        GradeEntry(11, "V10", "7C+", emptyList(), "8a+"),
        GradeEntry(12, "V11", "8A", emptyList(), "8b"),
        GradeEntry(13, "V12", "8A+", emptyList(), "8b+"),
        GradeEntry(14, "V13", "8B", emptyList(), "8c"),
        GradeEntry(15, "V14", "8B+", emptyList(), "8c+"),
        GradeEntry(16, "V15", "8C", emptyList(), "9a"),
        GradeEntry(17, "V16", "8C+", emptyList(), "9a+"),
        GradeEntry(18, "V17", "9A", emptyList(), "9b", listOf("9b+")),
        GradeEntry(19, "V18", "9A+", emptyList(), "9c")
    )

    val vScaleOptions: List<String> = entries.map { it.vScale }

    fun entryForLevel(level: Int): GradeEntry =
        entries.firstOrNull { it.level == level.coerceIn(MIN_LEVEL, MAX_LEVEL) } ?: entries.first()

    fun entryForVScale(gradeV: String): GradeEntry? =
        entries.firstOrNull { it.vScale.equals(gradeV.trim(), ignoreCase = true) }

    /**
     * Zwraca domyślną wycenę francuską (bez plusa w przypadkach granicznych) dla danej V-scale.
     */
    fun vToDefaultFrench(gradeV: String, category: SpotCategory): String {
        val entry = entryForVScale(gradeV) ?: entries.first()
        return if (category == SpotCategory.BOULDER) entry.defaultBoulderFr else entry.defaultRopeFr
    }

    /**
     * Zwraca poziom (0..19) dla wyceny V-scale.
     */
    fun levelForVScale(gradeV: String): Int =
        entryForVScale(gradeV)?.level ?: MIN_LEVEL

    /**
     * Pełna lista opcji w skali francuskiej dla podanej kategorii (posortowana od najłatwiejszej).
     */
    fun frenchOptions(category: SpotCategory): List<String> {
        return entries.flatMap { entry ->
            when (category) {
                SpotCategory.BOULDER -> {
                    when (entry.level) {
                        0 -> listOf("3", "4")
                        1 -> listOf("4c", "5A")
                        else -> listOf(entry.defaultBoulderFr) + entry.extraBoulderFr
                    }
                }
                SpotCategory.ROPE -> {
                    when (entry.level) {
                        8 -> listOf("7b+", "7c")
                        else -> listOf(entry.defaultRopeFr) + entry.extraRopeFr
                    }
                }
            }
        }
    }

    /**
     * Mapuje dowolną wycenę francuską z CSV (również z `+`) na odpowiadającą parę `(gradeV, level)`.
     */
    fun frenchToV(gradeFr: String, category: SpotCategory): Pair<String, Int> {
        val trimmed = gradeFr.trim()
        val match = entries.firstOrNull { entry ->
            if (category == SpotCategory.BOULDER) {
                entry.defaultBoulderFr.equals(trimmed, ignoreCase = true) ||
                    entry.extraBoulderFr.any { it.equals(trimmed, ignoreCase = true) }
            } else {
                entry.defaultRopeFr.equals(trimmed, ignoreCase = true) ||
                    entry.extraRopeFr.any { it.equals(trimmed, ignoreCase = true) }
            }
        }
        return if (match != null) {
            match.vScale to match.level
        } else {
            val fallback = entries.first()
            fallback.vScale to fallback.level
        }
    }

    fun isValidFrench(gradeFr: String, category: SpotCategory): Boolean {
        val trimmed = gradeFr.trim()
        return frenchOptions(category).any { it.equals(trimmed, ignoreCase = true) }
    }

    /**
     * Etykieta wyceny do wyświetlenia w UI zgodnie z preferowaną skalą użytkownika.
     */
    fun displayGrade(spot: SpotEntity, scale: GradeScale): String =
        if (scale == GradeScale.V_SCALE) spot.gradeV else spot.gradeFr

    fun displayGradeForLevel(level: Int, scale: GradeScale): String {
        val entry = entryForLevel(level)
        return if (scale == GradeScale.V_SCALE) entry.vScale else entry.defaultBoulderFr
    }

    /**
     * Podpowiedź `Odpowiednik: ...` na formularzu dodawania/edycji punktu.
     */
    fun displayAlternativeGrade(gradeV: String, gradeFr: String, currentScale: GradeScale): String =
        if (currentScale == GradeScale.V_SCALE) gradeFr else gradeV
}
