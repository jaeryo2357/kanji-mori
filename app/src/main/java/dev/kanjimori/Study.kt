package dev.kanjimori

import android.content.Context
import java.time.LocalDate

data class Entry(val fields: List<String>) {
    val glyph get() = fields[0]
    val meaning get() = fields[1]
    val hint get() = fields[2]
    val cards get() = (0..2).map { Card(this, it) }
}

data class Card(val entry: Entry, val kind: Int) {
    private val offset get() = 3 + (kind - 1) * 4
    val key get() = entry.glyph + kind
    val reading get() = entry.fields[offset]
    val prompt get() = if (kind == 0) entry.glyph else entry.fields[offset + 1]
    val answer get() = if (kind == 0) entry.meaning else entry.fields[offset + 2]
    val gloss get() = entry.fields[offset + 3]
}

class Study(context: Context) {
    private val store = context.getSharedPreferences("study-v1", Context.MODE_PRIVATE)
    val entries = context.resources.openRawResource(R.raw.lessons).bufferedReader().useLines { lines ->
        lines.map { Entry(it.split('|')) }.toList()
    }
    fun state(c: Card) = Review(store.getInt(c.key, 0), store.getLong("due" + c.key, 0))
    fun seen(e: Entry) = store.contains(e.glyph)
    fun learned(e: Entry) = e.cards.all { state(it).level >= 3 }
    fun due(day: Long) = entries.filter(::seen).flatMap { it.cards }
        .filter { state(it).ready(day) }.sortedBy { state(it).due }
    fun fresh(day: Long): List<Entry> {
        val used = entries.count { store.getLong(it.glyph, -1L) == day }
        return entries.filterNot(::seen).take((5 - used).coerceAtLeast(0))
    }
    fun grade(card: Card, correct: Boolean) {
        val day = LocalDate.now().toEpochDay()
        val next = state(card).grade(day, correct)
        store.edit().apply {
            if (!seen(card.entry)) putLong(card.entry.glyph, day)
            putInt(card.key, next.level)
            putLong("due" + card.key, next.due)
        }.apply()
    }
}
