package com.litetv.launcher.core.data

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.graphics.scale
import com.litetv.launcher.core.model.ArtworkPreset
import com.litetv.launcher.core.model.TvAppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ArtworkCacheManager(private val context: Context) {

    data class AppVisual(
        val bitmap: Bitmap,
        val isBanner: Boolean,
        val ambientColor: Int
    )

    private val packageManager: PackageManager = context.packageManager
    private val diskCacheDir: File = File(context.filesDir, "artwork_cache").apply { mkdirs() }

    private val cardCache: LruCache<String, AppVisual>
    private val backdropCache: LruCache<String, Bitmap>
    private val defaultIconSignature: Bitmap by lazy {
        drawableToBoundedBitmap(packageManager.defaultActivityIcon, 24, 24)
    }

    init {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memClassBytes = (am?.memoryClass ?: 128) * 1024 * 1024
        val cardBudgetKb = min(memClassBytes / 10, 14 * 1024 * 1024) / 1024
        cardCache = object : LruCache<String, AppVisual>(cardBudgetKb) {
            override fun sizeOf(key: String, value: AppVisual): Int {
                return (value.bitmap.allocationByteCount / 1024).coerceAtLeast(1)
            }
        }
        backdropCache = object : LruCache<String, Bitmap>(6 * 1024) {
            override fun sizeOf(key: String, value: Bitmap): Int {
                return (value.allocationByteCount / 1024).coerceAtLeast(1)
            }
        }
    }

    suspend fun loadAppVisual(item: TvAppItem): AppVisual? = withContext(Dispatchers.IO) {
        val cacheKey = "${item.packageName}/${item.activityName}"
        cardCache.get(cacheKey)?.let { return@withContext it }

        val bannerDrawable = if (item.hasBanner) {
            runCatching {
                packageManager.getActivityBanner(item.componentName)
                    ?: packageManager.getApplicationBanner(item.packageName)
            }.getOrNull()
        } else {
            null
        }

        val iconDrawable = if (bannerDrawable == null) {
            runCatching { packageManager.getActivityIcon(item.componentName) }.getOrNull()
                ?: runCatching { packageManager.getApplicationIcon(item.packageName) }.getOrNull()
        } else {
            null
        }

        val isBanner = bannerDrawable != null
        val sourceDrawable = bannerDrawable ?: iconDrawable

        val visual = if (sourceDrawable == null) {
            createMonogramVisual(item)
        } else {
            val targetW = if (isBanner) 456 else 128
            val targetH = if (isBanner) 256 else 128
            val bitmap = drawableToBoundedBitmap(sourceDrawable, targetW, targetH)
            if (!isBanner && isDefaultSystemIcon(item, sourceDrawable, bitmap)) {
                createMonogramVisual(item)
            } else {
                AppVisual(
                    bitmap = bitmap,
                    isBanner = isBanner,
                    ambientColor = sampleAmbientColor(bitmap)
                )
            }
        }
        cardCache.put(cacheKey, visual)
        visual
    }

    suspend fun loadBackdropBitmap(preset: ArtworkPreset): Bitmap? {
        return loadDrawableBackdrop(preset.id, preset.drawableRes)
    }

    suspend fun loadDrawableBackdrop(
        cacheKey: String,
        @DrawableRes drawableRes: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        backdropCache.get(cacheKey)?.let { return@withContext it }

        // Stable key avoids stale cache files when drawable resource IDs change across builds
        val cachedFile = File(diskCacheDir, "backdrop_${cacheKey}.rgb565.png")
        val decoded = if (cachedFile.exists()) {
            decodeSampledFile(cachedFile, 1280, 720)
        } else {
            decodeSampledResource(drawableRes, 1280, 720)?.also { bmp ->
                runCatching {
                    FileOutputStream(cachedFile).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
                    }
                }
            }
        }

        if (decoded != null) {
            backdropCache.put(cacheKey, decoded)
        }
        decoded
    }

    fun invalidatePackage(packageName: String) {
        val prefix = "$packageName/"
        val keys = cardCache.snapshot().keys
        for (key in keys) {
            if (key.startsWith(prefix)) {
                cardCache.remove(key)
            }
        }
    }

    fun clearMemoryCaches() {
        cardCache.evictAll()
        backdropCache.evictAll()
    }

    private fun drawableToBoundedBitmap(drawable: Drawable, maxWidth: Int, maxHeight: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= maxWidth && src.height <= maxHeight) {
                return src
            }
            val scale = min(maxWidth.toFloat() / src.width, maxHeight.toFloat() / src.height)
            val w = max(1, (src.width * scale).roundToInt())
            val h = max(1, (src.height * scale).roundToInt())
            return src.scale(w, h)
        }

        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxWidth
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxHeight
        val scale = min(1f, min(maxWidth.toFloat() / intrinsicW, maxHeight.toFloat() / intrinsicH))
        val w = max(1, (intrinsicW * scale).roundToInt())
        val h = max(1, (intrinsicH * scale).roundToInt())

        val bitmap = createBitmap(w, h)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bitmap
    }

    private fun decodeSampledResource(@DrawableRes resId: Int, reqW: Int, reqH: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        opts.inSampleSize = calculateInSampleSize(opts, reqW, reqH)
        opts.inJustDecodeBounds = false
        opts.inPreferredConfig = Bitmap.Config.RGB_565
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    private fun decodeSampledFile(file: File, reqW: Int, reqH: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        opts.inSampleSize = calculateInSampleSize(opts, reqW, reqH)
        opts.inJustDecodeBounds = false
        opts.inPreferredConfig = Bitmap.Config.RGB_565
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun calculateInSampleSize(opts: BitmapFactory.Options, reqW: Int, reqH: Int): Int {
        val height = opts.outHeight
        val width = opts.outWidth
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun sampleAmbientColor(bitmap: Bitmap): Int {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return DEFAULT_AMBIENT

        val stepX = max(1, w / 8)
        val stepY = max(1, h / 8)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L

        var y = stepY / 2
        while (y < h) {
            var x = stepX / 2
            while (x < w) {
                val pixel = bitmap[x, y]
                val alpha = Color.alpha(pixel)
                if (alpha > 128) {
                    val r = Color.red(pixel)
                    val g = Color.green(pixel)
                    val b = Color.blue(pixel)
                    // Skip near-white or near-black pixels so accent tint reflects brand color
                    val maxC = max(r, max(g, b))
                    val minC = min(r, min(g, b))
                    val spread = maxC - minC
                    val weight = if (spread > 28) 3L else 1L
                    if (maxC < 245 && maxC > 18) {
                        rSum += r * weight
                        gSum += g * weight
                        bSum += b * weight
                        count += weight
                    }
                }
                x += stepX
            }
            y += stepY
        }

        if (count == 0L) return DEFAULT_AMBIENT

        val hsv = FloatArray(3)
        Color.RGBToHSV(
            (rSum / count).toInt().coerceIn(0, 255),
            (gSum / count).toInt().coerceIn(0, 255),
            (bSum / count).toInt().coerceIn(0, 255),
            hsv
        )
        // Clamp into rich dark tvOS ambient luminance & controlled saturation
        hsv[1] = hsv[1].coerceIn(0.28f, 0.72f)
        hsv[2] = hsv[2].coerceIn(0.22f, 0.44f)
        return Color.HSVToColor(hsv)
    }

    private fun isDefaultSystemIcon(
        item: TvAppItem,
        sourceDrawable: Drawable,
        bitmap: Bitmap
    ): Boolean {
        val noDeclaredIcon = runCatching {
            val info = packageManager.getActivityInfo(item.componentName, 0)
            info.icon == 0 && info.applicationInfo.icon == 0
        }.getOrDefault(false)
        if (noDeclaredIcon) return true

        val defaultDrawable = packageManager.defaultActivityIcon
        if (sourceDrawable.constantState != null &&
            sourceDrawable.constantState == defaultDrawable.constantState
        ) {
            return true
        }

        return runCatching {
            val probe = bitmap.scale(24, 24)
            val sig = defaultIconSignature
            var diffSum = 0L
            val total = 24 * 24 * 3
            for (y in 0 until 24) {
                for (x in 0 until 24) {
                    val p1 = probe[x, y]
                    val p2 = sig[x, y]
                    diffSum += abs(Color.red(p1) - Color.red(p2))
                    diffSum += abs(Color.green(p1) - Color.green(p2))
                    diffSum += abs(Color.blue(p1) - Color.blue(p2))
                }
            }
            (diffSum / total) <= 12L
        }.getOrDefault(false)
    }

    private fun createMonogramVisual(item: TvAppItem): AppVisual {
        val size = 128
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)

        val rect = RectF(6f, 6f, size - 6f, size - 6f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x26FFFFFF
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x40FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(rect, 30f, 30f, fillPaint)
        canvas.drawRoundRect(rect, 30f, 30f, strokePaint)

        val monogram = monogramForLabel(item.label)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xF2FFFFFF.toInt()
            textSize = if (monogram.length > 1) 44f else 50f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val textY = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(monogram, size / 2f, textY, textPaint)

        val accent = FALLBACK_PALETTE[abs(item.packageName.hashCode()) % FALLBACK_PALETTE.size]
        return AppVisual(
            bitmap = bitmap,
            isBanner = false,
            ambientColor = accent
        )
    }

    private fun monogramForLabel(label: String): String {
        val words = label.trim()
            .split(Regex("[\\s._-]+"))
            .filter { it.isNotEmpty() }
        return when {
            words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase()
            words.size == 1 -> words[0].take(2).uppercase()
            else -> "TV"
        }
    }

    companion object {
        private const val DEFAULT_AMBIENT = 0xFF1A4B8C.toInt()
        private val FALLBACK_PALETTE = intArrayOf(
            0xFF284B7E.toInt(),
            0xFF235D63.toInt(),
            0xFF473B7B.toInt(),
            0xFF5D3A58.toInt(),
            0xFF36454F.toInt(),
            0xFF2B5876.toInt()
        )
    }
}
