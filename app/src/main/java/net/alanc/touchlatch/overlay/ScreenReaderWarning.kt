package net.alanc.touchlatch.overlay

import android.app.AlertDialog
import android.content.Context
import android.view.WindowManager.LayoutParams
import net.alanc.touchlatch.R

/** Asks before locking while a screen reader explores by touch, as the code may be impossible to enter with one. */
class ScreenReaderWarning(private val context: Context, private val onConfirm: () -> Unit) {
    private var dialog: AlertDialog? = null

    fun show() {
        close()
        dialog = AlertDialog.Builder(context, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setMessage(R.string.screen_reader_warning)
            .setPositiveButton(R.string.lock_anyway) { _, _ -> onConfirm() }
            .setNegativeButton(R.string.cancel, null)
            .create()
            .apply {
                window?.setType(LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
                show()
            }
    }

    fun close() {
        dialog?.dismiss()
        dialog = null
    }
}
