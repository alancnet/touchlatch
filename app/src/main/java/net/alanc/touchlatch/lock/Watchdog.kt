package net.alanc.touchlatch.lock

import kotlin.concurrent.thread

/**
 * Notices when the main thread is stuck: nobody could unlock then, and Android wouldn't end the app by itself.
 *
 * A thread of its own asks the main thread for a sign of life, and looks for the answer in short rounds. It counts the
 * rounds it got to run, not the time that passed: however long the phone sleeps or the process is suspended, that adds
 * one round at most, and the main thread gets to answer in the next.
 */
class Watchdog(
    /** Has the main thread run the given answer. It must not wait for the screen, which may not be drawing. */
    private val ask: (answer: () -> Unit) -> Unit,
    private val onStuck: () -> Unit,
) {
    private var thread: Thread? = null

    fun start() {
        if (thread != null) return
        thread = thread(name = "Watchdog", isDaemon = true) {
            val rounds = Rounds(ask)
            try {
                while (true) {
                    Thread.sleep(ROUND_MS)
                    if (rounds.isStuck()) return@thread onStuck()
                }
            } catch (e: InterruptedException) {
                // Stopped.
            }
        }
    }

    fun stop() {
        thread?.interrupt()
        thread = null
    }

    /** The counting, one [isStuck] for each round. */
    class Rounds(private val ask: (answer: () -> Unit) -> Unit) {
        @Volatile private var answered = true
        private var unanswered = 0

        fun isStuck(): Boolean {
            if (!answered) return ++unanswered >= MAX_UNANSWERED
            unanswered = 0
            answered = false
            ask { answered = true }
            return false
        }
    }

    companion object {
        private const val ROUND_MS = 500L

        /** Together with [ROUND_MS], 5 seconds. */
        const val MAX_UNANSWERED = 10
    }
}
