package com.hnesslink

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hnesslink.ble.MediaButtonHandler
import com.hnesslink.nav.GoogleMapsNavigationParser
import com.hnesslink.ui.AppScreen
import com.hnesslink.ui.HnessViewModel
import com.hnesslink.ui.Route
import com.hnesslink.util.Logger

/** Debug builds only: adb shell am broadcast -n com.hnesslink/.DebugKeyReceiver --ei code 4 (or --es screen menu, or --es turn "350 m|Turn right onto Ring Road|21 min · 11 km · 18:32"; empty turn clears it) */
class DebugKeyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val screen = AppScreen.entries.find { it.route == intent.getStringExtra("screen") }
        if (screen != null) (HnessLinkApp.from(context).bikeKeyHandler as? HnessViewModel)?.navigate(Route(screen))
        intent.getStringExtra("turn")?.let { turn ->
            val info = GoogleMapsNavigationParser.parseLines(turn.split("|"), "")
            HnessLinkApp.from(context).bikeBleManager.updateNavigationInfo(info)
        }
        val code = intent.getIntExtra("code", 0)
        if (code in 1..10) MediaButtonHandler.handleButtonEvent(context, Logger::log, byteArrayOf(code.toByte()))
    }
}
