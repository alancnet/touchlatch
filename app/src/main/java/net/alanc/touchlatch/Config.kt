package net.alanc.touchlatch

/** Every adjustable value of the app's behavior, in one place. Colors are in `res/values/colors.xml`. */
object Config {
    /** Unlocking: the entry interface closes, still locked, this long after it appeared. */
    const val ENTRY_TIMEOUT_MS = 5_000L

    /** How dark the screen gets behind the entry interface (0 is not at all, 1 is black). */
    const val ENTRY_DIM = 0.3f
    const val ENTRY_FADE_MS = 150L

    const val MIN_PIN_DIGITS = 4
    const val MAX_PIN_DIGITS = 12
    const val MIN_PATTERN_DOTS = 4

    /** PBKDF2 rounds. Checking a code runs on the main thread, so this stays well under a tenth of a second there. */
    const val HASH_ITERATIONS = 50_000

    /** The padlock: sizes in dp, times in ms. */
    const val PADLOCK_DP = 56f
    const val PADLOCK_TOUCH_DP = 50f
    const val PADLOCK_WINDOW_DP = 92f
    const val PADLOCK_MARGIN_DP = 12f
    const val PADLOCK_GLIDE_MS = 220L

    /** One turn of the padlock's colors. It turns once when touched or changed, then rests to save the battery. */
    const val PADLOCK_TURN_MS = 9_000L

    /** Where the padlock starts: on the right, this far down the usable screen. */
    const val PADLOCK_START_Y = 0.3f

    const val MENU_WIDTH_DP = 220f
    const val MENU_GAP_DP = 12f
    const val MENU_OPEN_MS = 220L
    const val MENU_CLOSE_MS = 165L
}
