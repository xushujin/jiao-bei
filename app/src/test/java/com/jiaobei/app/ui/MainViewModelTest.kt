package com.jiaobei.app.ui

import android.os.Looper
import com.jiaobei.app.AppContainer
import com.jiaobei.app.core.divination.TossSource
import com.jiaobei.app.data.settings.ThemeId
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainViewModelTest {

    @Test
    fun manualTossRevealsAfterDelayAndPersistsHistoryRecord() {
        val container = AppContainer(RuntimeEnvironment.getApplication())
        val viewModel = MainViewModel(container)

        viewModel.updateQuestion("  近期出行是否顺遂？  ")
        viewModel.requestToss(TossSource.MANUAL)

        val tossing = viewModel.home.value
        assertTrue(tossing.isTossing)
        assertFalse(tossing.revealed)
        assertNotNull(tossing.reading)
        assertTrue(tossing.tossToken > 0)

        shadowOf(Looper.getMainLooper())
            .idleFor(Duration.ofMillis(MainViewModel.TOSS_RESULT_DELAY_MS + 100))

        val revealed = viewModel.home.value
        assertFalse(revealed.isTossing)
        assertTrue(revealed.revealed)
        val reading = requireNotNull(revealed.reading)
        assertEquals(2, reading.faces.size)
        assertEquals("近期出行是否顺遂？", revealed.question)

        val text = requireNotNull(viewModel.shareTextForCurrent())
        assertTrue(text.contains("近期出行是否顺遂？"))
        assertTrue(text.contains(reading.pattern.title))

        val records = runBlocking {
            withTimeout(5_000) { viewModel.history.first { it.isNotEmpty() } }
        }
        assertEquals(1, records.size)
        val record = records.first()
        assertEquals("近期出行是否顺遂？", record.question)
        assertEquals(TossSource.MANUAL, record.source)
        assertEquals(reading.faces, record.faces)
        assertEquals(reading.pattern.key, record.patternKey)
    }

    @Test
    fun emptyQuestionShowsInlineErrorAndDoesNotStartToss() {
        val container = AppContainer(RuntimeEnvironment.getApplication())
        val viewModel = MainViewModel(container)

        viewModel.requestToss(TossSource.SHAKE)

        val state = viewModel.home.value
        assertFalse(state.isTossing)
        assertFalse(state.revealed)
        assertNull(state.reading)
        assertEquals(0, state.tossToken)
        assertNotNull(state.error)
        assertNull(viewModel.shareTextForCurrent())
    }

    @Test
    fun questionEditingClearsPreviousReadingAndNewQuestionResetsInput() {
        val container = AppContainer(RuntimeEnvironment.getApplication())
        val viewModel = MainViewModel(container)
        viewModel.updateQuestion("人际和合")
        viewModel.requestToss(TossSource.MANUAL)
        shadowOf(Looper.getMainLooper())
            .idleFor(Duration.ofMillis(MainViewModel.TOSS_RESULT_DELAY_MS + 100))
        assertTrue(viewModel.home.value.revealed)

        viewModel.updateQuestion("工作抉择")
        val edited = viewModel.home.value
        assertEquals("工作抉择", edited.question)
        assertNull(edited.reading)
        assertFalse(edited.revealed)

        viewModel.newQuestion()
        assertEquals("", viewModel.home.value.question)
        assertNull(viewModel.home.value.reading)
    }

    @Test
    fun settingsChangesFlowIntoTheSingleSettingsState() {
        val container = AppContainer(RuntimeEnvironment.getApplication())
        val viewModel = MainViewModel(container)

        viewModel.selectTheme(ThemeId.LACQUER)
        viewModel.setShakeEnabled(false)
        viewModel.setHapticsEnabled(false)

        // DataStore writes on IO and viewModel.settings collects on Main; pump the main looper
        // while waiting instead of blocking inside runBlocking (which would deadlock Robolectric).
        val mainLooper = shadowOf(Looper.getMainLooper())
        val deadlineNanos = System.nanoTime() + 5_000_000_000L
        var updated = viewModel.settings.value
        while (System.nanoTime() < deadlineNanos) {
            mainLooper.idle()
            updated = viewModel.settings.value
            if (updated.theme == ThemeId.LACQUER && !updated.shakeEnabled && !updated.hapticsEnabled) {
                break
            }
            Thread.sleep(25)
        }
        assertEquals(ThemeId.LACQUER, updated.theme)
        assertFalse(updated.shakeEnabled)
        assertFalse(updated.hapticsEnabled)
    }
}