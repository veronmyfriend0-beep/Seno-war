package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.i18n.AppLanguage

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("SENO", appName)
  }

  @Test
  fun `default settings use Arabic and High graphics`() {
    val defaults = GameSettings()
    assertEquals(AppLanguage.AR, defaults.language)
    assertEquals(GraphicsQuality.HIGH, defaults.graphicsQuality)
  }
}
