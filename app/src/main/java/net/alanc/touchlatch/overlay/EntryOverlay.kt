package net.alanc.touchlatch.overlay

import android.content.Context
import android.view.Gravity
import android.view.WindowManager.LayoutParams
import android.widget.FrameLayout
import net.alanc.touchlatch.Config
import net.alanc.touchlatch.R
import net.alanc.touchlatch.unlock.EntryView
import net.alanc.touchlatch.unlock.UnlockMethod

/** The code entry over a slightly darkened screen. */
class EntryOverlay(private val context: Context, private val onCode: (String) -> Unit) {
    private val root = FrameLayout(context).apply {
        val dim = context.getColor(R.color.entry_dim)
        setBackgroundColor((Config.ENTRY_DIM * 255).toInt() shl 24 or (dim and 0xFFFFFF))
    }
    private var entry: EntryView? = null

    val window = OverlayWindow(context, root, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, secret = true)

    /** False if it can't be shown. */
    fun show(method: UnlockMethod): Boolean {
        if (window.isShown) return true
        val new = method.createEntry(context, onCode)
        entry = new
        root.removeAllViews()
        root.addView(
            new.view,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER),
        )
        settle()
        root.alpha = 0f
        root.animate().alpha(1f).duration = Config.ENTRY_FADE_MS
        return window.show()
    }

    fun hide() {
        window.hide()
        root.removeAllViews()
        entry = null
    }

    fun reject() {
        entry?.reject()
    }

    /** Keeps the entry clear of the system bars and cutouts, also after the screen changed. */
    fun settle() {
        val insets = Screen(context).insets
        root.setPadding(insets.left, insets.top, insets.right, insets.bottom)
    }
}
