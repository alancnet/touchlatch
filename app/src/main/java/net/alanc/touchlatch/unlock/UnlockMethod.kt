package net.alanc.touchlatch.unlock

import android.content.Context
import android.view.View

/**
 * One way to unlock. A method turns what is entered into a string, its code, which the rest of the app only ever
 * hashes and compares. A new method implements this and joins [UnlockMethods.all].
 */
interface UnlockMethod {
    /** Saved with the code: never change it. */
    val id: String

    val label: Int

    /** What to say about a code [isAllowed] refuses. */
    val rule: Int

    /** Whether [code] is long enough to be set. */
    fun isAllowed(code: String): Boolean

    /** The interface to enter a code with. It calls [onCode] with each finished attempt. */
    fun createEntry(context: Context, onCode: (String) -> Unit): EntryView
}

/** A method's entry interface. */
interface EntryView {
    /** Sensitive accessibility data: only true accessibility tools, such as screen readers, may follow what is entered. */
    val view: View

    /** The last attempt was wrong: show it, and start over. */
    fun reject()

    /** Start over. */
    fun clear()
}

object UnlockMethods {
    val all: List<UnlockMethod> = listOf(PinMethod, PatternMethod)

    fun byId(id: String?): UnlockMethod? = all.find { it.id == id }
}
