package com.hnesslink.ble

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.IntentCompat
import com.hnesslink.HnessLinkApp

/** Android links the paired bike at ignition; this wakes RideBy so it can join without being opened. */
class BikeLinkReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
        val device = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            ?: return
        HnessLinkApp.from(context).bikeBleManager.onBikeLinked(device)
    }
}
