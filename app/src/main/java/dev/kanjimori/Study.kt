package dev.kanjimori

import android.content.Context
import java.time.LocalDate
import kotlin.random.Random

data class Entry(val f: List<String>) {
    val glyph get() = f[0]
    val meaning get() = f[1]
    val hint get() = f[2]
    val parts get() = f[11]
    val kana get() = f[3].map { if (it in 'ァ'..'ヶ') it - 96 else it }.joinToString("")
    val readings get() = listOf(f[3]+" ("+kana+")", f[7])
    fun example(i: Int) = f[i] + "  (" + f[i+1] + ")  ·  " + f[i+2]
}

enum class Kind { Meaning, Glyph, On, Kun, Tiles, Sentence }
data class Item(val e: Entry, val kind: Kind) {
    val id get() = e.glyph + kind.ordinal
    val prompt get() = when(kind) {
        Kind.Meaning -> e.glyph
        Kind.Glyph -> e.meaning
        Kind.On -> e.f[4]
        Kind.Kun, Kind.Tiles -> e.f[8]
        Kind.Sentence -> e.f[12]
    }
    val answer get() = when(kind) {
        Kind.Meaning -> e.meaning
        Kind.Glyph -> e.glyph
        Kind.On -> e.f[5]
        Kind.Kun, Kind.Tiles -> e.f[9]
        Kind.Sentence -> e.f[14]
    }
    val sound get() = when(kind) {
        Kind.Sentence -> e.f[18]
        Kind.On -> e.f[5]
        else -> e.f[9]
    }
    fun choices(all: List<Entry>, seed: Int): List<String> {
        val rng = Random(seed)
        if (kind == Kind.Sentence) return e.f.subList(14,18).shuffled(rng)
        if (kind == Kind.Tiles) {
            val fillers = "むしすやかもりおこいきなはらつたんゆ".filterNot { it in answer }
            return (answer.toList() + fillers.toList().shuffled(rng).take(8-answer.length))
                .shuffled(rng).map { it.toString() }
        }
        val near = when(e.glyph) {
            "休","体" -> "休体木本"
            "林","森" -> "林森木本"
            "上","下" -> "上下中小"
            else -> ""
        }
        val pool = all.shuffled(rng).sortedByDescending { it.glyph in near }
        val others = if(kind==Kind.On && e.glyph=="休")
            listOf("きょうじつ","きゅうにち","きょじつ")
        else pool.map { Item(it,kind).answer }.distinct().filterNot { it == answer }
        return (others.take(3)+answer).shuffled(rng)
    }
    fun explain(selected: String, all: List<Entry>): String {
        val detail = when(kind) {
            Kind.Meaning,Kind.Glyph -> e.hint
            Kind.On -> e.example(4)
            Kind.Kun,Kind.Tiles -> e.example(8)
            Kind.Sentence -> prompt.replace("（　）",answer)+"\n"+e.f[13]
        }
        if (selected == answer || kind !in listOf(Kind.Meaning, Kind.Glyph)) return detail
        val other = all.find { Item(it,kind).answer == selected } ?: return detail
        return other.glyph+"  "+other.meaning+"   /   "+e.glyph+"  "+e.meaning+"\n"+detail
    }
}

fun course(group: List<Entry>, round: Int): List<Item> {
    val out = mutableListOf<Item>()
    val mix = listOf(Kind.Meaning,Kind.Glyph,Kind.On,Kind.Tiles,Kind.Kun)
    for(i in group.indices) out += Item(group[i],mix[(i+round)%5])
    out += Item(group[round%group.size], Kind.Sentence)
    if (group.size >= 4) {
        val first = group[0]
        out.add(2, Item(first, if (out[0].kind == Kind.On) Kind.Kun else Kind.On))
        out.add(4, Item(first, if (out[0].kind == Kind.Tiles) Kind.Glyph else Kind.Tiles))
    }
    return out.distinct()
}

class Study(context: Context) {
    private val prefs = context.getSharedPreferences("quiz-v1",Context.MODE_PRIVATE)
    val entries = context.resources.openRawResource(R.raw.lessons).bufferedReader().useLines { lines ->
        lines.filter { it.isNotBlank() }.map { Entry(it.split('|')) }.toList()
    }
    val groups = entries.take(25).chunked(5) + listOf(entries.drop(25))
    val bank = entries.flatMap { e -> Kind.entries.map { Item(e,it) } }.associateBy { it.id }
    fun count(k: String) = prefs.getInt(k,0)
    fun value(k: String) = prefs.getString(k,"").orEmpty()
    fun missed() = bank.values.filter { prefs.getBoolean("miss"+it.id,false) }
    fun due(day: Long) = bank.values.filter { prefs.getLong("due"+it.id,Long.MAX_VALUE) <= day }
    fun viewed(e: Entry, day: Long) = prefs.getLong("view"+e.glyph,-1)==day
    fun visit(e: Entry) { prefs.edit().putLong("view"+e.glyph,LocalDate.now().toEpochDay()).apply() }
    fun begin(items: List<Item>, group: Int) {
        prefs.edit().putString("queue",items.joinToString(","){it.id}).putInt("group",group)
            .putInt("seed",Random.nextInt()).putString("answers","").putString("tiles","").apply()
    }
    fun tiles(v: String) { prefs.edit().putString("tiles",v).apply() }
    fun answers() = value("answers").split(",").filter { it.isNotEmpty() }
    fun session() = value("queue").split(",").mapNotNull { bank[it] }
    fun submit(q: Item, choice: String, position: Int) {
        if(position != answers().size || session().getOrNull(position) != q) return
        val day = LocalDate.now().toEpochDay()
        val ok = q.answer == choice
        val state = Review(count("level"+q.id),prefs.getLong("due"+q.id,0))
        val next = if(!ok || state.ready(day)) state.grade(day,ok) else state
        prefs.edit().apply {
            putString("answers",(answers()+choice).joinToString(","))
            putBoolean("miss"+q.id,!ok)
            putInt("level"+q.id,next.level)
            putLong("due"+q.id,next.due)
            putString("tiles","")
            putLong("view"+q.e.glyph,day)
            for(k in listOf("day"+day,"type"+q.kind.ordinal)) {
                putInt(k,count(k)+1)
                if(ok) putInt("ok"+k,count("ok"+k)+1)
            }
            if(position+1 == session().size && count("group")>=0) {
                val k="round"+count("group")
                putInt(k,count(k)+1)
            }
        }.apply()
    }
}
