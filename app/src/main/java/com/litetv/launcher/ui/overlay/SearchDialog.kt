package com.litetv.launcher.ui.overlay

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.widget.doAfterTextChanged
import com.litetv.launcher.R
import com.litetv.launcher.core.model.TvAppItem
import com.litetv.launcher.databinding.DialogSearchBinding
import com.litetv.launcher.databinding.ItemDialogActionBinding

class SearchDialog(
    context: Context,
    private val appsProvider: () -> List<TvAppItem>,
    private val onLaunch: (TvAppItem) -> Unit,
    private val onAppActions: (TvAppItem) -> Unit,
    private val onVoiceSearch: () -> Unit
) : Dialog(context, R.style.Theme_LiteTv_OverlayDialog) {

    private lateinit var binding: DialogSearchBinding
    private val handler = Handler(Looper.getMainLooper())
    private var pendingRender: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DialogSearchBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)

        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)

        binding.btnVoiceSearch.setOnClickListener { onVoiceSearch() }
        binding.searchInput.setOnEditorActionListener { _, actionId, event ->
            val pressedEnter = event != null &&
                event.action == KeyEvent.ACTION_DOWN &&
                event.keyCode == KeyEvent.KEYCODE_ENTER
            if (actionId == EditorInfo.IME_ACTION_SEARCH || pressedEnter) {
                flushPendingRender()
                hideKeyboard()
                binding.searchResults.getChildAt(0)?.requestFocus()
                true
            } else {
                false
            }
        }
        binding.searchInput.doAfterTextChanged { text ->
            scheduleRender(text?.toString().orEmpty())
        }

        renderResults("")
        binding.searchInput.requestFocus()
    }

    override fun onStart() {
        super.onStart()
        val density = context.resources.displayMetrics.density
        window?.setLayout(
            (560 * density).toInt(),
            (context.resources.displayMetrics.heightPixels * 0.82f).toInt()
        )
    }

    override fun onStop() {
        pendingRender?.let(handler::removeCallbacks)
        pendingRender = null
        super.onStop()
    }

    fun setQueryFromVoice(query: String) {
        binding.searchInput.setText(query)
        binding.searchInput.setSelection(query.length)
    }

    private fun scheduleRender(query: String) {
        pendingRender?.let(handler::removeCallbacks)
        val runnable = Runnable { renderResults(query) }
        pendingRender = runnable
        handler.postDelayed(runnable, DEBOUNCE_MS)
    }

    private fun flushPendingRender() {
        pendingRender?.let { runnable ->
            handler.removeCallbacks(runnable)
            runnable.run()
            pendingRender = null
        }
    }

    private fun renderResults(rawQuery: String) {
        val query = rawQuery.trim()
        val results = appsProvider()
            .filter { item ->
                query.isEmpty() ||
                    item.label.contains(query, ignoreCase = true) ||
                    item.packageName.contains(query, ignoreCase = true)
            }
            .sortedWith(
                compareBy<TvAppItem>(
                    { if (query.isEmpty()) 0 else if (it.label.startsWith(query, true)) 0 else 1 },
                    { it.label.lowercase() }
                )
            )

        binding.searchResults.removeAllViews()
        val hasResults = results.isNotEmpty()
        binding.resultsScroll.visibility = if (hasResults) View.VISIBLE else View.GONE
        binding.searchEmpty.visibility = if (hasResults) View.GONE else View.VISIBLE

        results.forEach { item ->
            val row = ItemDialogActionBinding.inflate(
                LayoutInflater.from(context),
                binding.searchResults,
                false
            )
            row.itemTitle.text = item.label
            row.itemValue.text = typeLabel(item)
            row.root.contentDescription = context.getString(
                R.string.a11y_app_card,
                item.label,
                typeLabel(item)
            )
            row.root.setOnClickListener {
                dismiss()
                onLaunch(item)
            }
            row.root.setOnLongClickListener {
                dismiss()
                onAppActions(item)
                true
            }
            row.root.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_UP && keyCode == KeyEvent.KEYCODE_MENU) {
                    dismiss()
                    onAppActions(item)
                    true
                } else {
                    false
                }
            }
            binding.searchResults.addView(row.root)
        }
    }

    private fun hideKeyboard() {
        val inputMethodManager =
            context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        inputMethodManager?.hideSoftInputFromWindow(binding.searchInput.windowToken, 0)
    }

    private fun typeLabel(item: TvAppItem): String {
        return context.getString(
            when {
                item.isPinned -> R.string.app_type_pinned
                item.isLeanback -> R.string.app_type_tv
                else -> R.string.app_type_mobile
            }
        )
    }

    companion object {
        private const val DEBOUNCE_MS = 140L
    }
}
