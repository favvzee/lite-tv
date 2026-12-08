package com.litetv.launcher.ui.overlay

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import com.litetv.launcher.R
import com.litetv.launcher.databinding.DialogListChoiceBinding
import com.litetv.launcher.databinding.ItemDialogActionBinding

class ListChoiceDialog(
    context: Context,
    private val title: String,
    private val subtitle: String?,
    private val choices: List<Choice>,
    private val selectedId: String?,
    private val onSelect: (String) -> Unit
) : Dialog(context, R.style.Theme_LiteTv_OverlayDialog) {

    data class Choice(
        val id: String,
        val title: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = DialogListChoiceBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)

        binding.dialogTitle.text = title
        if (subtitle.isNullOrBlank()) {
            binding.dialogSubtitle.visibility = android.view.View.GONE
        } else {
            binding.dialogSubtitle.text = subtitle
        }

        choices.forEach { choice ->
            val row = ItemDialogActionBinding.inflate(
                LayoutInflater.from(context),
                binding.choiceList,
                false
            )
            row.itemTitle.text = choice.title
            row.itemValue.text = if (choice.id == selectedId) {
                context.getString(R.string.selected)
            } else {
                ""
            }
            row.root.tag = choice.id
            row.root.setOnClickListener {
                dismiss()
                onSelect(choice.id)
            }
            binding.choiceList.addView(row.root)
        }

        val focusTarget = binding.choiceList.children()
            .firstOrNull { it.tag == selectedId }
            ?: binding.choiceList.getChildAt(0)
        binding.choiceList.post { focusTarget?.requestFocus() }
    }

    override fun onStart() {
        super.onStart()
        val density = context.resources.displayMetrics.density
        val width = (520 * density).toInt()
        val height = (context.resources.displayMetrics.heightPixels * 0.82f).toInt()
        window?.setLayout(width, height)
    }

    private fun android.view.ViewGroup.children(): List<android.view.View> {
        return (0 until childCount).map { getChildAt(it) }
    }
}
