package com.jiaobei.app.ui

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jiaobei.app.core.divination.DivinationReading
import com.jiaobei.app.core.share.ShareTextFormatter
import com.jiaobei.app.ui.components.FolkPaperBackground
import com.jiaobei.app.ui.components.JbBottomBar
import com.jiaobei.app.ui.components.JbTopBrand
import com.jiaobei.app.ui.components.MainTab
import com.jiaobei.app.ui.screens.AboutScreen
import com.jiaobei.app.ui.screens.HistoryScreen
import com.jiaobei.app.ui.screens.HomeScreen
import com.jiaobei.app.ui.screens.SettingsScreen
import com.jiaobei.app.ui.theme.JbTheme
import com.jiaobei.app.ui.util.ShareHelper

@Composable
fun JiaoBeiRoot(viewModel: MainViewModel) {
    val p = JbTheme.palette
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val homeState by viewModel.home.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val notifyUser: (String) -> Unit = { message ->
        Toast.makeText(context.applicationContext, message, Toast.LENGTH_LONG).show()
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(p.paper, p.paperDeep))),
    ) {
        FolkPaperBackground(Modifier.matchParentSize())
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentColor = p.ink,
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = p.ink,
                        contentColor = p.paper,
                    )
                }
            },
            bottomBar = {
                JbBottomBar(
                    selected = selectedTab,
                    onSelect = { selectedTab = it },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                JbTopBrand(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                Crossfade(
                    targetState = selectedTab,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    animationSpec = tween(220),
                    label = "mainTab",
                ) { tab ->
                    when (tab) {
                        MainTab.HOME -> HomeScreen(
                            state = homeState,
                            settings = settings,
                            historyCount = history.size,
                            onQuestionChange = viewModel::updateQuestion,
                            onToss = viewModel::requestToss,
                            onNewQuestion = viewModel::newQuestion,
                            onShare = {
                                viewModel.shareTextForCurrent()?.let { text ->
                                    ShareHelper.shareText(context, text)
                                }
                            },
                            onNotify = notifyUser,
                        )
                        MainTab.HISTORY -> HistoryScreen(
                            records = history,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onDelete = viewModel::deleteRecord,
                            onClearAll = viewModel::clearHistory,
                            onShare = { record ->
                                val text = ShareTextFormatter.format(
                                    question = record.question,
                                    reading = DivinationReading(record.faces, record.pattern),
                                )
                                ShareHelper.shareText(context, text)
                            },
                            onGoHome = {
                                selectedTab = MainTab.HOME
                                viewModel.newQuestion()
                            },
                            onNotify = notifyUser,
                        )
                        MainTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            recordCount = history.size,
                            onSelectTheme = viewModel::selectTheme,
                            onShakeEnabledChange = viewModel::setShakeEnabled,
                            onHapticsEnabledChange = viewModel::setHapticsEnabled,
                            onOpenHistory = { selectedTab = MainTab.HISTORY },
                        )
                        MainTab.ABOUT -> AboutScreen(
                            updateState = updateState,
                            updateSourceLabel = viewModel.updateSourceLabel,
                            versionName = viewModel.currentVersionName,
                            versionCode = viewModel.currentVersionCode,
                            onCheckUpdate = viewModel::checkForUpdate,
                            onDownloadUpdate = viewModel::downloadUpdate,
                            onCancelDownload = viewModel::cancelDownload,
                        )
                    }
                }
            }
        }
    }
}