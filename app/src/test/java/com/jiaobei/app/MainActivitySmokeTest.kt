package com.jiaobei.app

import android.os.Looper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Smoke test: real Application + MainActivity + ViewModel + AppContainer + Compose root
 * under Robolectric. It does not replace on-device verification of sensors or installer.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivitySmokeTest {
    @Test
    fun mainActivityStartsAndStopsWithoutCrashing() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        assertNotNull(activity)
        assertNotNull((activity.application as JiaoBeiApp).container)
        assertEquals("筊杯", activity.getString(R.string.app_name))
        assertEquals("筊杯", activity.applicationInfo.loadLabel(activity.packageManager).toString())
        controller.pause().stop().destroy()
    }
}