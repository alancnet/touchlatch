package net.alanc.touchlatch.settings

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager.LayoutParams
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import net.alanc.touchlatch.R
import net.alanc.touchlatch.lock.CodeStore
import net.alanc.touchlatch.service.TouchLatchService
import net.alanc.touchlatch.unlock.EntryView
import net.alanc.touchlatch.unlock.UnlockMethod
import net.alanc.touchlatch.unlock.UnlockMethods

/** Sets the unlock code, entered twice, and the [Choices]. Not available while locked. */
class SettingsActivity : Activity() {
    private lateinit var code: CodeStore
    private lateinit var status: TextView
    private lateinit var choices: View
    private lateinit var methods: LinearLayout
    private lateinit var entryFrame: FrameLayout

    /** Back leaves the code entry before it leaves the screen. */
    private val backToMethods = OnBackInvokedCallback { showMethods() }
    private var entering = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        code = CodeStore(this)
        setContentView(R.layout.settings)
        status = findViewById(R.id.status)
        choices = findViewById(R.id.choices)
        methods = findViewById(R.id.methods)
        entryFrame = findViewById(R.id.entry)
        UnlockMethods.all.forEach { method ->
            val button = layoutInflater.inflate(R.layout.method_button, methods, false) as Button
            button.tag = method
            button.setOnClickListener { enterCode(method) }
            methods.addView(button)
        }
        val saved = Choices(this)
        addChoice(R.string.timeout_title, saved.entryTimeoutSeconds, { getString(R.string.timeout_seconds, it) })
        addChoice(
            R.string.transparency_title,
            saved.padlockTransparency,
            { if (it == 0) getString(R.string.transparency_none) else getString(R.string.transparency_percent, it) },
            TouchLatchService::refreshPadlock,
        )
        showMethods()
    }

    override fun onResume() {
        super.onResume()
        if (TouchLatchService.isLocked) finish()
    }

    /** Adds a row of buttons for [choice], and calls [onChange] once another is chosen. */
    private fun addChoice(title: Int, choice: Choice, name: (Int) -> String, onChange: () -> Unit = {}) {
        val list = findViewById<ViewGroup>(R.id.choice_list)
        val row = layoutInflater.inflate(R.layout.choice, list, false)
        row.findViewById<TextView>(R.id.choice_title).setText(title)
        val group = row.findViewById<RadioGroup>(R.id.choice_options)
        for (option in choice.options) {
            val button = layoutInflater.inflate(R.layout.choice_button, group, false) as RadioButton
            button.id = View.generateViewId()
            button.text = name(option)
            group.addView(button)
            button.isChecked = option == choice.value
            button.setOnClickListener {
                if (TouchLatchService.isLocked) return@setOnClickListener finish()
                choice.value = option
                onChange()
            }
        }
        list.addView(row)
    }

    private fun showMethods() {
        setEntering(false)
        val current = code.method
        status.text = if (current == null) getString(R.string.no_code) else getString(R.string.current_code, getString(current.label))
        findViewById<View>(R.id.forgot_code).visibility = if (current == null) View.GONE else View.VISIBLE
        for (i in 0 until methods.childCount) {
            val button = methods.getChildAt(i) as Button
            val method = button.tag as UnlockMethod
            button.text = getString(if (method == current) R.string.change_code else R.string.use_method, getString(method.label))
        }
    }

    private fun enterCode(method: UnlockMethod) {
        var first: String? = null
        lateinit var entry: EntryView
        fun ask(message: Int) {
            status.text = getString(message, getString(method.label))
            entry.clear()
        }
        entry = method.createEntry(this) { entered ->
            when {
                first == null && !method.isAllowed(entered) -> {
                    entry.reject()
                    status.setText(method.rule)
                }
                first == null -> {
                    first = entered
                    ask(R.string.enter_again)
                }
                first != entered -> {
                    first = null
                    entry.reject()
                    ask(R.string.no_match)
                }
                TouchLatchService.isLocked -> finish()
                code.save(method, entered) -> showMethods()
                else -> status.setText(R.string.not_saved)
            }
        }
        setEntering(true)
        val wrap = FrameLayout.LayoutParams.WRAP_CONTENT
        entryFrame.addView(entry.view, FrameLayout.LayoutParams(wrap, wrap, Gravity.CENTER))
        ask(R.string.enter_new)
    }

    private fun setEntering(on: Boolean) {
        entryFrame.removeAllViews()
        choices.visibility = if (on) View.GONE else View.VISIBLE
        if (on == entering) return
        entering = on
        // Keeps the code out of screenshots, recordings and casting.
        window.setFlags(if (on) LayoutParams.FLAG_SECURE else 0, LayoutParams.FLAG_SECURE)
        if (on) onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, backToMethods)
        else onBackInvokedDispatcher.unregisterOnBackInvokedCallback(backToMethods)
    }
}
