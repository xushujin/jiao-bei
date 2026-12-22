package com.jiaobei.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jiaobei.app.AppContainer
import com.jiaobei.app.core.divination.DivinationReading
import com.jiaobei.app.core.divination.TossSource
import com.jiaobei.app.core.share.ShareTextFormatter
import com.jiaobei.app.data.history.DivinationRecord
import com.jiaobei.app.data.settings.AppSettings
import com.jiaobei.app.data.settings.ThemeId
import com.jiaobei.app.update.UpdateState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val MAX_QUESTION_LENGTH: Int = 60

data class HomeState(
    val question: String = "",
    val isTossing: Boolean = false,
    val revealed: Boolean = false,
    val reading: DivinationReading? = null,
    val source: TossSource? = null,
    val tossToken: Int = 0,
    val error: String? = null,
)

/**
 * Single UI orchestrator. Settings are read only from SettingsRepository's Flow, history from
 * HistoryRepository, and update state from UpdateManager; nothing is mirrored in a second store.
 */
class MainViewModel(private val container: AppContainer) : ViewModel() {

    val settings: StateFlow<AppSettings> = container.settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val history: StateFlow<List<DivinationRecord>> = container.historyRepository.records
    val updateState: StateFlow<UpdateState> = container.updateManager.state

    val updateSourceLabel: String get() = container.updateManager.sourceLabel
    val currentVersionName: String get() = container.currentVersionName
    val currentVersionCode: Long get() = container.currentVersionCode

    private val _home = MutableStateFlow(HomeState())
    val home: StateFlow<HomeState> = _home.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            runCatching { container.historyRepository.refresh() }
                .onFailure { _messages.tryEmit("读取卦录失败") }
        }
    }

    fun updateQuestion(value: String) {
        val current = _home.value
        if (current.isTossing) return
        val sanitized = value.replace('\n', ' ').take(MAX_QUESTION_LENGTH)
        if (sanitized == current.question) return
        _home.value = current.copy(
            question = sanitized,
            reading = null,
            revealed = false,
            source = null,
            error = null,
        )
    }

    fun requestToss(source: TossSource) {
        val current = _home.value
        if (current.isTossing) return
        val trimmed = current.question.trim()
        if (trimmed.isEmpty()) {
            _home.update { it.copy(error = "先写下想问的事，再投二筊。") }
            return
        }
        val reading = container.tossEngine.toss()
        val token = current.tossToken + 1
        val tossedAtMillis = System.currentTimeMillis()
        _home.value = current.copy(
            question = trimmed,
            isTossing = true,
            revealed = false,
            reading = reading,
            source = source,
            tossToken = token,
            error = null,
        )
        viewModelScope.launch {
            delay(TOSS_RESULT_DELAY_MS)
            if (_home.value.tossToken != token) return@launch
            _home.update { state ->
                if (state.tossToken == token) state.copy(isTossing = false, revealed = true) else state
            }
            runCatching {
                container.historyRepository.insert(trimmed, reading, source, tossedAtMillis)
            }.onFailure {
                _messages.tryEmit("卦录保存失败，请稍后重试")
            }
        }
    }

    fun newQuestion() {
        val current = _home.value
        if (current.isTossing) return
        _home.value = current.copy(
            question = "",
            reading = null,
            revealed = false,
            source = null,
            error = null,
        )
    }

    fun shareTextForCurrent(): String? {
        val state = _home.value
        val reading = state.reading ?: return null
        if (!state.revealed) return null
        return ShareTextFormatter.format(state.question, reading)
    }

    fun selectTheme(theme: ThemeId) = persistSetting {
        container.settingsRepository.setTheme(theme)
    }

    fun setShakeEnabled(enabled: Boolean) = persistSetting {
        container.settingsRepository.setShakeEnabled(enabled)
    }

    fun setHapticsEnabled(enabled: Boolean) = persistSetting {
        container.settingsRepository.setHapticsEnabled(enabled)
    }

    fun toggleFavorite(record: DivinationRecord) = historyAction {
        container.historyRepository.setFavorite(record.id, !record.favorite)
    }

    fun deleteRecord(id: Long) = historyAction {
        container.historyRepository.delete(id)
    }

    fun clearHistory() = historyAction {
        container.historyRepository.clear()
    }

    fun checkForUpdate() {
        container.updateManager.clearFailure()
        container.updateManager.checkForUpdate()
    }

    fun downloadUpdate() {
        container.updateManager.downloadUpdate()
    }

    fun cancelDownload() {
        container.updateManager.cancelDownload()
    }

    private fun persistSetting(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure {
                _messages.tryEmit("设置保存失败，请稍后重试")
            }
        }
    }

    private fun historyAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure {
                _messages.tryEmit("卦录操作失败，请稍后重试")
            }
        }
    }

    companion object {
        /** Slightly longer than the cup animation (1800 ms) so the reveal lands after the cups settle. */
        const val TOSS_RESULT_DELAY_MS: Long = 1880L

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { MainViewModel(container) }
        }
    }
}