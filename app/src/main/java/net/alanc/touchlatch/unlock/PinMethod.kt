package net.alanc.touchlatch.unlock

import android.content.Context
import net.alanc.touchlatch.Config
import net.alanc.touchlatch.R

object PinMethod : UnlockMethod {
    override val id = "pin"
    override val label = R.string.pin
    override val rule = R.string.pin_rule

    override fun isAllowed(code: String) = code.length >= Config.MIN_PIN_DIGITS

    override fun createEntry(context: Context, onCode: (String) -> Unit): EntryView = PinPadView(context, onCode)
}
