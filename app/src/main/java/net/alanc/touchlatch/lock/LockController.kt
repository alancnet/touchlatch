package net.alanc.touchlatch.lock

enum class LockState {
    UNLOCKED,
    LOCKED,

    /** Locked, with the PIN or pattern entry showing. */
    ENTERING;

    val isLocked get() = this != UNLOCKED
}

/** Runs one task later, on the thread the [LockController] is used from. */
interface Timer {
    /** Runs [task] after [delayMs], in place of any task still waiting. */
    fun start(delayMs: Long, task: () -> Unit)
    fun cancel()
}

/**
 * Whether touch is locked, and the only way from one state to another. It lives in memory only, so a restart of the
 * app or the phone always starts unlocked.
 */
class LockController(
    private val code: CodeChecker,
    private val timer: Timer,
    private val entryTimeoutMs: Long,
    private val onChange: (LockState) -> Unit,
) {
    var state = LockState.UNLOCKED
        private set(value) {
            if (field == value) return
            field = value
            onChange(value)
        }

    /** Locks. False, and nothing changes, while no code is set: there would be no way back. */
    fun lock(): Boolean {
        if (!code.isSet) return false
        if (state == LockState.UNLOCKED) state = LockState.LOCKED
        return true
    }

    /** Shows the code entry, for [entryTimeoutMs] from now however many attempts are made. */
    fun beginEntry() {
        if (state != LockState.LOCKED) return
        timer.start(entryTimeoutMs, ::cancelEntry)
        state = LockState.ENTERING
    }

    /** Takes the code entry away, still locked. */
    fun cancelEntry() {
        if (state != LockState.ENTERING) return
        timer.cancel()
        state = LockState.LOCKED
    }

    /** Unlocks if [attempt] is the code. Only counts while the entry is showing. */
    fun submit(attempt: String): Boolean {
        if (state != LockState.ENTERING || !code.matches(attempt)) return false
        release()
        return true
    }

    /** Unlocks without a code: only for when the lock can't work, so that nobody gets stuck behind it. */
    fun release() {
        timer.cancel()
        state = LockState.UNLOCKED
    }
}
