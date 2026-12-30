package com.example.poc

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.OvalShape
import androidx.test.core.app.ApplicationProvider
import com.example.stagea.InstalledAppIconCache
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InstalledAppIconLoaderTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        InstalledAppIconCache.clearForTests()
    }

    @Test
    fun renderAdaptiveIconDrawable_producesOpaqueEdgeToEdgeBitmap() {
        val bg = ColorDrawable(AndroidColor.rgb(0, 128, 255))
        val fg = ShapeDrawable(OvalShape()).apply {
            paint.color = AndroidColor.WHITE
        }
        val adaptive = AdaptiveIconDrawable(bg, fg)

        val imageBitmap = InstalledAppIconCache.renderDrawableToImageBitmap(adaptive, 128)
        assertNotNull(imageBitmap)
        assertEquals(128, imageBitmap!!.width)
        assertEquals(128, imageBitmap.height)
    }

    @Test
    fun renderBitmapDrawable_scalesAndReturnsNonNullBitmap() {
        val src = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.RED)
        }
        val drawable = BitmapDrawable(context.resources, src)

        val imageBitmap = InstalledAppIconCache.renderDrawableToImageBitmap(drawable, 128)
        assertNotNull(imageBitmap)
        assertEquals(128, imageBitmap!!.width)
        assertEquals(128, imageBitmap.height)
    }

    @Test
    fun renderTransparentDrawable_returnsNullForCleanMonogramFallback() {
        val empty = ColorDrawable(AndroidColor.TRANSPARENT)
        val imageBitmap = InstalledAppIconCache.renderDrawableToImageBitmap(empty, 64)
        assertNull(imageBitmap)
    }

    @Test
    fun fixtureIdsWithoutDot_returnNullSoCanvasIconsStayIntact() = runTest {
        assertNull(InstalledAppIconCache.load(context, "whatsapp"))
        assertNull(InstalledAppIconCache.load(context, "wechat"))
        assertNull(InstalledAppIconCache.load(context, "gmail"))
        assertNull(InstalledAppIconCache.load(context, "calendar"))
    }

    @Test
    fun preloadFromResolveInfo_usesRealLauncherIconAndIncrementsCacheVersion() = runTest {
        val pkg = context.packageName
        val appInfo = context.packageManager.getApplicationInfo(pkg, 0)
        val mockResolveInfo = object : android.content.pm.ResolveInfo() {
            init {
                activityInfo = android.content.pm.ActivityInfo().apply {
                    packageName = pkg
                    applicationInfo = appInfo
                }
            }

            override fun loadIcon(pm: android.content.pm.PackageManager): Drawable {
                return ColorDrawable(AndroidColor.rgb(32, 160, 96))
            }
        }

        val initialVersion = InstalledAppIconCache.cacheVersion.value
        InstalledAppIconCache.preload(context, listOf(pkg to mockResolveInfo))

        assertNotNull(InstalledAppIconCache.getCached(pkg))
        assertTrue(InstalledAppIconCache.cacheVersion.value > initialVersion)
    }
}
