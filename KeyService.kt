package com.alikiyak.gecemodu

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/** Sadece kullanıcının öğrettiği tek tuşu yakalar; diğer her şeyi olduğu gibi geçirir. */
class KeyService : AccessibilityService() {

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (Prefs.learning) return false
        val hk = Prefs.hotkey(this)
        if (hk <= 0 || event.keyCode != hk) return false
        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
            OverlayService.send(this, OverlayService.ACTION_CYCLE)
        }
        return true // tuşu tüket (alttaki uygulamaya gitmesin)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
