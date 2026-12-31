package net.alanc.touchlatch.unlock

import android.animation.ObjectAnimator
import android.view.View
import net.alanc.touchlatch.overlay.dp

/** The side to side "no" of a wrong code. */
fun View.shake() {
    val far = context.dp(12f)
    ObjectAnimator.ofFloat(this, View.TRANSLATION_X, 0f, far, -far, far, -far, far / 2, 0f).setDuration(350).start()
}
