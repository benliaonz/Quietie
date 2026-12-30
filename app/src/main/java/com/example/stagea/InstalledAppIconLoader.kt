package com.example.stagea

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * In-memory LRU cache for real Android launcher icons fetched via PackageManager.
 * Uses launcher ResolveInfo first (matching home-screen icons and `<queries>` visibility),
 * falls back cleanly to activity/application icon APIs, and safely converts HARDWARE or
 * AdaptiveIconDrawable assets into crisp edge-to-edge ARGB_8888 bitmaps.
 */
object InstalledAppIconCache {
    private const val TAG = "QuietieAppIcons"
    private const val MAX_CACHED_ICONS = 160
    private const val ICON_PX = 128
    private const val PRELOAD_COUNT = 20

    private val bitmaps = LruCache<String, ImageBitmap>(MAX_CACHED_ICONS)
    private val launcherInfos = ConcurrentHashMap<String, ResolveInfo>()
    private val _cacheVersion = MutableStateFlow(0)
    val cacheVersion: StateFlow<Int> = _cacheVersion.asStateFlow()

    fun getCached(packageName: String): ImageBitmap? = bitmaps.get(packageName)

    fun registerLauncherApps(apps: List<Pair<String, ResolveInfo?>>) {
        apps.forEach { (pkg, info) ->
            if (pkg.isNotBlank() && info != null) {
                launcherInfos[pkg] = info
            }
        }
    }

    /**
     * Registers discovered launcher ResolveInfos and eagerly decodes the first visible icons
     * off the main thread so onboarding and Add Apps screens show real icons immediately.
     */
    suspend fun preload(context: Context, apps: List<Pair<String, ResolveInfo?>>) {
        registerLauncherApps(apps)
        if (apps.isEmpty()) return
        withContext(Dispatchers.IO) {
            var loadedAny = false
            for ((pkg, info) in apps.take(PRELOAD_COUNT)) {
                if (pkg.isBlank() || '.' !in pkg) continue
                if (bitmaps.get(pkg) != null) continue
                val bitmap = loadIconBitmap(context, pkg, info)
                if (bitmap != null) {
                    bitmaps.put(pkg, bitmap)
                    loadedAny = true
                }
            }
            if (loadedAny) {
                _cacheVersion.value += 1
            }
        }
    }

    suspend fun load(context: Context, packageName: String): ImageBitmap? {
        if (packageName.isBlank() || '.' !in packageName) return null
        bitmaps.get(packageName)?.let { return it }

        return withContext(Dispatchers.IO) {
            bitmaps.get(packageName)?.let { return@withContext it }
            val loaded = loadIconBitmap(context, packageName, launcherInfos[packageName])
            if (loaded != null) {
                bitmaps.put(packageName, loaded)
                _cacheVersion.value += 1
            }
            loaded
        }
    }

    internal fun clearForTests() {
        bitmaps.evictAll()
        launcherInfos.clear()
        _cacheVersion.value = 0
    }

    internal fun loadIconBitmap(
        context: Context,
        packageName: String,
        cachedResolveInfo: ResolveInfo? = null,
    ): ImageBitmap? {
        val pm = context.packageManager
        val drawable = resolveDrawable(pm, packageName, cachedResolveInfo) ?: return null
        return runCatching {
            renderDrawableToImageBitmap(drawable, ICON_PX)
        }.onFailure { err ->
            Log.w(TAG, "Failed to render icon for $packageName (${drawable.javaClass.simpleName})", err)
        }.getOrNull()
    }

    private fun resolveDrawable(
        pm: PackageManager,
        packageName: String,
        cachedResolveInfo: ResolveInfo?,
    ): Drawable? {
        // 1. Exact launcher ResolveInfo from our <queries>-backed discovery pass
        if (cachedResolveInfo != null) {
            val fromCached = runCatching { cachedResolveInfo.loadIcon(pm) }
                .onFailure { Log.w(TAG, "loadIcon(ResolveInfo) failed for $packageName", it) }
                .getOrNull()
            if (fromCached != null) return fromCached
        }

        // 2. Targeted launcher query for this package (handles activity/activity-alias icons)
        val fromLauncherQuery = runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(packageName)
            }
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            val match = resolved.firstOrNull()
            if (match != null) {
                launcherInfos[packageName] = match
                match.loadIcon(pm)
            } else {
                null
            }
        }.onFailure {
            Log.w(TAG, "queryIntentActivities icon lookup failed for $packageName", it)
        }.getOrNull()
        if (fromLauncherQuery != null) return fromLauncherQuery

        // 3. Launch intent activity icon fallback
        val fromLaunchIntent = runCatching {
            pm.getLaunchIntentForPackage(packageName)?.let { pm.getActivityIcon(it) }
        }.onFailure {
            Log.w(TAG, "getActivityIcon fallback failed for $packageName", it)
        }.getOrNull()
        if (fromLaunchIntent != null) return fromLaunchIntent

        // 4. Standard application icon fallback
        return runCatching {
            pm.getApplicationIcon(packageName)
        }.onFailure {
            Log.w(TAG, "getApplicationIcon fallback failed for $packageName", it)
        }.getOrNull()
    }

    internal fun renderDrawableToImageBitmap(drawable: Drawable, sizePx: Int): ImageBitmap? {
        val safeDrawable = drawable.mutate()

        // Fast path for BitmapDrawable (safely converts HARDWARE bitmaps if an OEM returns one)
        if (safeDrawable is BitmapDrawable) {
            val src = safeDrawable.bitmap
            if (src != null && !src.isRecycled && src.width > 0 && src.height > 0) {
                val software = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    src.config == Bitmap.Config.HARDWARE
                ) {
                    src.copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    src
                }
                if (software != null) {
                    val scaled = if (software.width != sizePx || software.height != sizePx) {
                        Bitmap.createScaledBitmap(software, sizePx, sizePx, true)
                    } else {
                        software
                    }
                    return scaled.asImageBitmap()
                }
            }
        }

        // Edge-to-edge AdaptiveIconDrawable rendering (72dp safe viewport inside 108dp canvas)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && safeDrawable is AdaptiveIconDrawable) {
            val bg = safeDrawable.background
            val fg = safeDrawable.foreground
            if (bg != null || fg != null) {
                val adaptiveResult = runCatching {
                    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    val bleed = (sizePx * 0.25f).toInt()
                    bg?.let {
                        val layer = it.mutate()
                        layer.setBounds(-bleed, -bleed, sizePx + bleed, sizePx + bleed)
                        layer.draw(canvas)
                    }
                    fg?.let {
                        val layer = it.mutate()
                        layer.setBounds(-bleed, -bleed, sizePx + bleed, sizePx + bleed)
                        layer.draw(canvas)
                    }
                    bitmap.takeIf { hasVisiblePixels(it) }?.asImageBitmap()
                }.getOrNull()
                if (adaptiveResult != null) return adaptiveResult
            }
        }

        // Generic full-bounds draw fallback
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        safeDrawable.setBounds(0, 0, sizePx, sizePx)
        safeDrawable.draw(canvas)
        return bitmap.takeIf { hasVisiblePixels(it) }?.asImageBitmap()
    }

    private fun hasVisiblePixels(bitmap: Bitmap): Boolean {
        val step = (bitmap.width / 8).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                if ((bitmap.getPixel(x, y) ushr 24) > 0) return true
                x += step
            }
            y += step
        }
        return false
    }
}

/**
 * Resolves and caches the real installed launcher icon for [packageName] off the main thread.
 * Returns null for non-package fixture IDs or unavailable icons so callers fall back cleanly.
 */
@Composable
fun rememberInstalledAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    val cacheVersion by InstalledAppIconCache.cacheVersion.collectAsStateWithLifecycle()
    val validPackage = packageName.isNotBlank() && '.' in packageName
    val cached = if (validPackage && cacheVersion >= 0) {
        InstalledAppIconCache.getCached(packageName)
    } else {
        null
    }
    val icon by produceState<ImageBitmap?>(
        initialValue = cached,
        key1 = packageName,
        key2 = validPackage,
    ) {
        if (validPackage && value == null) {
            value = InstalledAppIconCache.load(context.applicationContext ?: context, packageName)
        }
    }
    return cached ?: icon
}
