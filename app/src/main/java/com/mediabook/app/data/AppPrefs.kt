package com.mediabook.app.data

import android.content.Context
import java.security.MessageDigest

enum class LockMode(val label: String) {
    NONE("Off"),
    PIN("PIN"),
    PATTERN("Pattern")
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    AMOLED("AMOLED"),
    LIGHT("Light")
}

enum class SortMode(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    TITLE_AZ("Title A-Z"),
    PINNED("Pinned First"),
    RECENT_PLAYED("Recently Played")
}

class AppPrefs(context: Context) {
    private val sp = context.getSharedPreferences("mediabook_prefs", Context.MODE_PRIVATE)

    var lockMode: LockMode
        get() = runCatching { LockMode.valueOf(sp.getString("lock_mode", LockMode.NONE.name)!!) }
            .getOrDefault(LockMode.NONE)
        set(v) = sp.edit().putString("lock_mode", v.name).apply()

    var lockSecretHash: String?
        get() = sp.getString("lock_secret_hash", null)
        set(v) = sp.edit().putString("lock_secret_hash", v).apply()

    var biometricEnabled: Boolean
        get() = sp.getBoolean("biometric_enabled", false)
        set(v) = sp.edit().putBoolean("biometric_enabled", v).apply()

    var autoLockSeconds: Int
        get() = sp.getInt("auto_lock_sec", 0)
        set(v) = sp.edit().putInt("auto_lock_sec", v).apply()

    var secureScreenEnabled: Boolean
        get() = sp.getBoolean("secure_screen", false)
        set(v) = sp.edit().putBoolean("secure_screen", v).apply()

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(sp.getString("theme_mode", ThemeMode.DARK.name)!!) }
            .getOrDefault(ThemeMode.DARK)
        set(v) = sp.edit().putString("theme_mode", v.name).apply()

    var defaultCompactGrid: Boolean
        get() = sp.getBoolean("default_compact_grid", false)
        set(v) = sp.edit().putBoolean("default_compact_grid", v).apply()

    var defaultSpeed: Float
        get() = sp.getFloat("default_speed", 1.0f)
        set(v) = sp.edit().putFloat("default_speed", v).apply()

    var doubleTapSeekSec: Int
        get() = sp.getInt("double_tap_sec", 10)
        set(v) = sp.edit().putInt("double_tap_sec", v).apply()

    var autoPlayNext: Boolean
        get() = sp.getBoolean("auto_play_next", true)
        set(v) = sp.edit().putBoolean("auto_play_next", v).apply()

    var sortMode: SortMode
        get() = runCatching { SortMode.valueOf(sp.getString("sort_mode", SortMode.NEWEST.name)!!) }
            .getOrDefault(SortMode.NEWEST)
        set(v) = sp.edit().putString("sort_mode", v.name).apply()

    fun setSecret(raw: String) {
        lockSecretHash = sha256(raw)
    }

    fun verifySecret(raw: String): Boolean {
        val saved = lockSecretHash ?: return false
        return saved == sha256(raw)
    }

    fun clearLock() {
        lockMode = LockMode.NONE
        lockSecretHash = null
        biometricEnabled = false
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest("mediabook::$input".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
