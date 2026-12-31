package net.alanc.touchlatch.unlock

import android.content.Context
import net.alanc.touchlatch.Config
import net.alanc.touchlatch.R

object PatternMethod : UnlockMethod {
    override val id = "pattern"
    override val label = R.string.pattern
    override val rule = R.string.pattern_rule

    override fun isAllowed(code: String) = PatternPath.length(code) >= Config.MIN_PATTERN_DOTS

    override fun createEntry(context: Context, onCode: (String) -> Unit): EntryView = PatternView(context, onCode)
}
