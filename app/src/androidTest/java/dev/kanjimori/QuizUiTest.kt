package dev.kanjimori

import androidx.compose.ui.test.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class QuizUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun find(text: String): SemanticsNodeInteraction {
        try {
            compose.waitUntil(20000) {
                compose.onAllNodesWithText(text).fetchSemanticsNodes().size == 1
            }
        } catch (timeout: ComposeTimeoutException) {
            throw AssertionError("Missing [$text] on screen " + compose.onRoot().printToString(), timeout)
        }
        return compose.onNodeWithText(text)
    }

    private fun tap(text: String) {
        val node = find(text)
        if (text == "다음 문제" || text == "결과 확인하기") {
            node.assertIsDisplayed().performClick()
        } else node.performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun answer(reading: String, correct: Boolean = true) {
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        find("채점하기").assertIsNotEnabled()
        reading.forEachIndexed { i, letter ->
            val tile = hasTestTag("kana") and isEnabled()
            val match = when {
                correct -> tile and hasText(letter.toString())
                i == 0 -> tile and !hasText(letter.toString())
                else -> tile
            }
            compose.onAllNodes(match).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        }
        tap("채점하기")
        find(if (correct) "정답이에요!" else "아쉬워요. 다시 확인해 봐요.").assertExists()
    }

    @Test fun recreationResultsAndRetry() {
        find("첫 퀴즈에 도전해 봐요").assertExists()
        tap("알림 설정")
        find("20:00").assertExists()
        find("취소").performSemanticsAction(SemanticsActions.OnClick)
        val device = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        val context = device.targetContext
        val systemDark = context.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES
        fun checkIcons(dark: Boolean) {
            compose.runOnIdle {
                val w = compose.activity.window
                val bars = androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
                check(bars.isAppearanceLightStatusBars == !dark) { "Status bar contrast mismatch" }
                if (android.os.Build.VERSION.SDK_INT >= 27)
                    check(bars.isAppearanceLightNavigationBars == !dark) { "Navigation bar contrast mismatch" }
            }
        }
        fun openSettings() {
            find("기록").performSemanticsAction(SemanticsActions.OnClick)
            find("학습 기록").assertExists()
            compose.onNodeWithContentDescription("설정").performClick()
        }
        fun leaveSettings() {
            device.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
            find("홈").assertExists()
        }
        fun homePreview(name: String) {
            leaveSettings()
            find("홈").performSemanticsAction(SemanticsActions.OnClick)
            find("첫 퀴즈에 도전해 봐요").assertExists()
            compose.waitForIdle()
            if (androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("preview") == "true") {
                device.uiAutomation.waitForIdle(400, 5000)
                val image = checkNotNull(device.uiAutomation.takeScreenshot())
                context.openFileOutput(name, 0).use { image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
                image.recycle()
            }
        }
        checkIcons(systemDark)
        openSettings()
        find("라이트").performSemanticsAction(SemanticsActions.OnClick)
        checkIcons(false)
        compose.activityRule.scenario.recreate()
        find("라이트").assertIsSelected()
        checkIcons(false)
        homePreview("light.png")
        openSettings()
        find("다크").performSemanticsAction(SemanticsActions.OnClick)
        checkIcons(true)
        homePreview("dark.png")
        openSettings()
        find("시스템").performSemanticsAction(SemanticsActions.OnClick)
        checkIcons(systemDark)
        leaveSettings()
        find("홈").performSemanticsAction(SemanticsActions.OnClick)
        find("첫 퀴즈에 도전해 봐요").assertExists()
        val bookPitch = context.resources.openRawResource(R.raw.pitches).bufferedReader().use { PitchBook(it.readText()) }
        check(morae("きゅうじつ") == listOf("きゅ","う","じ","つ"))
        check(morae("がっこう") == listOf("が","っ","こ","う"))
        check(morae("しんぶん") == listOf("し","ん","ぶ","ん"))
        check(morae("コーヒー").size == 4)
        check(bookPitch[Word("橋","きょう","")] == null)
        listOf("箸" to "HLL", "橋" to "LHL", "端" to "LHH").forEach { (g, expected) ->
            val pitch = checkNotNull(bookPitch[Word(g,"はし","")])
            check(pitch.heights(pitch.drops.first(),true).joinToString("") { if(it) "H" else "L" } == expected)
        }
        openSettings()
        tap("조절하기")
        find("잠깐 줄이기").assertIsSelected()
        fun adjust(title: String, value: Float) {
            compose.onNodeWithContentDescription(title).performSemanticsAction(SemanticsActions.SetProgress) { it(value) }
        }
        adjust("발음 음량", 70f)
        adjust("발음 속도", 8f)
        tap("일시 정지 요청")
        compose.activityRule.scenario.recreate()
        find("일시 정지 요청").assertIsSelected()
        find("70%").assertExists()
        find("0.8배").assertExists()
        tap("그대로 재생")
        find("그대로 재생").assertIsSelected()
        adjust("발음 음량", 0f)
        find("미리 듣기 · きゅう、きゅうじつ").assertIsNotEnabled()
        find("기본값").performClick()
        find("잠깐 줄이기").assertIsSelected()
        find("100%").assertExists()
        find("1.0배").assertExists()
        find("미리 듣기 · きゅう、きゅうじつ").assertIsEnabled()
        find("완료").performClick()
        tap("はし로 높낮이 비교하기")
        find("같은 はし, 다른 높낮이").assertExists()
        find("단어만").performSemanticsAction(SemanticsActions.OnClick)
        find("다리와 끝은 단어만 읽으면 둘 다 낮게 시작해 높게 끝나요.").assertExists()
        find("닫기").performSemanticsAction(SemanticsActions.OnClick)
        find("필요할 때").assertIsSelected()
        tap("항상")
        find("항상").assertIsSelected()
        tap("끄기")
        compose.activityRule.scenario.recreate()
        find("발음 높낮이 표시").assertExists()
        find("끄기").assertIsSelected()
        tap("필요할 때")
        leaveSettings()
        find("홈").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("오늘의 학습 시작하기", substring=true).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        find("쉴 휴").assertExists()
        find("다음 한자").assertIsDisplayed()
        tap("접기")
        find("펼치기").assertExists()
        tap("펼치기")
        find("다음 한자").assertIsDisplayed()
        // A direct link must dismiss the explorer in one step, including after recreation.
        fun openRadical() {
            compose.onNodeWithText("사람 인  ›", substring = true)
                .performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
            find("부수 찾기 · 5문제").assertExists()
        }
        openRadical()
        compose.waitForIdle()
        device.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        compose.waitUntil(5000) { compose.onAllNodesWithText("부수 도감").fetchSemanticsNodes().isEmpty() }
        find("쉴 휴").assertExists()
        openRadical()
        compose.activityRule.scenario.recreate()
        find("‹ 이전").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("부수 도감").assertDoesNotExist()
        find("쉴 휴").assertExists()
        val holiday = compose.onNodeWithTag("word-休日")
        holiday.performScrollTo().assertHasClickAction()
        compose.onNodeWithTag("pitch-休日").assertDoesNotExist()
        holiday.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(900)
        compose.onNodeWithTag("pitch-preview").assertExists()
        holiday.performTouchInput { up() }
        compose.onNodeWithTag("pitch-preview").assertDoesNotExist()
        compose.onNodeWithText("발음 듣기").assertDoesNotExist()
        holiday.performClick()
        find("발음 듣기").assertExists()
        tap("+ が")
        find("단어만").assertExists()
        find("닫기").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("닫기").performSemanticsAction(SemanticsActions.OnClick)
        val reminders = DailyReminder(context)
        check(!reminders.enabled)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            device.uiAutomation.grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val manager = context.getSystemService(android.app.NotificationManager::class.java)!!
        val day = java.time.LocalDate.now().toEpochDay()
        val alarm = android.content.Intent("dev.kanjimori.DAILY").putExtra("day", day)
        fun fire() = device.runOnMainSync { DailyReceiver().onReceive(context, alarm) }
        fire()
        check(manager.activeNotifications.isEmpty())
        device.runOnMainSync { reminders.save(true, 1200) }
        fire()
        compose.waitUntil(5000) { manager.activeNotifications.size == 1 }
        find("학습 건너뛰고 퀴즈 풀기").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        find("1 / 8").assertExists()
        compose.activityRule.scenario.recreate()
        find("1 / 8").assertExists()
        compose.onNodeWithContentDescription("닫기").performSemanticsAction(SemanticsActions.OnClick)
        find("학습").performSemanticsAction(SemanticsActions.OnClick)
        tap("연습 모드")
        find("사람과 나무 · 발음 조립").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        find("새 퀴즈 시작").performSemanticsAction(SemanticsActions.OnClick)
        val words = compose.activity.resources.openRawResource(R.raw.lessons).bufferedReader().useLines { lines ->
            lines.take(5).flatMap { row ->
                val e = Entry(row.split('|'))
                (0 until e.variantCount).map { e.word(it, false) }
            }.toList()
        }
        var missed = words.first()
        repeat(5) { index ->
            if (index > 0) tap("다음 문제")
            find("${index + 1} / 5").assertExists()
            val word = words.single { compose.onAllNodesWithText(it.text).fetchSemanticsNodes().isNotEmpty() }
            if (index == 2) {
                missed = word
                answer(word.reading, correct = false)
            } else answer(word.reading)
            if (index == 0) {
                compose.activityRule.scenario.recreate()
                find("정답이에요!").assertExists()
            }
        }
        tap("결과 확인하기")
        find("총 5문제 중 4문제 정답").assertExists()
        tap("틀린 문제 1개 다시 풀기")
        find("1 / 1").assertExists()
        find(missed.text).assertExists()
        answer(missed.reading)
        tap("결과 확인하기")
        find("모두 맞혔어요!").assertExists()
        compose.activityRule.scenario.recreate()
        find("총 1문제 중 1문제 정답").assertExists()
        tap("한 번 더 도전하기")
        find("1 / 1").assertExists()
        find("채점하기").assertIsNotEnabled()
        compose.onNodeWithContentDescription("닫기").performSemanticsAction(SemanticsActions.OnClick)
        tap("연습 모드")
        tap("무한 퀴즈 시작")
        find("새 퀴즈 시작").performSemanticsAction(SemanticsActions.OnClick)
        find("1번째").assertExists()
        tap("종료하고 결과 보기")
        find("무한 퀴즈 결과").assertExists()
        find("총 0문제 중 0문제 정답").assertExists()
        tap("홈으로")
        find("학습 1일차").assertExists()
        find("1일 연속").assertExists()
        find("오늘 완료").assertExists()
        tap(context.getString(R.string.trophy_count, 1, 12))
        find("나의 트로피").assertExists()
        find("이미지 저장").assertExists()
        compose.waitUntil(10000) { compose.onAllNodes(hasText("자랑하기") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        find("최고 1일 연속").assertExists()
        val stats = cabinet(mapOf(day to Score(1, 1)), day)
        val dir = java.io.File(context.cacheDir, "trophy-cards").apply { mkdirs() }
        val png = java.io.File(dir, "preview.png")
        try {
            awardCard(context, stats, false).writePng(png.outputStream())
            val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".trophy", png)
            val card = context.contentResolver.openInputStream(uri)!!.use { android.graphics.BitmapFactory.decodeStream(it)!! }
            check(card.width == 1080 && card.height == 1350)
        } finally { png.delete() }
        find("닫기").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(5000) { manager.activeNotifications.isEmpty() }
        fire()
        check(manager.activeNotifications.isEmpty())
        device.runOnMainSync { reminders.save(false, 1200) }
        find("학습").performSemanticsAction(SemanticsActions.OnClick)
        find("N1").performSemanticsAction(SemanticsActions.OnClick)
        find("N1 · 정답을 맞힌 한자 0 / 1098자").assertExists()
        tap("연습 모드")
        tap("N1 한자 모의고사 · 20문제")
        find("1 / 20").assertExists()
        compose.activityRule.scenario.recreate()
        find("1 / 20").assertExists()
        compose.onNodeWithContentDescription("닫기").performSemanticsAction(SemanticsActions.OnClick)
        find("기록").performSemanticsAction(SemanticsActions.OnClick)
        find("기록 내보내기").performScrollTo().assertExists()
        val vm = compose.runOnIdle { androidx.lifecycle.ViewModelProvider(compose.activity)[StudyViewModel::class.java] }
        val original = checkNotNull(vm.state.value).progress
        val file = java.io.File(dir, "transfer.json")
        val backupUri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".trophy", file)
        try {
            compose.runOnIdle { vm.export(backupUri) }
            find("백업 파일을 저장했어요.").assertExists()
            val exported = file.readBytes()
            file.writeText("{}")
            compose.runOnIdle { vm.preview(backupUri) }
            compose.waitUntil(5000) { !vm.backup.value.busy }
            check(vm.backup.value.preview == null && vm.state.value?.progress == original)
            file.writeBytes(exported)
            compose.runOnIdle { vm.preview(backupUri) }
            find("복원할 기록 확인").assertExists()
            check(vm.backup.value.preview == original)
            find("취소").performSemanticsAction(SemanticsActions.OnClick)
            val other = original.copy(session = Session(), daily = mapOf(day to Score(22, 20)))
            file.writeBytes(dev.kanjimori.data.StudyBackup.encode(other))
            compose.runOnIdle { vm.preview(backupUri) }
            find("이 기록으로 복원").performSemanticsAction(SemanticsActions.OnClick)
            find("학습 기록을 복원했어요.").assertExists()
            check(vm.state.value?.progress == other)
            tap("복원 직전 기록 보기")
            find("이 기록으로 복원").performSemanticsAction(SemanticsActions.OnClick)
            compose.waitUntil(5000) { vm.state.value?.progress == original && !vm.backup.value.busy }
        } finally {
            file.delete()
        }

        val study = checkNotNull(vm.state.value)
        val book = study.catalog.roots
        check(rootGuides.size == 50 && book.groups.size == 198 && book.parts.size == 73)
        check(rootGuides.keys.all { book.groups.getValue(it).size >= 3 })
        check(book.groups.values.sumOf { it.size } == 2136)
        check(book.families.all { (g,f) -> f.kana in book.glyphs.getValue(g).onSounds })
        val allIds = book.glyphs.keys.map { "r$it" } + book.parts.keys.map { "b$it" } + book.families.keys.map { "s$it" }
        allIds.chunked(5).forEach { batch ->
            val questions = book.questions("retry",batch.toSet(),11)
            check(questions.size == batch.size)
            questions.forEach { q ->
                check(q.choices.toSet().size == 4 && q.answer in q.choices)
                check(q.choices.count { option ->
                    when (q.id.first()) {
                        'r' -> book.glyphs.getValue(option).radical == q.clue
                        's' -> book.families.getValue(q.answer).kana in book.glyphs.getValue(option).onSounds
                        else -> book.parts.getValue(option) == book.parts.getValue(q.answer)
                    }
                } == 1)
            }
        }
        val wrong = study.reduce(Intent.RootAnswer("b休","体"),day)
        check("b休" in wrong.progress.rootMisses && wrong.session == study.session)
        val right = wrong.reduce(Intent.RootAnswer("b休","休"),day)
        check(right.progress.rootMisses.isEmpty() && "b休" in right.progress.rootWins)
        val data = dev.kanjimori.data.StudyBackup.encode(right.progress)
        check(dev.kanjimori.data.StudyBackup.read(data.inputStream(),study.catalog) == right.progress)
        find("도감").performSemanticsAction(SemanticsActions.OnClick)
        tap("부수 도감")
        tap("한자 조합 퀴즈")
        repeat(5) { n ->
            find("이 조각을 합친 한자는?").assertExists()
            compose.onAllNodes(hasTestTag("root-choice") and isEnabled()).onFirst()
                .performSemanticsAction(SemanticsActions.OnClick)
            tap(if(n==4) "결과 보기" else "다음 부수 문제")
        }
        find("부수 퀴즈 결과").assertExists()
        tap("연습 마치기")
        tap("같은 음독 찾기")
        find("이 조각이 있고 아래 음독으로 읽는 한자는?").assertExists()
        find("‹ 이전").performSemanticsAction(SemanticsActions.OnClick)
        tap("사람 인")
        find("부수 찾기 · 5문제").assertExists()
        find("‹ 이전").performSemanticsAction(SemanticsActions.OnClick)
        find("한자 조합 퀴즈").assertExists()
        tap("사람 인")
        tap("부수 찾기 · 5문제")
        find("사전 부수가 다음과 같은 한자는?").assertExists()
        find("닫기").performSemanticsAction(SemanticsActions.OnClick)
        check(vm.state.value?.session == original.session)
    }
}

class ReadingAudioTest {
    @get:Rule val compose = createComposeRule()

    @Test fun playOnlyTheSelectedReading() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val entries = context.resources.openRawResource(R.raw.lessons).bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() }.map { Entry(it.split('|')) }.associateBy { it.glyph }
        }
        val state = StudyState(Catalog(entries.values.toList()),Progress())
        val item = androidx.compose.runtime.mutableStateOf<Item?>(null)
        val answers = androidx.compose.runtime.mutableStateOf(emptyList<String>())
        val current = androidx.compose.runtime.mutableStateOf(entries.getValue("休"))
        fun capture(name: String) {
            compose.waitForIdle()
            if (androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("preview") == "true") {
                val device = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                device.uiAutomation.waitForIdle(400, 5000)
                val image = checkNotNull(device.uiAutomation.takeScreenshot())
                context.openFileOutput(name, 0).use { image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
                image.recycle()
            }
        }
        val heard = mutableListOf<String>()
        compose.setContent {
            KanjiTheme(false) {
                androidx.compose.runtime.key(current.value.glyph,item.value) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                        horizontalAlignment=androidx.compose.ui.Alignment.CenterHorizontally,
                        verticalArrangement=gap) {
                        val q = item.value
                        if (q == null) Lesson(current.value, { heard.add(it) }) {}
                        else Quiz(state, {}, listOf(q), 0, answers.value, { heard.add(it) },
                            { answers.value=listOf(it) })
                    }
                }
            }
        }
        fun play(label: String, expected: String) {
            compose.onNodeWithContentDescription("$label 발음 듣기").performScrollTo().performClick()
            compose.runOnIdle { check(heard.single() == expected) { heard.toString() }; heard.clear() }
        }
        play("음독 きゅう", "きゅう")
        play("훈독 やすむ", "やすむ")
        play("休日", "きゅうじつ")
        compose.runOnIdle { current.value = entries.getValue("会") }
        play("음독 かい", "かい")
        play("음독 え", "え")
        play("훈독 あう", "あう")
        compose.runOnIdle { current.value = entries.getValue("百") }
        compose.onAllNodesWithContentDescription("훈독 ", substring = true).assertCountEquals(0)
        check(readingKana("-ど.まり") == "どまり")
        check(readingKana("—").isEmpty())
        compose.runOnIdle { current.value = entries.getValue("無") }
        play("無くす","なくす")
        play("無くなる","なくなる")
        play("無理","むり")
        play("無し","なし")
        listOf("なくなる · 없어지다", "むり · 무리·불가능", "なし · 없음").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        val n5 = entries.values.filter { it.level == "N5" }
        check(n5.size == 93 && n5.all { it.origin != null })
        check(origins.all { (glyph, origin) ->
            glyph in entries && origin.description.isNotBlank() &&
                origin.related.all { it.toString() in origins }
        })
        val plain = entries.values.first { it.origin == null && it.mnemonic == null }
        check(plain.hint == plain.word(0, false).label)
        compose.runOnIdle { current.value = plain }
        compose.onNodeWithText("글자의 유래", substring = true).assertDoesNotExist()
        compose.runOnIdle { current.value = entries.getValue("自") }
        compose.onNodeWithText("글자의 유래 · 상형").assertIsDisplayed()
        compose.onNodeWithText("갑골문").assertExists()
        compose.onNodeWithText("손끝으로", substring = true).assertDoesNotExist()
        capture("lesson.png")
        compose.onNodeWithText("鼻").performScrollTo().performClick()
        compose.onNodeWithText("鼻 · 형성").assertExists()
        compose.onNodeWithText("창작 암기법 보기").performScrollTo().performClick()
        compose.onNodeWithText("손끝으로", substring = true).assertExists()
        val who = entries.getValue("誰")
        val glyph = Item(who, Kind.Glyph)
        check(glyph.glyphHint == "だれ")
        compose.runOnIdle { item.value = glyph }
        compose.onNodeWithText("누구").assertExists()
        compose.onNodeWithText("だれ").assertExists()
        compose.onNodeWithText("□",substring=true).assertDoesNotExist()
        capture("pitch.png")
        compose.onNodeWithContentDescription("발음 듣기").performClick()
        compose.runOnIdle { check(heard.single() == "だれ"); heard.clear() }
        compose.onNodeWithText("誰").performScrollTo().performClick()
        compose.onNodeWithText("정답이에요!").assertExists()
        compose.onNodeWithContentDescription("발음 듣기").performScrollTo().performClick()
        compose.runOnIdle { check(heard.single() == "だれ") }
        var extras = 0
        entries.values.forEach { e ->
            e.additionalWords.forEach { word ->
                check(e.glyph in word.text && word.reading.isNotBlank()) { word }
                check(word.gloss.any { it in '가'..'힣' }) { word }
                extras++
            }
            e.kinds.forEach { kind ->
                val q = Item(e,kind)
                check(q.prompt.isNotBlank() && q.prompt != "□" && q.sound.isNotBlank())
                check("□ ·" !in q.prompt || q.maskedWord != null)
            }
        }
        check(extras == 2964)
    }
}
