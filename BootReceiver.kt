package com.alikiyak.gecemodu

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        if (Prefs.restoreOnBoot(c) && Prefs.mode(c) != Prefs.OFF) {
            OverlayService.send(c, OverlayService.ACTION_APPLY, silent = true)
        } else {
            Prefs.setMode(c, Prefs.OFF)
        }
    }
}
