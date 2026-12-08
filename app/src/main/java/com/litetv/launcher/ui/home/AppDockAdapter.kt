package com.litetv.launcher.ui.home

import android.content.res.ColorStateList
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.litetv.launcher.R
import com.litetv.launcher.core.data.ArtworkCacheManager
import com.litetv.launcher.core.model.TvAppItem
import com.litetv.launcher.databinding.ItemAppCardBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class AppDockAdapter(
    private val scope: CoroutineScope,
    private val artworkCacheManager: ArtworkCacheManager,
    private val isGrid: Boolean = false,
    private val onAppClick: (TvAppItem) -> Unit,
    private val onAppLongPressOrMenu: (TvAppItem) -> Unit,
    private val onAppAccessibilityAction: (TvAppItem, Int) -> Unit,
    private val onAppFocused: (TvAppItem, Int, Int) -> Unit
) : ListAdapter<TvAppItem, AppDockAdapter.AppCardViewHolder>(DiffCallback) {

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long {
        val item = getItem(position)
        return (item.packageName + "/" + item.activityName).hashCode().toLong()
    }

    private val focusInterpolator = OvershootInterpolator(0.9f)

    var accentColor: Int = DEFAULT_CARD_ACCENT

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppCardViewHolder {
        val binding = ItemAppCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        if (isGrid) {
            val res = parent.context.resources
            val spaceH = res.getDimensionPixelSize(R.dimen.grid_card_spacing_horizontal)
            val spaceV = res.getDimensionPixelSize(R.dimen.grid_card_spacing_vertical)
            val totalW = (parent.width - parent.paddingLeft - parent.paddingRight).takeIf { it > 0 }
                ?: (res.displayMetrics.widthPixels - res.getDimensionPixelSize(R.dimen.overscan_horizontal) * 2)
            val span = ((parent as? RecyclerView)?.layoutManager as? GridLayoutManager)?.spanCount ?: 4
            val cardW = ((totalW - spaceH * (span - 1)) / span).coerceAtLeast(1)
            val cardH = (cardW * 9f / 16f).roundToInt()
            binding.cardFrame.layoutParams = binding.cardFrame.layoutParams.apply {
                width = cardW
                height = cardH
            }
            binding.cardLabel.layoutParams = binding.cardLabel.layoutParams.apply {
                width = cardW
            }
            (binding.root.layoutParams as? ViewGroup.MarginLayoutParams)?.apply {
                marginEnd = 0
                bottomMargin = spaceV
            }
        }
        return AppCardViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AppCardViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onViewRecycled(holder: AppCardViewHolder) {
        holder.cancelVisualLoad()
        super.onViewRecycled(holder)
    }

    inner class AppCardViewHolder(
        private val binding: ItemAppCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private var visualJob: Job? = null
        private var currentItem: TvAppItem? = null
        private var ambientColor: Int = DEFAULT_CARD_ACCENT

        init {
            val radiusPx = binding.root.resources.getDimension(R.dimen.card_corner_radius)
            binding.cardFrame.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
                }
            }
            binding.cardFrame.clipToOutline = true

            binding.root.setOnClickListener {
                currentItem?.let(onAppClick)
            }

            binding.root.setOnLongClickListener {
                currentItem?.let(onAppLongPressOrMenu)
                true
            }

            ViewCompat.setAccessibilityDelegate(
                binding.root,
                object : AccessibilityDelegateCompat() {
                    override fun onInitializeAccessibilityNodeInfo(
                        host: View,
                        info: AccessibilityNodeInfoCompat
                    ) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        val item = currentItem ?: return
                        val ctx = host.context
                        val pinLabel = ctx.getString(
                            if (item.isPinned) R.string.action_unpin else R.string.action_pin
                        )
                        info.addAction(
                            AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                                ACTION_PIN,
                                pinLabel
                            )
                        )
                        info.addAction(
                            AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                                ACTION_HIDE,
                                ctx.getString(R.string.action_hide)
                            )
                        )
                        info.addAction(
                            AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                                ACTION_INFO,
                                ctx.getString(R.string.action_app_info)
                            )
                        )
                    }

                    override fun performAccessibilityAction(
                        host: View,
                        action: Int,
                        args: Bundle?
                    ): Boolean {
                        val item = currentItem
                        if (item != null && action == ACTION_PIN) {
                            onAppAccessibilityAction(item, ACTION_PIN)
                            return true
                        }
                        if (item != null && action == ACTION_HIDE) {
                            onAppAccessibilityAction(item, ACTION_HIDE)
                            return true
                        }
                        if (item != null && action == ACTION_INFO) {
                            onAppAccessibilityAction(item, ACTION_INFO)
                            return true
                        }
                        return super.performAccessibilityAction(host, action, args)
                    }
                }
            )

            binding.root.setOnKeyListener { _, keyCode, event ->
                when {
                    event.action == KeyEvent.ACTION_DOWN &&
                        event.repeatCount == 0 &&
                        (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) -> {
                        binding.root.animate().cancel()
                        binding.root.animate()
                            .scaleX(1.03f)
                            .scaleY(1.03f)
                            .setDuration(70L)
                            .start()
                        false
                    }
                    event.action == KeyEvent.ACTION_UP &&
                        (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) -> {
                        val targetScale = if (binding.root.isFocused) 1.10f else 1.0f
                        binding.root.animate().cancel()
                        binding.root.animate()
                            .scaleX(targetScale)
                            .scaleY(targetScale)
                            .setDuration(100L)
                            .setInterpolator(focusInterpolator)
                            .start()
                        false
                    }
                    event.action == KeyEvent.ACTION_UP && keyCode == KeyEvent.KEYCODE_MENU -> {
                        currentItem?.let(onAppLongPressOrMenu)
                        true
                    }
                    event.action == KeyEvent.ACTION_DOWN &&
                        (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) -> {
                        handleWrap(keyCode)
                    }
                    else -> false
                }
            }

            binding.root.setOnFocusChangeListener { _, hasFocus ->
                applyFocusState(hasFocus, animate = true)
                if (hasFocus) {
                    val pos = bindingAdapterPosition
                    val item = currentItem
                    if (pos != RecyclerView.NO_POSITION && item != null) {
                        onAppFocused(item, pos, ambientColor)
                    }
                }
            }
        }

        fun bind(item: TvAppItem) {
            currentItem = item
            ambientColor = DEFAULT_CARD_ACCENT
            binding.cardLabel.text = item.label
            val ctx = binding.root.context
            val typeRes = when {
                item.isPinned -> R.string.app_type_pinned
                item.isLeanback -> R.string.app_type_tv
                else -> R.string.app_type_mobile
            }
            binding.root.contentDescription = ctx.getString(
                R.string.a11y_app_card,
                item.label,
                ctx.getString(typeRes)
            )
            binding.pinBadge.visibility = if (item.isPinned) View.VISIBLE else View.GONE
            applyFocusState(binding.root.isFocused, animate = false)

            visualJob?.cancel()
            binding.cardBanner.setImageBitmap(null)
            binding.cardIcon.setImageBitmap(null)
            binding.iconFallbackContainer.visibility = View.GONE

            visualJob = scope.launch {
                val visual = artworkCacheManager.loadAppVisual(item) ?: return@launch
                if (currentItem?.packageName != item.packageName) return@launch

                ambientColor = visual.ambientColor
                if (visual.isBanner) {
                    binding.iconFallbackContainer.visibility = View.GONE
                    binding.cardBanner.visibility = View.VISIBLE
                    binding.cardBanner.setImageBitmap(visual.bitmap)
                } else {
                    binding.cardBanner.visibility = View.GONE
                    binding.iconFallbackContainer.visibility = View.VISIBLE
                    binding.cardIcon.setImageBitmap(visual.bitmap)
                    binding.iconFallbackContainer.background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(
                            ColorUtils.setAlphaComponent(visual.ambientColor, 220),
                            0xFF101522.toInt()
                        )
                    )
                }

                if (binding.root.isFocused) {
                    val pos = bindingAdapterPosition
                    if (pos != RecyclerView.NO_POSITION) {
                        onAppFocused(item, pos, ambientColor)
                    }
                }
            }
        }

        fun cancelVisualLoad() {
            visualJob?.cancel()
            visualJob = null
        }

        fun refreshAccent() {
            applyFocusState(binding.root.isFocused, animate = false)
        }

        private fun handleWrap(keyCode: Int): Boolean {
            if (isGrid) return false
            val recyclerView = binding.root.parent as? RecyclerView ?: return false
            val position = bindingAdapterPosition
            if (position == RecyclerView.NO_POSITION || itemCount <= 1) return false

            val target = when {
                keyCode == KeyEvent.KEYCODE_DPAD_LEFT && position == 0 -> itemCount - 1
                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && position == itemCount - 1 -> 0
                else -> return false
            }

            recyclerView.scrollToPosition(target)
            recyclerView.post {
                recyclerView.findViewHolderForAdapterPosition(target)
                    ?.itemView
                    ?.requestFocus()
            }
            return true
        }

        private fun applyFocusState(hasFocus: Boolean, animate: Boolean) {
            val scale = if (hasFocus) 1.10f else 1.0f
            val liftPx = if (hasFocus) -5f * binding.root.resources.displayMetrics.density else 0f
            val z = if (hasFocus) 28f else 0f
            val specularAlpha = if (hasFocus) 1f else 0f
            val labelAlpha = if (hasFocus) 1.0f else 0.0f
            val ctx = binding.root.context

            binding.cardBorder.setBackgroundResource(
                if (hasFocus) R.drawable.bg_card_focused else R.drawable.bg_card_unfocused
            )
            binding.cardBorder.backgroundTintList = null
            binding.cardLabel.setTextColor(
                ContextCompat.getColor(
                    ctx,
                    if (hasFocus) R.color.text_primary else R.color.text_secondary
                )
            )

            if (animate) {
                binding.root.animate().cancel()
                binding.root.animate()
                    .scaleX(scale)
                    .scaleY(scale)
                    .translationY(liftPx)
                    .translationZ(z)
                    .setDuration(150L)
                    .setInterpolator(focusInterpolator)
                    .start()
                binding.cardSpecular.animate().cancel()
                binding.cardSpecular.animate()
                    .alpha(specularAlpha)
                    .setDuration(150L)
                    .start()
                binding.cardLabel.animate().cancel()
                binding.cardLabel.animate()
                    .alpha(labelAlpha)
                    .setDuration(150L)
                    .start()
            } else {
                binding.root.scaleX = scale
                binding.root.scaleY = scale
                binding.root.translationY = liftPx
                binding.root.translationZ = z
                binding.cardSpecular.alpha = specularAlpha
                binding.cardLabel.alpha = labelAlpha
            }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<TvAppItem>() {
        override fun areItemsTheSame(oldItem: TvAppItem, newItem: TvAppItem): Boolean {
            return oldItem.packageName == newItem.packageName &&
                oldItem.activityName == newItem.activityName
        }

        override fun areContentsTheSame(oldItem: TvAppItem, newItem: TvAppItem): Boolean {
            return oldItem == newItem
        }
    }

    companion object {
        const val ACTION_PIN = 1
        const val ACTION_HIDE = 2
        const val ACTION_INFO = 3
        private const val DEFAULT_CARD_ACCENT = 0xFF1A4B8C.toInt()
    }
}
