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
    val origin get() = origins[glyph]
    val mnemonic get() = if (!expanded) f[2].takeIf { it.isNotBlank() } else stories[glyph]
    val hint get() = origin?.let { "유래 · " + it.description }
        ?: mnemonic?.let { "창작 암기법 · $it" } ?: word(0, false).label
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

data class KanjiOrigin(val kind: String, val reference: String, val related: String, val description: String) {
    private val fromJapan get() = reference.first().isDigit()
    val source get() = if (fromJapan) "한자피디아" else "홍콩중문대 한자사전"
    val url get() = when {
        fromJapan -> "https://www.kanjipedia.jp/kanji/$reference"
        reference == "自" -> "https://humanum.arts.cuhk.edu.hk/Lexis/lexi-mf/oraclePiece.php?piece=自"
        else -> "https://humanum.arts.cuhk.edu.hk/Lexis/lexi-mf/search.php?word=$reference"
    }
}

// Glyph | interpretation | CUHK headword or Kanjipedia entry ID | related glyphs | Korean summary
val origins: Map<String, KanjiOrigin> by lazy {
    """
休|회의|休|人木|사람이 나무 그늘에서 쉬는 모습이에요. 왼쪽 亻은 사람, 오른쪽 木은 나무예요.
体|형성|體||옛 글자 體에서 뼈를 뜻하는 骨은 몸과 관련된 뜻을, 豊은 소리를 맡았어요.
木|상형|木|本林森|한가운데 긴 줄기를 따라 위로는 가지가, 아래로는 뿌리가 뻗은 나무를 그렸어요.
林|회의|林|木森|나무 두 그루를 나란히 그려 나무가 모여 자라는 숲을 나타냈어요.
森|회의|森|木林|나무를 세 그루 그렸어요. 여기서 셋은 수가 많다는 표시로, 나무가 빽빽한 숲을 뜻해요.
日|상형|日|月明|해의 둥근 윤곽을 그렸어요. 옛 글자에는 그 안에 점이나 짧은 선이 보여요.
月|상형|月|日明|밤하늘에 한쪽이 이지러져 보이는 달을 그렸어요.
山|상형|山||가운데 높은 봉우리와 양옆의 봉우리가 아래에서 이어져 있어요.
川|상형|川|水|물이 흐르는 강을 그렸어요. 가운데 물줄기가 차츰 한 줄로 단순해졌어요.
水|상형|0003723800|川雨|가운데 흐르는 물줄기와 양옆의 물살을 그렸어요.
火|상형|火||타오르는 불꽃 한 덩어리를 그렸어요. 위로 솟은 부분이 불길이에요.
土|상형|土||땅 위에 흙을 쌓아 올린 모습을 그렸어요. 흙더미에서 땅이라는 뜻으로 넓어졌어요.
金|뜻의 변화|金||처음에는 구리를 가리켰어요. 나중에 금속 전체를 뜻하게 됐고, 그중 금을 따로 가리키기도 했어요.
石|옛 글자|石||갑골문에서 꺾인 부분을 돌로 만든 악기인 경쇠의 모습으로 보는 풀이가 있어요.
本|지사|本|木林|나무 木의 아래쪽에 짧은 선을 그어 뿌리가 있는 곳을 짚었어요. 뿌리에서 ‘근본’이라는 뜻이 나왔어요.
人|상형|人|大休|옆에서 본 사람이 팔을 아래로 늘어뜨리고 서 있는 모습이에요.
口|상형|口||입을 벌렸을 때 보이는 입구의 윤곽을 그렸어요.
目|상형|目||눈의 윤곽 안에 눈동자를 그렸어요. 옛 글자는 실제 눈처럼 가로로 누운 모양도 있어요.
耳|상형|耳||옆에서 보이는 귀의 바깥 테두리와 안쪽 굴곡을 본떴어요.
手|상형|手||손목에서 손가락 다섯 개가 뻗어 있는 손을 그렸어요.
一|지사|0000209400||가로선 하나로 수량 하나를 표시했어요.
二|지사|0005418000||선 하나가 하나예요. 가로선을 두 줄 그어 둘을 나타냈어요.
三|지사|三||가로선을 세 줄 쌓아 셋을 표시했어요.
四|옛 글자|四||넷을 가로선 네 줄로 쓰던 때도 있었어요. 지금의 四와 모양이 달라요.
五|옛 글자|五||옛 글자에는 두 획이 엇갈린 모양이 보여요. 일찍부터 숫자 다섯을 적는 데 쓰였어요.
上|지사|上|下|긴 선을 기준으로 그 위에 짧은 선을 그어 ‘위’를 가리켰어요.
下|지사|0000609800|上|긴 기준선 아래에 짧은 선을 두었어요. 上과 짧은 선의 위치가 반대예요.
中|지사|0004721700||테두리 안을 긴 선으로 꿰뚫어 안쪽과 한가운데를 표시했어요.
大|상형|0004474400|人小|사람이 정면을 보고 두 팔과 두 다리를 벌린 모습이에요.
小|지사|0003331300|大|작은 점 세 개를 나란히 놓아 작다는 뜻을 나타냈어요.
明|여러 설|明|日月|해 日이 떠오를 때 달 月도 아직 보이는 새벽으로 풀이하는 설이 있어요. 창과 달을 그린 옛 글자도 있어요.
六|옛 글자|六||갑골문에서 이미 숫자 여섯을 적었어요. 처음에 어떤 모습을 그렸는지는 여러 설이 있어요.
七|옛 글자|0002916700||초기에는 두 선이 교차하는 모양이었어요. 이 글자를 숫자 일곱을 적는 데 썼어요.
八|지사|0005677700|分半|두 획이 양쪽으로 갈라져요. 나뉘는 모습을 나타낸 글자를 숫자 여덟을 적는 데도 썼어요.
九|옛 글자|九||옛 글자에는 구부러진 모양이 보여요. 일찍부터 숫자 아홉을 적는 데 쓰였어요.
十|여러 설|0003160000||바늘 모양을 본뜬 글자를 빌려 숫자 열을 적었다고 보는 풀이가 있어요.
百|옛 글자|百||백을 적는 데 白을 빌려 쓰고 그 위에 一을 더했어요. ‘일백’을 한 글자에 담은 셈이에요.
千|옛 글자|千||소리를 빌려 천을 나타낸 人에 一을 더해서 ‘일천’을 한 글자에 적었어요.
万|가차|萬||옛 글자 萬은 전갈을 그린 모습이에요. 이 글자를 빌려 숫자 만을 적었어요.
円|형성|圓||옛 글자 圓에서 바깥 테두리 囗는 둘레를, 안쪽 員은 소리를 나타냈어요. 처음 뜻은 ‘둥글다’예요.
半|회의|半||소 牛를 둘로 가르는 모습으로 보는 풀이가 있어요. 둘로 나누면 한쪽이 절반이에요.
分|회의|分|八半|위쪽 八은 양쪽으로 갈라지는 모양이에요. 아래의 칼 刀로 물건을 두 쪽으로 나누는 모습이에요.
何|가차|何||사람이 어깨에 도구를 멘 모습이었어요. ‘짊어지다’를 뜻하던 글자를 ‘무엇’이라는 물음말에 빌려 썼어요.
年|회의|年||사람이 익은 곡식을 등에 진 모습이에요. 한 해에 한 번 거두는 수확에서 한 해를 뜻하게 됐다고 봐요.
毎|옛 글자|每||옛 글자 每는 머리에 비녀를 꽂은 여성을 그린 모습으로 풀이해요. 이후 ‘매번’이라는 뜻으로도 쓰였어요.
今|여러 설|今||옛 모양을 입을 다문 모습으로 보기도 하고, 신음하는 모습으로 보기도 해요. 지금은 ‘이제’를 뜻해요.
時|형성|時||옛 글자 아래쪽의 해 日은 날과 시간을 뜻하고, 위쪽의 之는 소리를 나타냈어요.
間|옛 글자|0001083500||문짝 사이로 빛이 비치는 틈을 그렸다는 풀이예요. 문 안에 달 月을 쓴 閒도 있어요.
午|상형|午||쌀을 찧는 나무 공이를 그렸어요. 나중에 한낮을 가리키는 午로 쓰였어요.
東|가차|東||옛 모습은 양쪽 끝을 묶은 자루로 풀이해요. 이 글자를 빌려 방향인 동쪽을 적었어요.
西|가차|西||새 둥지를 본뜬 모양으로 보는 설이 있어요. 나중에 서쪽을 적는 데 빌려 썼어요.
南|가차|南||옛 모양은 종처럼 생긴 악기로 풀이해요. 이 글자를 빌려 남쪽을 적었어요.
北|회의|北||두 사람이 서로 등을 맞댄 모습이에요. ‘등’과 관련된 이 글자가 북쪽도 가리키게 됐어요.
左|옛 글자|0002452500|右|왼손을 본뜬 글자에 나중에 工가 더해졌어요.
右|옛 글자|0000308000|左|口와 又를 합친 글자예요. 말로 누군가를 돕는다는 뜻으로 풀이하기도 해요.
前|옛 글자|前||청동기에 새긴 글자를 신발을 신고 앞으로 나아가는 모습으로 풀이해요.
後|옛 글자|0002095500||길과 발을 나타내는 부분이 있어요. 걸음이 늦어 뒤처지는 모습으로 풀이해요.
外|회의|0000841200||보통 낮에 치던 점 卜을 저녁 夕에 치는 일에서, 평소 범위를 벗어난 ‘밖’을 떠올렸다는 풀이예요.
入|지사|入||뾰족한 끝으로 안에 들어가는 방향을 가리킨 표시로 풀이해요.
出|회의|出||발 모양이 움푹 팬 곳 밖으로 나오는 모습을 그렸어요.
国|형성|國||옛 글자 國에서 바깥 테두리 囗는 나라의 경계를 나타내고, 안의 或은 소리를 맡았어요.
父|옛 글자|父||손에 돌도끼를 든 모습이에요. 옛 글에서 아버지를 가리키는 데 쓰였어요.
母|지사|母|女子|女에 점 두 개를 더해 아이에게 젖을 먹이는 어머니를 나타냈어요.
男|회의|男||밭 田에서 농기구 力로 땅을 가는 모습이에요. 옛 농경 사회에서 이 글자로 남자를 가리켰어요.
女|상형|0003308600|母子|두 손을 모으고 무릎을 꿇어 앉은 여성을 옆에서 그린 모습이에요.
子|상형|子|母女|머리가 크고 팔을 벌린 어린아이를 그렸어요. 다리까지 그린 옛 모양도 있어요.
友|회의|友||손 두 개가 나란히 있는 모습이에요. 서로 돕는 친구를 나타낸다고 풀이해요.
学|회의|學||옛 글자 學에는 두 손과 아이가 보여요. 아이에게 막대를 놓아 수를 세는 법을 가르치는 장면으로 풀이해요.
校|형성|校||나무 木은 재료를, 交는 소리를 나타냈어요. 처음에는 나무로 만든 형틀을 가리켰어요.
先|회의|先||사람 위에 발 모양을 놓았어요. 줄에서 다른 사람보다 앞서 가는 모습을 나타내요.
生|회의|生||땅 위로 새싹이 돋아나는 모습이에요. 싹이 자라듯 태어나고 자란다는 뜻이에요.
名|회의|名||어두운 저녁 夕에는 얼굴이 잘 안 보여요. 입 口으로 이름을 말해 자신을 알렸다는 옛 풀이예요.
語|형성|語||왼쪽 言은 말과 관련된 뜻을, 오른쪽 吾는 옛 발음을 나타냈어요.
話|형성|話||왼쪽 言은 말이라는 뜻을 맡았어요. 오른쪽은 옛 글자에서 소리를 알려 주는 부분이었어요.
聞|옛 글자|聞||갑골문에는 사람이 귀를 크게 세워 듣는 모습이 보여요. 이후 귀 耳에 소리를 나타내는 부분이 더해졌어요.
読|형성|讀||옛 글자 讀에서 言은 말과 관련된 뜻을, 賣는 소리를 맡았어요. 글을 소리 내어 읽는다는 뜻이에요.
書|형성|書||손에 붓을 쥔 모습인 聿이 ‘쓰다’라는 뜻을 맡았어요. 청동기 글자에는 소리를 맡은 者도 보여요.
見|회의|見||무릎을 꿇은 사람의 눈 目을 크게 그렸어요. 눈으로 본다는 동작을 강조한 거예요.
食|옛 글자|食||음식이 담긴 그릇 위로 입을 가까이 댄 모습이에요. 음식을 먹는 장면을 그렸어요.
行|상형|行||네 방향으로 뻗은 사거리였어요. 길을 뜻하다가 그 위를 걸어간다는 뜻으로 넓어졌어요.
来|가차|來||옛 글자 來는 이삭이 달린 밀을 그렸어요. 이 글자를 빌려 ‘오다’를 적었어요.
車|상형|車||수레의 바퀴와 바퀴를 잇는 축, 짐을 싣는 부분을 그렸어요.
電|옛 글자|0005093700|雨|비 雨 아래 번개를 나타내는 모양이 있어요. 번개에서 전기라는 뜻으로 넓어졌어요.
高|상형|高||높이 솟은 건물을 그렸어요. 지붕 아래로 층이 나뉘어 보여요.
長|상형|0004783800||머리카락을 길게 늘어뜨린 사람의 모습으로 풀이해요.
白|여러 설|白||옛 모양을 엄지손가락으로 보고, 흰색을 적는 데 빌려 썼다고 보는 설이 있어요.
天|옛 글자|0005033300||정면을 보고 선 사람의 머리 부분을 크게 그렸어요. 머리 위의 하늘을 뜻하게 됐어요.
気|뜻의 변화|氣||옛 글자 氣는 남에게 보내는 양식을 가리키기도 했어요. 이후 공기와 기운을 뜻하는 글자로 쓰였어요.
雨|상형|0000315200|水電|하늘에서 빗방울이 떨어지는 모습을 그렸어요. 안쪽 점들이 빗방울이에요.
無|가차|無||양손에 장식을 들고 춤추는 사람이었어요. ‘없다’를 적는 데 이 글자를 빌려 쓰면서 춤은 舞로 구별하게 됐어요.
丈|옛 글자|丈||옛 사전 《설문해자》는 손으로 十을 쥔 모습으로 풀이해요. 길이를 재는 단위였어요.
誰|형성|誰||왼쪽 言은 말과 관련된 뜻을, 오른쪽 隹는 소리를 나타냈어요. 사람을 묻는 ‘누구’로 쓰여요.
貼|형성|貼||조개 貝가 재물과 관련된 뜻을, 占이 소리를 맡았어요. 처음에는 물건을 맡기고 돈을 빌리는 일을 가리켰어요.
自|상형|自|鼻息|정면에서 본 사람의 코를 그렸어요. 갑골문에는 ‘코’와 ‘자신’ 두 뜻이 모두 나와요. 자기를 가리킬 때 코를 짚어서 두 뜻이 이어졌다는 설이 있어요.
鼻|형성|鼻|自息|위쪽 自가 원래 뜻인 ‘코’를, 아래쪽 畀가 소리를 맡았어요. 코를 뜻하던 自의 흔적이 그대로 남아 있어요.
息|옛 글자|息|自鼻|처음에는 코 自 아래에 점을 찍어 내쉬는 숨을 그렸어요. 나중에는 점 대신 心을 쓴 모양이 나타나요.
""".trim().lines().associate { line ->
        val (glyph, kind, reference, related, description) = line.split('|')
        glyph to KanjiOrigin(kind, reference, related, description)
    }
}

private val stories = mapOf(
    "自" to "손끝으로 내 코를 가리키며 ‘나?’ 하고 되물어 보세요.",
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
