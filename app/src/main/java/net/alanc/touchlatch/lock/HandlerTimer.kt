package net.alanc.touchlatch.lock

import android.os.Handler
import android.os.Looper

/** A [Timer] on the main thread. */
class HandlerTimer : Timer {
    private val handler = Handler(Looper.getMainLooper())

    override fun start(delayMs: Long, task: () -> Unit) {
        cancel()
        handler.postDelayed(task, delayMs)
    }

    override fun cancel() = handler.removeCallbacksAndMessages(null)
}
