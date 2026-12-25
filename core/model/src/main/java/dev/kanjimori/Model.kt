package dev.kanjimori

import kotlinx.serialization.Serializable

data class Entry(val f: List<String>) {
    init { require(f.size in listOf(11, 19, 35)) }
    val expanded get() = f.size == 11
    val level get() = if (expanded) f[8] else "N5"
    val variantCount get() = if (f.size == 35) 3 else 1
    val kinds get() = if (expanded && f[3] == "—") Kind.entries - Kind.On else Kind.entries
    val radical get() = if (expanded) f[9] else originalRadicals[glyph].orEmpty()
    val onSounds get() = kana.split('、').map { it.trim('-') }
    val focus get() = if (expanded) f[4].replace(glyph, "□") else ""
    // Extra vocabulary is stored as 表記（よみ） 한국어 뜻, separated by spaced middle dots.
    val additionalWords: List<Word> get() {
        if (!expanded || f[2].isBlank()) return emptyList()
        return f[2].split(" · ").map { example ->
            Word(
                example.substringBefore('（'),
                example.substringAfter('（').substringBefore('）'),
                example.substringAfter('）', "").trim()
            )
        }
    }
    val clue get() = if (expanded) f[6] + " · " + f[5] else ""


    // Each extension contains two word/reading/gloss triples and a bilingual cloze.
    fun word(variant: Int, on: Boolean): Word {
        if (expanded) return Word(f[4], f[5], f[6])
        val offset = if (variant == 0) (if (on) 4 else 8)
            else 19 + (variant - 1) * 8 + if (on) 0 else 3
        return Word(f[offset], f[offset + 1], f[offset + 2])
    }

    fun sentence(variant: Int, translation: Boolean = false): String {
        if (expanded) return if (translation) clue else focus
        val offset = if (variant == 0) 12 else 25 + (variant - 1) * 8
        return f[offset + if (translation) 1 else 0]
    }

    val glyph get() = f[0]
    val meaning get() = f[1]
    val hint get() = if (!expanded) f[2] else stories[glyph] ?: run {
        val image = scenes[radical] ?: "커다란 ‘$radical’ 모양 문을 열면"
        "$image ‘${f[4]}’이라고 적힌 카드가 나와요. ‘${f[6]}’ 장면을 그리고, $glyph 안에서 부수 $radical 모양을 찾아보세요."
    }
    val parts get() = if (expanded) radical else f[11]
    val kana get() = f[3].map { if (it in 'ァ'..'ヶ') it - 96 else it }.joinToString("")
    val hasKun get() = f[7] != "—"
    val readings get() = listOf(f[3]+" ("+kana+")", if (expanded || hasKun) f[7] else f[9])
    fun example(i: Int) = f[i] + "  (" + f[i+1] + ")  ·  " + f[i+2]
}

data class Word(val text: String, val reading: String, val gloss: String) {
    val label get() = "$text  ($reading)  ·  $gloss"
}

enum class Kind(val code: Int) { Meaning(0), Glyph(1), On(2), Kun(3), Tiles(4), Sentence(5) }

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
    val rootWins: Set<String> = emptySet(),
    val rootMisses: Set<String> = emptySet(),
    val bestStreak: Int = 0
)


private val originalRadicals = "休体木林森日月山川水火土金石本人口目耳手一二三四五上下中大小明六七八九十百千万円半分何年毎今時間午東西南北左右前後外入出国父母男女子友学校先生名語話聞読書見食行来車電高長白天気雨"
    .zip("人人木木木日月山巛水火土金石木人口目耳手一二一囗二一一丨大小日八一八乙十白十一冂十刀人干毋人日門十木襾十匕工口刀彳夕入凵囗父毋田女子又子木儿生口言言耳言曰見食行木車雨高長白大气雨").associate { it.first.toString() to it.second.toString() }

private val scenes = mapOf(
    "水" to "물결이 세 방울로 갈라지더니", "手" to "손으로 서랍을 당기자",
    "木" to "나뭇가지 사이에서", "人" to "한 사람이 주머니를 뒤지자",
    "心" to "두근거리는 심장 소리에 맞춰", "言" to "말풍선이 툭 터지면서",
    "口" to "네모난 입을 벌리자", "金" to "반짝이는 금고 안에서",
    "糸" to "엉킨 실타래를 풀자", "艸" to "풀잎 두 장 사이에서",
    "辵" to "구불구불한 길을 따라가자", "日" to "해가 뜨자마자",
    "貝" to "조개껍데기가 열리자", "火" to "불꽃이 튀면서",
    "土" to "흙을 한 삽 파내자", "雨" to "빗방울이 떨어질 때마다",
    "門" to "양쪽 문이 열리자", "宀" to "지붕 아래 숨은 다락에서",
    "刀" to "칼로 봉투를 조심히 열자", "足" to "발자국을 따라 걷자",
    "山" to "세 봉우리 너머에서", "目" to "눈을 깜빡이자",
    "竹" to "대나무를 둘로 쪼개자", "石" to "돌멩이를 뒤집자"
)

private val stories = mapOf(
    "無" to "무대 위에서 네 불꽃 灬이 모두 꺼졌어요. 이제 남은 빛이 하나도 없어요.",
    "丈" to "긴 막대 一에 팔을 교차시켜 길이를 재는 모습을 그려 보세요.",
    "誰" to "작은 새 隹가 말을 言 걸었어요. 놀라서 ‘누구야?’ 하고 묻는 순간이에요.",
    "貼" to "조개 貝 모양 스티커를 골라 점찍어 둔 占 자리에 붙여요.",
    "会" to "지붕처럼 생긴 人 아래 비를 피해 모인 두 사람이 처음 만나요.",
    "問" to "문 門 앞에 선 입 口이 똑똑, ‘안에 누구 있나요?’ 하고 물어요.",
    "安" to "지붕 宀 아래 편히 앉은 사람 女을 떠올려요. 집세도 싸서 마음이 놓여요.",
    "思" to "밭 田에 무엇을 심을지 마음 心속으로 생각해요.",
    "薬" to "풀 艹을 달여 아픈 몸을 편안하게 楽 해 주는 약을 만들어요.",
    "鳴" to "새 鳥가 입 口을 열자 아침을 알리는 울음이 들려요.",
    "信" to "사람 亻이 자기가 한 말 言을 지켰어요. 다음에도 믿고 맡길 수 있겠죠.",
    "好" to "아이 子가 엄마 女를 보고 반가워서 달려가요. 좋아하는 마음을 떠올려요.",
    "泣" to "가만히 서서 立 눈물을 세 방울 氵 흘리는 모습을 그려요.",
    "桜" to "나무 木 아래서 한 사람 女이 흩날리는 꽃잎 세 장을 잡아요.",
    "森" to "나무 세 그루가 모여 숲이 됐어요.",
    "忍" to "마음 心 위에 칼날 刃이 닿을까 봐 숨을 참고 꼼짝하지 않아요.",
    "憩" to "혀 舌도 마음 心도 쉬도록 말을 멈추고 스스로 自 숨을 골라요.",
    "聴" to "귀 耳를 크게 열고 상대의 마음 心까지 들어 보세요."
)
