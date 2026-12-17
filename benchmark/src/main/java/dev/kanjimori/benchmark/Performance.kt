package dev.kanjimori.benchmark

import androidx.benchmark.macro.*
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test

private const val APP = "dev.kanjimori"

private fun MacrobenchmarkScope.home() {
    startActivityAndWait()
    check(device.wait(Until.hasObject(By.textContains("칸지모리")), 10000))
}

class GenerateProfile {
    @get:Rule val profile = BaselineProfileRule()
    @Test fun learn() = profile.collect(packageName = APP, includeInStartupProfile = true) {
        pressHome()
        home()
        val start = device.wait(Until.findObject(By.textContains("오늘의 학습 시작하기")), 5000)
        requireNotNull(start).click()
        check(device.wait(Until.hasObject(By.text("쉴 휴")), 5000))
        device.pressBack()
    }
}

class Startup {
    @get:Rule val benchmark = MacrobenchmarkRule()
    @Test fun cold() = benchmark.measureRepeated(
        packageName = APP,
        metrics = listOf(StartupTimingMetric()),
        iterations = 5,
        startupMode = StartupMode.COLD,
        compilationMode = CompilationMode.None(),
        setupBlock = { pressHome() }
    ) { home() }
}
