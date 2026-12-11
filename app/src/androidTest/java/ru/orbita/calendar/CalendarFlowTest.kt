package ru.orbita.calendar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.FileOutputStream
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarFlowTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Before fun clearTestCalendar() {
        val files = InstrumentationRegistry.getInstrumentation().targetContext.filesDir
        listOf("events.json", "events.json.new", "events.json.bak").forEach { files.resolve(it).delete() }
    }

    @Test fun validatesThenPersistsAnEventAcrossActivityLaunches() {
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForText("Новое событие")
            compose.onNodeWithText("Новое событие").performClick()
            compose.onNodeWithText("Сохранить событие").performClick()
            compose.onNodeWithText("Введите название от 1 до 100 символов").assertIsDisplayed()
            capture("02-validation.png")

            compose.onNodeWithTag("event-title").performTextInput("Наблюдение Луны")
            compose.onNodeWithText("Сохранить событие").performClick()
            waitForText("События дня")
            compose.onNodeWithText("Наблюдение Луны").assertIsDisplayed()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForText("Наблюдение Луны")
            compose.onNodeWithText("Наблюдение Луны").assertIsDisplayed()
            capture("03-after-relaunch.png")
        }
    }

    @Test fun addsExamplesAndFiltersByCategory() {
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForText("Новое событие")
            compose.onNodeWithContentDescription("Меню").performClick()
            compose.onNodeWithText("Добавить примеры событий").performClick()
            waitForText("Планирование недели")
            capture("01-calendar.png")
            compose.onNodeWithText("Работа", substring = false).performClick()
            compose.onNodeWithText("Время для себя").assertDoesNotExist()
            compose.onNodeWithText("Планирование недели").assertIsDisplayed()
        }
    }

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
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
