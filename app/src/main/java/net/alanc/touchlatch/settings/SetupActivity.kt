package net.alanc.touchlatch.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import net.alanc.touchlatch.R
import net.alanc.touchlatch.service.TouchLatchService

/** Leads to the one permission TouchLatch needs. Shown until its accessibility service is on. */
class SetupActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.setup)
        findViewById<View>(R.id.open_accessibility).setOnClickListener {
            openAndroidSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<View>(R.id.open_app_info).setOnClickListener {
            openAndroidSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
    }

    override fun onResume() {
        super.onResume()
        if (TouchLatchService.isConnected) finish()
    }

    /** In a task of its own, so that it isn't found under TouchLatch's settings later. */
    private fun openAndroidSettings(intent: Intent) = startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
