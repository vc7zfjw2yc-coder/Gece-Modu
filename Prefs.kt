package com.alikiyak.gecemodu

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    const val OFF = 0
    const val NIGHT = 1
    const val CINEMA = 2

    private const val DEF_NIGHT_DIM = 35
    private const val DEF_NIGHT_WARM = 45
    private const val DEF_CINEMA_DIM = 65
    private const val DEF_CINEMA_WARM = 60

    private fun p(c: Context): SharedPreferences =
        c.applicationContext.createDeviceProtectedStorageContext()
            .getSharedPreferences("gece_modu", Context.MODE_PRIVATE)

    fun mode(c: Context) = p(c).getInt("mode", OFF)
    fun setMode(c: Context, m: Int) = p(c).edit().putInt("mode", m).apply()

    fun lastOn(c: Context) = p(c).getInt("last_on", NIGHT)
    fun setLastOn(c: Context, m: Int) = p(c).edit().putInt("last_on", m).apply()

    fun dim(c: Context, profile: Int) = p(c).getInt("dim_$profile",
        if (profile == CINEMA) DEF_CINEMA_DIM else DEF_NIGHT_DIM)
    fun warm(c: Context, profile: Int) = p(c).getInt("warm_$profile",
        if (profile == CINEMA) DEF_CINEMA_WARM else DEF_NIGHT_WARM)

    fun setDim(c: Context, profile: Int, v: Int) = p(c).edit().putInt("dim_$profile", v).apply()
    fun setWarm(c: Context, profile: Int, v: Int) = p(c).edit().putInt("warm_$profile", v).apply()

    fun reset(c: Context, profile: Int) =
        p(c).edit().remove("dim_$profile").remove("warm_$profile").apply()

    fun hotkey(c: Context) = p(c).getInt("hotkey", -1)
    fun setHotkey(c: Context, k: Int) = p(c).edit().putInt("hotkey", k).apply()

    @Volatile var learning = false

    fun restoreOnBoot(c: Context) = p(c).getBoolean("restore_boot", true)
    fun setRestoreOnBoot(c: Context, b: Boolean) = p(c).edit().putBoolean("restore_boot", b).apply()

    fun name(m: Int) = when (m) {
        NIGHT -> "🌙 Gece"
        CINEMA -> "🎬 Sinema Karanlığı"
        else -> "Kapalı"
    }

    fun next(m: Int) = when (m) {
        OFF -> NIGHT
        NIGHT -> CINEMA
        else -> OFF
    }
}
