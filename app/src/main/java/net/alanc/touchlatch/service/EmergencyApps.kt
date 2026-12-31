package net.alanc.touchlatch.service

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.telecom.TelecomManager
import net.alanc.touchlatch.lock.EmergencyWatch

/** An [EmergencyWatch] for the emergency apps this phone came with. The manifest lists what is looked up here. */
fun emergencyWatch(context: Context): EmergencyWatch {
    val packages = context.packageManager
    fun isSystemApp(name: String) = try {
        packages.getApplicationInfo(name, 0).flags and ApplicationInfo.FLAG_SYSTEM != 0
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
    return EmergencyWatch(
        phoneApp = context.getSystemService(TelecomManager::class.java)?.systemDialerPackage,
        emergencyApps = EmergencyWatch.EMERGENCY_APPS.filter(::isSystemApp).toSet(),
        dialers = DIAL_ACTIONS
            .flatMap { packages.queryIntentActivities(Intent(it), PackageManager.MATCH_SYSTEM_ONLY) }
            .map { EmergencyWatch.screen(it.activityInfo.packageName, it.activityInfo.targetActivity ?: it.activityInfo.name) }
            .toSet(),
    )
}

/** What Android and its phone app open an emergency dialer with. */
private val DIAL_ACTIONS = listOf("com.android.phone.EmergencyDialer.DIAL", "android.intent.action.DIAL_EMERGENCY")
