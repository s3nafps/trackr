package com.trackr.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trackr.app.data.local.UserPrefs
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class AppStyleTest {
    @Test fun savedStyleAndBrightnessAreIndependent() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val prefs = UserPrefs(context)
        assertEquals(AppStyle.CINEMA, prefs.appStyle.first())
        prefs.setThemeMode(ThemeMode.SYSTEM)
        prefs.setAppStyle(AppStyle.SIGNAL)

        val fresh = UserPrefs(context)
        assertEquals(AppStyle.SIGNAL, fresh.appStyle.first())
        assertEquals(ThemeMode.SYSTEM, fresh.themeMode.first())
        fresh.setThemeMode(ThemeMode.LIGHT)
        assertEquals(AppStyle.SIGNAL, fresh.appStyle.first())
        fresh.setAppStyle(AppStyle.CINEMA)
        assertEquals(AppStyle.CINEMA, prefs.appStyle.first())
        assertEquals(ThemeMode.LIGHT, prefs.themeMode.first())
    }
}
