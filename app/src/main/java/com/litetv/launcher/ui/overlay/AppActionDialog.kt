package com.litetv.launcher.ui.overlay

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import com.litetv.launcher.R
import com.litetv.launcher.core.model.TvAppItem
import com.litetv.launcher.databinding.DialogAppActionsBinding
import com.litetv.launcher.databinding.ItemDialogActionBinding

class AppActionDialog(
    context: Context,
    private val item: TvAppItem,
    private val onLaunch: () -> Unit,
    private val onTogglePin: () -> Unit,
    private val onMoveLeft: () -> Unit,
    private val onMoveRight: () -> Unit,
    private val onHide: () -> Unit,
    private val onAppInfo: () -> Unit,
    private val onUninstall: (() -> Unit)? = null
) : Dialog(context, R.style.Theme_LiteTv_OverlayDialog) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = DialogAppActionsBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)

        binding.dialogTitle.text = item.label
        binding.dialogSubtitle.text = item.packageName

        addAction(binding, context.getString(R.string.action_launch)) {
            dismiss()
            onLaunch()
        }
        addAction(
            binding,
            context.getString(if (item.isPinned) R.string.action_unpin else R.string.action_pin)
        ) {
            dismiss()
            onTogglePin()
        }
        if (item.isPinned) {
            addAction(binding, context.getString(R.string.action_move_left)) {
                dismiss()
                onMoveLeft()
            }
            addAction(binding, context.getString(R.string.action_move_right)) {
                dismiss()
                onMoveRight()
            }
        }
        if (onUninstall != null) {
            addAction(binding, context.getString(R.string.action_uninstall)) {
                dismiss()
                onUninstall()
            }
        }
        addAction(binding, context.getString(R.string.action_hide)) {
            dismiss()
            onHide()
        }
        addAction(binding, context.getString(R.string.action_app_info)) {
            dismiss()
            onAppInfo()
        }

        binding.actionList.post {
            binding.actionList.getChildAt(0)?.requestFocus()
        }
    }

    private fun addAction(
        binding: DialogAppActionsBinding,
        title: String,
        onClick: () -> Unit
    ) {
        val row = ItemDialogActionBinding.inflate(LayoutInflater.from(context), binding.actionList, false)
        row.itemTitle.text = title
        row.itemValue.text = ""
        row.root.setOnClickListener { onClick() }
        binding.actionList.addView(row.root)
    }
}
