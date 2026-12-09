package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name is My Hisab and app requests no internet permission`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("My Hisab", context.getString(R.string.app_name))

    val pkgInfo =
      context.packageManager.getPackageInfo(
        context.packageName,
        PackageManager.GET_PERMISSIONS,
      )
    val requested = pkgInfo.requestedPermissions?.toList().orEmpty()
    assertFalse("Offline app must not request INTERNET", requested.contains(android.Manifest.permission.INTERNET))
  }
}
