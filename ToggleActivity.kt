package com.alikiyak.gecemodu

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings

/** Ana ekrandaki "Gece Modu Aç/Kapat" simgesi: arayüz göstermeden sıradaki profile geçer. */
class ToggleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(this, MainActivity::class.java))
        } else {
            OverlayService.send(this, OverlayService.ACTION_CYCLE)
        }
        finish()
        overridePendingTransition(0, 0)
    }
}
