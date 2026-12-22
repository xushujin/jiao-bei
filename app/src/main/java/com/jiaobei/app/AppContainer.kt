package com.jiaobei.app

import android.content.Context
import com.jiaobei.app.core.divination.TossEngine
import com.jiaobei.app.core.update.GitHubReleaseClient
import com.jiaobei.app.core.update.SemVer
import com.jiaobei.app.data.history.HistoryDatabase
import com.jiaobei.app.data.history.HistoryRepository
import com.jiaobei.app.data.settings.SettingsRepository
import com.jiaobei.app.update.UpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Hand-rolled dependency container (no DI framework). Created lazily by [JiaoBeiApp]. */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settingsRepository: SettingsRepository = SettingsRepository.create(appContext)

    private val historyDatabase: HistoryDatabase = HistoryDatabase(appContext)
    val historyRepository: HistoryRepository = HistoryRepository(historyDatabase)

    val tossEngine: TossEngine = TossEngine()

    val currentVersionName: String = BuildConfig.APP_VERSION_NAME
    val currentVersionCode: Long = BuildConfig.APP_VERSION_CODE.toLong()
    private val currentVersion: SemVer = SemVer.parse(BuildConfig.APP_VERSION_NAME) ?: SemVer(1, 0, 0)

    private val updateClient: GitHubReleaseClient =
        GitHubReleaseClient(owner = BuildConfig.UPDATE_OWNER, repo = BuildConfig.UPDATE_REPO)

    val updateManager: UpdateManager = UpdateManager(
        context = appContext,
        client = updateClient,
        currentVersion = currentVersion,
        currentVersionCode = currentVersionCode,
        scope = appScope,
    )
}