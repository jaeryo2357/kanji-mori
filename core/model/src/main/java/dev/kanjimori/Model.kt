package dev.kanjimori

import kotlinx.serialization.Serializable

data class Entry(val f: List<String>) {
    init { require(f.size == 19) }
    val glyph get() = f[0]
    val meaning get() = f[1]
    val hint get() = f[2]
    val parts get() = f[11]
    val kana get() = f[3].map { if (it in 'ァ'..'ヶ') it - 96 else it }.joinToString("")
    val hasKun get() = f[7] != "—"
    val readings get() = listOf(f[3]+" ("+kana+")", if (hasKun) f[7] else f[9])
    fun example(i: Int) = f[i] + "  (" + f[i+1] + ")  ·  " + f[i+2]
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
data class Session(
    val ids: List<String> = emptyList(),
    val answers: List<String> = emptyList(),
    val group: Int = -1,
    val seed: Int = 0,
    val tiles: String = ""
)

@Serializable
data class Progress(
    val session: Session = Session(),
    val reviews: Map<String, Review> = emptyMap(),
    val visits: Map<String, Long> = emptyMap(),
    val daily: Map<Long, Score> = emptyMap(),
    val types: Map<Int, Score> = emptyMap(),
    val rounds: Map<Int, Int> = emptyMap()
)
