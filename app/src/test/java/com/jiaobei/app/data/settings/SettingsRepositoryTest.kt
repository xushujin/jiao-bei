package com.jiaobei.app.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRepositoryTest {

    @Test
    fun `defaults are stable when no preference file exists yet`() = runBlocking {
        val dir = Files.createTempDirectory("jiaobei-settings").toFile()
        withStore(dir) { repository ->
            assertEquals(
                AppSettings(theme = ThemeId.CINNABAR, shakeEnabled = true, hapticsEnabled = true),
                repository.settings.first(),
            )
        }
    }

    @Test
    fun `updates persist in one datastore and survive a new repository instance`() = runBlocking {
        val dir = Files.createTempDirectory("jiaobei-settings").toFile()
        withStore(dir) { repository ->
            repository.setTheme(ThemeId.LACQUER)
            repository.setShakeEnabled(false)
            repository.setHapticsEnabled(false)

            val updated = repository.settings.first()
            assertEquals(ThemeId.LACQUER, updated.theme)
            assertFalse(updated.shakeEnabled)
            assertFalse(updated.hapticsEnabled)
        }

        // Re-open the same file: values must come back without any second settings store.
        withStore(dir) { repository ->
            val reloaded = repository.settings.first()
            assertEquals(ThemeId.LACQUER, reloaded.theme)
            assertFalse(reloaded.shakeEnabled)
            assertFalse(reloaded.hapticsEnabled)
        }
    }

    @Test
    fun `unknown stored theme falls back to default`() {
        assertEquals(ThemeId.CINNABAR, ThemeId.fromStorageKey("unknown-theme"))
        assertEquals(ThemeId.CINNABAR, ThemeId.fromStorageKey(null))
        for (theme in ThemeId.entries) {
            assertEquals(theme, ThemeId.fromStorageKey(theme.storageKey))
        }
        assertTrue(ThemeId.entries.map { it.storageKey }.toSet().size == ThemeId.entries.size)
    }

    private suspend fun withStore(directory: File, block: suspend (SettingsRepository) -> Unit) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(directory, "settings.preferences_pb") },
        )
        try {
            block(SettingsRepository(dataStore))
        } finally {
            scope.cancel()
        }
    }
}