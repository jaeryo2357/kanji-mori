package dev.kanjimori

import kotlinx.serialization.Serializable

data class Entry(val f: List<String>) {
    init { require(f.size == 19 || f.size == 35) }
    val variantCount get() = 1 + (f.size - 19) / 8

    // Each extension contains two word/reading/gloss triples and a bilingual cloze.
    fun word(variant: Int, on: Boolean): Word {
        val offset = if (variant == 0) (if (on) 4 else 8)
            else 19 + (variant - 1) * 8 + if (on) 0 else 3
        return Word(f[offset], f[offset + 1], f[offset + 2])
    }

    fun sentence(variant: Int, translation: Boolean = false): String {
        val offset = if (variant == 0) 12 else 25 + (variant - 1) * 8
        return f[offset + if (translation) 1 else 0]
    }

    val glyph get() = f[0]
    val meaning get() = f[1]
    val hint get() = f[2]
    val parts get() = f[11]
    val kana get() = f[3].map { if (it in 'ァ'..'ヶ') it - 96 else it }.joinToString("")
    val hasKun get() = f[7] != "—"
    val readings get() = listOf(f[3]+" ("+kana+")", if (hasKun) f[7] else f[9])
    fun example(i: Int) = f[i] + "  (" + f[i+1] + ")  ·  " + f[i+2]
}

data class Word(val text: String, val reading: String, val gloss: String) {
    val label get() = "$text  ($reading)  ·  $gloss"
}

enum class Kind(val code: Int) { Meaning(0), Glyph(1), On(2), Kun(3), Tiles(4), Sentence(5), Recall(6) }

@Serializable
data class Review(
    val level: Int = 0,
    val due: Long = 0,
    val missed: Boolean = false,
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val lastDay: Long? = null
)

@Serializable
data class Score(val total: Int = 0, val correct: Int = 0) {
    fun add(ok: Boolean) = Score(total + 1, correct + if (ok) 1 else 0)
}

@Serializable
data class Marathon(
    val total: Int = 0,
    val hits: Int = 0,
    val streak: Int = 0,
    val best: Int = 0,
    val retries: Map<String, Int> = emptyMap(),
    val ended: Boolean = false
)

@Serializable
data class Session(
    val ids: List<String> = emptyList(),
    val answers: List<String> = emptyList(),
    val group: Int = -1,
    val seed: Int = 0,
    val tiles: String = "",
    val marathon: Marathon? = null
)

@Serializable
data class Progress(
    val session: Session = Session(),
    val reviews: Map<String, Review> = emptyMap(),
    val visits: Map<String, Long> = emptyMap(),
    val daily: Map<Long, Score> = emptyMap(),
    val types: Map<Int, Score> = emptyMap(),
    val rounds: Map<Int, Int> = emptyMap(),
    val scores: Map<String, Score> = emptyMap(),
    val previous: Map<Int, List<String>> = emptyMap(),
    val variants: Map<String, Int> = emptyMap(),
    val bestStreak: Int = 0
)
