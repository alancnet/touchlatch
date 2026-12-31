package net.alanc.touchlatch.settings

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import net.alanc.touchlatch.service.TouchLatchService

/** What the launcher icon opens: nothing to see. It brings up the padlock, or the setup it still needs. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TouchLatchService.openPadlock()
        if (!TouchLatchService.isConnected) {
            startActivity(Intent(this, SetupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        finish()
    }
}
