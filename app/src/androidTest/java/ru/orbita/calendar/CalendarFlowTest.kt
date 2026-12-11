package ru.orbita.calendar

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarFlowTest {
    @get:Rule(order = 0)
    val cleanCalendar = object : ExternalResource() {
        override fun before() {
            val files = InstrumentationRegistry.getInstrumentation().targetContext.filesDir
            listOf("events.json", "events.json.new", "events.json.bak").forEach { files.resolve(it).delete() }
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test fun validatesThenPersistsAnEventAcrossActivityLaunches() {
        waitForCalendar()
        compose.onNodeWithTag("new-event").performClick()
        compose.onNodeWithText("Сохранить событие").performClick()
        compose.onNodeWithText("Введите название от 1 до 100 символов").assertIsDisplayed()
        capture("02-validation.png")

        compose.onNodeWithTag("event-title").performTextInput("Наблюдение Луны")
        compose.onNodeWithText("Сохранить событие").performClick()
        waitForText("События дня")
        compose.onNodeWithText("Наблюдение Луны").assertIsDisplayed()
        compose.activityRule.scenario.close()
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForText("Наблюдение Луны")
            compose.onNodeWithText("Наблюдение Луны").assertIsDisplayed()
            capture("03-after-relaunch.png")
        }
    }

    @Test fun addsExamplesAndFiltersByCategory() {
        waitForCalendar()
        compose.onNodeWithContentDescription("Меню").performClick()
        compose.onNodeWithText("Добавить примеры событий").performClick()
        waitForText("Планирование недели")
        capture("01-calendar.png")
        compose.onNodeWithText("Работа", substring = false).performClick()
        compose.onNodeWithText("Время для себя").assertDoesNotExist()
        compose.onNodeWithText("Планирование недели").assertIsDisplayed()
    }

    private fun waitForCalendar() = waitFor("кнопка создания события") {
        compose.onAllNodesWithTag("new-event").fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitForText(text: String) = waitFor(text) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitFor(label: String, condition: () -> Boolean) {
        try {
            compose.waitUntil(timeoutMillis = 20_000, condition = condition)
        } catch (error: ComposeTimeoutException) {
            capture("failure.png")
            val tree = runCatching { compose.onRoot(useUnmergedTree = true).printToString() }.getOrNull()
            throw AssertionError("Не найдено: $label\n$tree", error)
        }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        FileOutputStream(instrumentation.targetContext.filesDir.resolve(name)).use {
            check(screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
        }
        screenshot.recycle()
    }
}
