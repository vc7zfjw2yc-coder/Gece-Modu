package com.alikiyak.gecemodu

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var txtStatus: TextView
    private lateinit var txtEditing: TextView
    private lateinit var seekDim: SeekBar
    private lateinit var seekWarm: SeekBar
    private lateinit var txtDim: TextView
    private lateinit var txtWarm: TextView
    private lateinit var txtHotkey: TextView
    private lateinit var txtA11y: TextView
    private lateinit var btnOff: Button
    private lateinit var btnNight: Button
    private lateinit var btnCinema: Button
    private lateinit var btnBoot: Button
    private lateinit var btnLearn: Button
    private lateinit var cardPermission: LinearLayout

    /** Kaydırıcıların düzenlediği profil */
    private var editing = Prefs.NIGHT
    private var binding = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        txtStatus = findViewById(R.id.txtStatus)
        txtEditing = findViewById(R.id.txtEditing)
        seekDim = findViewById(R.id.seekDim)
        seekWarm = findViewById(R.id.seekWarm)
        txtDim = findViewById(R.id.txtDim)
        txtWarm = findViewById(R.id.txtWarm)
        txtHotkey = findViewById(R.id.txtHotkey)
        txtA11y = findViewById(R.id.txtA11y)
        btnOff = findViewById(R.id.btnOff)
        btnNight = findViewById(R.id.btnNight)
        btnCinema = findViewById(R.id.btnCinema)
        btnBoot = findViewById(R.id.btnBoot)
        btnLearn = findViewById(R.id.btnLearn)
        cardPermission = findViewById(R.id.cardPermission)

        findViewById<TextView>(R.id.txtAdb).text =
            "adb shell appops set $packageName SYSTEM_ALERT_WINDOW allow"

        seekDim.keyProgressIncrement = 5
        seekWarm.keyProgressIncrement = 5

        val m = Prefs.mode(this)
        editing = if (m != Prefs.OFF) m else Prefs.lastOn(this)

        btnOff.setOnClickListener { setMode(Prefs.OFF) }
        btnNight.setOnClickListener { setMode(Prefs.NIGHT) }
        btnCinema.setOnClickListener { setMode(Prefs.CINEMA) }

        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, value: Int, fromUser: Boolean) {
                if (binding) return
                if (sb === seekDim) Prefs.setDim(this@MainActivity, editing, value)
                else Prefs.setWarm(this@MainActivity, editing, value)
                updateValueLabels()
                if (Prefs.mode(this@MainActivity) == editing) {
                    OverlayService.send(this@MainActivity, OverlayService.ACTION_APPLY)
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        }
        seekDim.setOnSeekBarChangeListener(listener)
        seekWarm.setOnSeekBarChangeListener(listener)

        findViewById<Button>(R.id.btnReset).setOnClickListener {
            Prefs.reset(this, editing)
            bindSliders()
            if (Prefs.mode(this) == editing) OverlayService.send(this, OverlayService.ACTION_APPLY)
        }
        btnBoot.setOnClickListener {
            Prefs.setRestoreOnBoot(this, !Prefs.restoreOnBoot(this))
            refresh()
        }

        findViewById<Button>(R.id.btnPermission).setOnClickListener { openOverlaySettings() }
        btnLearn.setOnClickListener {
            Prefs.learning = true
            btnLearn.text = "Kumandada bir tuşa basın… (Geri = iptal)"
        }
        findViewById<Button>(R.id.btnA11y).setOnClickListener { openA11ySettings() }
        findViewById<Button>(R.id.btnClearKey).setOnClickListener {
            Prefs.setHotkey(this, -1); refresh()
        }

        btnNight.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onPause() {
        super.onPause()
        if (Prefs.learning) { Prefs.learning = false; btnLearn.text = "Tuş öğret" }
    }

    private fun setMode(mode: Int) {
        if (mode != Prefs.OFF && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Önce ekran üstü izni verin", Toast.LENGTH_LONG).show()
            openOverlaySettings()
            return
        }
        if (mode != Prefs.OFF) editing = mode
        OverlayService.send(this, OverlayService.ACTION_SET, mode)
        // Servis tercihi kaydetmeden önce arayüzü güncelle
        txtStatus.postDelayed({ refresh() }, 150)
        refresh(pending = mode)
    }

    private fun refresh(pending: Int = -1) {
        val mode = if (pending >= 0) pending else Prefs.mode(this)
        txtStatus.text = "Durum: ${Prefs.name(mode)}"
        btnOff.isSelected = mode == Prefs.OFF
        btnNight.isSelected = mode == Prefs.NIGHT
        btnCinema.isSelected = mode == Prefs.CINEMA

        cardPermission.visibility = if (Settings.canDrawOverlays(this)) View.GONE else View.VISIBLE
        btnBoot.text = "Açılışta son durumu hatırla: " + if (Prefs.restoreOnBoot(this)) "Açık" else "Kapalı"

        val hk = Prefs.hotkey(this)
        txtHotkey.text = "Kumanda tuşu: " + if (hk > 0) keyName(hk) else "Yok"
        txtA11y.text = if (isA11yOn())
            "✓ Kısayol servisi açık"
        else
            "Kısayol servisi kapalı → Erişilebilirlik ayarları > \"${getString(R.string.key_service_name)}\" seçeneğini açın"

        bindSliders()
    }

    private fun bindSliders() {
        binding = true
        txtEditing.text = "Ayarlanan profil: ${Prefs.name(editing)}"
        seekDim.progress = Prefs.dim(this, editing)
        seekWarm.progress = Prefs.warm(this, editing)
        binding = false
        updateValueLabels()
    }

    private fun updateValueLabels() {
        txtDim.text = "%${seekDim.progress}"
        txtWarm.text = "%${seekWarm.progress}"
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (Prefs.learning && event.action == KeyEvent.ACTION_DOWN) {
            val code = event.keyCode
            if (code == KeyEvent.KEYCODE_BACK) {
                Prefs.learning = false; btnLearn.text = "Tuş öğret"; return true
            }
            if (code in forbidden) {
                Toast.makeText(this, "${keyName(code)} kullanılamaz, başka bir tuş deneyin", Toast.LENGTH_SHORT).show()
                return true
            }
            Prefs.setHotkey(this, code)
            Prefs.learning = false
            btnLearn.text = "Tuş öğret"
            Toast.makeText(this, "Kısayol: ${keyName(code)}", Toast.LENGTH_SHORT).show()
            refresh()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private val forbidden = setOf(
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_POWER,
        KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN
    )

    private fun keyName(code: Int) = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")

    private fun isA11yOn(): Boolean {
        val me = ComponentName(this, KeyService::class.java)
        val list = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return list.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    private fun openOverlaySettings() {
        val tries = listOf(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        )
        for (i in tries) {
            try { startActivity(i); return } catch (_: Exception) {}
        }
        Toast.makeText(this, "Ayar ekranı yok; adb komutunu kullanın", Toast.LENGTH_LONG).show()
    }

    private fun openA11ySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this,
                "Açılamadı. adb: settings put secure enabled_accessibility_services $packageName/.KeyService",
                Toast.LENGTH_LONG).show()
        }
    }
}
