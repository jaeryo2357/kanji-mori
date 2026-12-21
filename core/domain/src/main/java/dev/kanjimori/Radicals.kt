package dev.kanjimori

import kotlin.random.Random

data class RootGuide(val key: String, val forms: String, val title: String, val hint: String) {
    val label get() = listOf(key, forms).filter(String::isNotEmpty).joinToString(" · ")
}

// In learning order. A written component and a dictionary radical need not coincide.
val rootGuides = """
人|亻|사람 인|사람인변은 주로 왼쪽에 서요. 사람의 행동이나 상태를 떠올려요.
木||나무 목|가지와 뿌리를 찾아보세요. 나무나 나무로 만든 물건을 떠올려요.
日||날 일|해와 빛, 하루의 시간과 관련된 글자를 모아 봐요.
月||달 월|달이나 시간을 떠올려요. 몸을 뜻하는 육달월과 모양이 같을 수 있어요.
水|氵|물 수|왼쪽의 세 점은 삼수변이에요. 물과 흐름을 떠올려요.
火|灬|불 화|아래쪽의 네 점도 불의 변형일 수 있어요.
土||흙 토|땅과 장소를 떠올려요. 아래 가로획이 긴 모양을 보세요.
口||입 구|입으로 말하거나 먹는 동작을 떠올려요. 큰 테두리 囗와 구별해요.
手|扌|손 수|재방변은 주로 왼쪽에 있어요. 손으로 하는 동작을 떠올려요.
心|忄 · ⺗|마음 심|왼쪽의 심방변과 아래쪽 마음 심에서 감정과 생각을 떠올려요.
言|訁|말씀 언|말하고 읽고 기록하는 일을 떠올려요.
女||여자 녀|여성과 가족 관계를 나타내는 글자에서 자주 보여요.
子||아들 자|아이와 자녀를 떠올려요.
山||뫼 산|세 봉우리를 찾고 산과 지형을 떠올려요.
目||눈 목|눈 안의 두 줄을 찾아보세요. 시선과 관찰을 떠올려요.
艸|艹|풀 초|위쪽 초두머리에서 식물이나 풀을 떠올려요.
辵|辶|쉬엄쉬엄 갈 착|아래를 감싸는 책받침에서 길과 이동을 떠올려요.
宀||집 면|갓머리는 지붕처럼 위를 덮어요. 집과 실내를 떠올려요.
糸||실 사|가느다란 실과 연결, 직물을 떠올려요.
金|釒|쇠 금|금속이나 금속 도구를 떠올려요.
田||밭 전|구획을 나눈 밭을 떠올려요.
力||힘 력|힘을 들여 일하는 모습을 떠올려요.
刀|刂|칼 도|오른쪽의 선칼도방에서 자르고 나누는 일을 떠올려요.
雨||비 우|위에서 내리는 비와 날씨를 떠올려요.
門||문 문|양쪽으로 열린 문과 그 안쪽의 공간을 보세요.
食|飠|밥 식|음식이나 먹는 행동을 떠올려요.
車||수레 거|바퀴와 탈것을 떠올려요.
足|𧾷|발 족|발로 움직이는 동작을 떠올려요.
貝||조개 패|조개와 돈, 거래에 연결해 기억해 보세요.
犬|犭|개 견|왼쪽의 犭에서 동물을 떠올려요.
肉|月|고기 육|육달월은 달과 모양이 같아도 신체와 관련된 경우가 많아요.
石||돌 석|돌처럼 단단한 물질을 떠올려요.
竹|⺮|대 죽|위쪽 대나무 머리에서 대나무와 도구를 떠올려요.
禾||벼 화|벼와 곡식, 수확을 떠올려요.
米||쌀 미|쌀알과 곡물 가루를 떠올려요.
衣|衤|옷 의|옷의변에서 의복과 천을 떠올려요.
示|礻|보일 시|보일시변에서 제사와 기도 등을 떠올려요.
彳||조금 걸을 척|두인변에서 걷거나 이동하는 모습을 떠올려요.
馬||말 마|말과 이동을 연결해 보세요.
虫||벌레 충|작은 생물과 곤충을 떠올려요.
穴||구멍 혈|지붕 아래 빈 공간과 구멍을 떠올려요.
舟||배 주|물 위의 배와 항해를 떠올려요.
弓||활 궁|휘어진 활과 당기는 힘을 떠올려요.
疒||병들어 기댈 녁|병질엄은 위와 왼쪽을 감싸요. 질병을 떠올려요.
阜|왼쪽 阝|언덕 부|왼쪽에 있는 언덕 부는 지형과 관련지어 보세요.
邑|오른쪽 阝|고을 읍|오른쪽에 있는 고을 읍은 마을과 지명을 떠올려요.
囗||에워쌀 위|글자 전체를 감싸는 테두리를 찾아요.
頁||머리 혈|오른쪽에서 머리와 얼굴을 떠올려요.
酉||닭 유|술을 담은 병과 발효를 떠올려요. 酒의 부수도 酉예요.
玉|王|구슬 옥|왼쪽에서는 점이 빠지기도 해요. 보석과 옥을 떠올려요.
""".trim().lines().map {
    val (key, forms, title, hint) = it.split('|')
    RootGuide(key, forms, title, hint)
}.associateBy { it.key }

val componentMeanings = mapOf(
    "亻" to "사람", "氵" to "물", "忄" to "마음", "扌" to "손", "艹" to "풀", "辶" to "길",
    "毎" to "매번", "可" to "가능하다", "永" to "길다", "先" to "먼저", "寺" to "절",
    "交" to "사귀다", "舌" to "혀", "吾" to "나", "売" to "팔다", "本" to "근본",
    "青" to "푸르다", "方" to "방향", "包" to "싸다", "同" to "같다", "反" to "반대",
    "古" to "오래되다", "工" to "장인", "主" to "주인", "寸" to "마디", "安" to "편안하다",
    "化" to "변하다", "早" to "이르다", "各" to "각각", "自" to "스스로", "首" to "머리",
    "斤" to "도끼", "父" to "아버지", "林" to "수풀", "泉" to "샘", "音" to "소리",
    "十" to "열", "己" to "자기", "馬" to "말", "止" to "그치다", "未" to "아직",
    "八" to "여덟", "夕" to "저녁", "白" to "흰색", "丁" to "고무래", "攵" to "치다", "片" to "조각",
    "生" to "나다", "口" to "입", "木" to "나무", "日" to "해", "月" to "달 또는 신체"
)

val compositions = """
休亻木 体亻本 何亻可 林木木 森木林 明日月 分八刀 時日寺 間門日 国囗玉 男田力 校木交 名夕口 語言吾 話言舌 聞門耳 読言売
住亻主 信亻言 海氵毎 河氵可 泳氵永 洗氵先 酒氵酉 持扌寺 待彳寺 詩言寺 村木寸 好女子 妹女未 安宀女 字宀子
花艹化 草艹早 近辶斤 道辶首 記言己 計言十 町田丁 思田心 細糸田 線糸泉 岩山石 秋禾火 暗日音 畑火田
清氵青 晴日青 精米青 請言青 情忄青 抱扌包 泡氵包 砲石包 胞月包 板木反 販貝反 版片反 飯食反
銅金同 洞氵同 胴月同 泊氵白 拍扌白 伯亻白 迫辶白 枯木古 固囗古 江氵工 紅糸工 功工力 訪言方 放方攵
""".trim().split(Regex("\\s+")).associate { it.take(1) to it.drop(1).map(Char::toString) }

data class SoundFamily(val part: String, val kana: String, val members: String)
val soundFamilies = listOf(
    SoundFamily("青","せい","清晴精請情"), SoundFamily("包","ほう","抱泡砲胞"),
    SoundFamily("反","はん","板販版飯"), SoundFamily("同","どう","銅洞胴"),
    SoundFamily("白","はく","泊拍伯迫"), SoundFamily("古","こ","枯固"),
    SoundFamily("工","こう","江紅功"), SoundFamily("方","ほう","訪放")
)

data class RootQuestion(val id: String, val entry: Entry, val clue: String, val choices: List<String>) {
    val answer get() = entry.glyph
}

class RootBook(entries: List<Entry>) {
    val groups = entries.groupBy { it.radical }
    val glyphs = entries.associateBy { it.glyph }
    val keys = (rootGuides.keys + groups.keys).filter { it in groups }
    val families = soundFamilies.flatMap { f -> f.members.map { it.toString() to f } }.toMap()
    val parts = compositions.filterKeys { it in glyphs }
    fun valid(id: String) = when (id.firstOrNull()) {
        'r' -> id.drop(1) in glyphs
        'b' -> id.drop(1) in parts
        's' -> id.drop(1) in families
        else -> false
    }

    fun questions(mode: String, retry: Set<String>, seed: Int): List<RootQuestion> {
        val rng = Random(seed)
        val ids = when (mode) {
            "build" -> parts.keys.map { "b$it" }
            "sound" -> families.keys.map { "s$it" }
            "retry" -> retry.toList()
            else -> groups.getValue(mode).map { "r" + it.glyph }
        }
        return ids.sorted().shuffled(rng).take(5).map { id ->
            val e = glyphs.getValue(id.drop(1))
            fun choices(answer: String, options: List<String>) =
                (options.filter { it != answer }.shuffled(rng).take(3) + answer).shuffled(rng)
            when (id.first()) {
                'b' -> RootQuestion(id,e,parts.getValue(e.glyph).joinToString(" + "),
                    choices(e.glyph, parts.keys.toList()))
                's' -> {
                    val family = families.getValue(e.glyph)
                    val wrong = families.keys.filter { family.kana !in glyphs.getValue(it).onSounds }
                    RootQuestion(id,e,family.part + " · " + family.kana,choices(e.glyph, wrong))
                }
                else -> {
                    val pool = glyphs.values.filter { it.radical != e.radical && it.level == e.level }
                    val wrong = if (pool.size >= 3) pool else glyphs.values.filter { it.radical != e.radical }
                    RootQuestion(id,e,e.radical,choices(e.glyph,wrong.map { it.glyph }))
                }
            }
        }
    }
}
