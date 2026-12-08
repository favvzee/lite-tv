package com.litetv.launcher.ui.home

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.graphics.ColorUtils
import com.litetv.launcher.R

class AdaptiveBackdropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val primaryArtwork: ImageView
    private val secondaryArtwork: ImageView
    private val ambientTintLayer: View
    private val vignetteOverlay: View

    private val ambientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        gradientType = GradientDrawable.RADIAL_GRADIENT
        setGradientCenter(0.68f, 0.25f)
        colors = intArrayOf(ColorUtils.setAlphaComponent(0xFF1A4B8C.toInt(), 120), Color.TRANSPARENT)
    }

    private var currentPresetRes: Int = 0
    private var currentTintColor: Int = 0xFF1A4B8C.toInt()
    private var tintAnimator: ValueAnimator? = null
    private var tintEnabled: Boolean = true
    private var showingPrimary = true

    init {
        primaryArtwork = ImageView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 1f
        }
        secondaryArtwork = ImageView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0f
        }
        ambientTintLayer = View(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            background = ambientDrawable
            alpha = 1f
        }
        vignetteOverlay = View(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            setBackgroundResource(R.drawable.bg_vignette_overlay)
        }

        addView(primaryArtwork)
        addView(secondaryArtwork)
        addView(ambientTintLayer)
        addView(vignetteOverlay)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            ambientDrawable.gradientRadius = w * 0.72f
        }
    }

    fun setStaticArtwork(presetRes: Int, bitmap: Bitmap?) {
        if (bitmap == null) return
        if (currentPresetRes == 0) {
            currentPresetRes = presetRes
            primaryArtwork.setImageBitmap(bitmap)
            primaryArtwork.alpha = 1f
            secondaryArtwork.alpha = 0f
            showingPrimary = true
            return
        }
        if (currentPresetRes == presetRes) return
        currentPresetRes = presetRes

        if (showingPrimary) {
            secondaryArtwork.setImageBitmap(bitmap)
            secondaryArtwork.animate().cancel()
            primaryArtwork.animate().cancel()
            secondaryArtwork.alpha = 0f
            secondaryArtwork.animate().alpha(1f).setDuration(320L).start()
            primaryArtwork.animate().alpha(0f).setDuration(320L).start()
        } else {
            primaryArtwork.setImageBitmap(bitmap)
            primaryArtwork.animate().cancel()
            secondaryArtwork.animate().cancel()
            primaryArtwork.alpha = 0f
            primaryArtwork.animate().alpha(1f).setDuration(320L).start()
            secondaryArtwork.animate().alpha(0f).setDuration(320L).start()
        }
        showingPrimary = !showingPrimary
    }

    fun setAmbientTintEnabled(enabled: Boolean) {
        if (tintEnabled == enabled) return
        tintEnabled = enabled
        ambientTintLayer.animate().cancel()
        ambientTintLayer.animate()
            .alpha(if (enabled) 1f else 0f)
            .setDuration(220L)
            .start()
    }

    fun setVignetteAlpha(alpha: Float) {
        vignetteOverlay.alpha = alpha.coerceIn(0f, 1f)
    }

    fun setBaseTint(color: Int) {
        currentTintColor = color
        tintAnimator?.cancel()
        applyTintColor(color)
    }

    fun animateAmbientColor(targetColor: Int) {
        if (targetColor == currentTintColor) return
        val startColor = currentTintColor
        currentTintColor = targetColor
        tintAnimator?.cancel()
        tintAnimator = ValueAnimator.ofArgb(startColor, targetColor).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                applyTintColor(anim.animatedValue as Int)
            }
            start()
        }
    }

    private fun applyTintColor(color: Int) {
        ambientDrawable.colors = intArrayOf(
            ColorUtils.setAlphaComponent(color, 138),
            ColorUtils.setAlphaComponent(color, 42),
            Color.TRANSPARENT
        )
    }

    override fun onDetachedFromWindow() {
        tintAnimator?.cancel()
        super.onDetachedFromWindow()
    }
}
