package com.smartpcboost.mobile.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

data class Pairing(val host: String, val port: Int, val fingerprint: String, val token: String, val computer: String)

/** Token e impressão digital do certificado ficam criptografados (Android Keystore). */
class SecureStore(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context, "spb_secure",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun load(): Pairing? {
        val token = prefs.getString("token", null) ?: return null
        return Pairing(
            prefs.getString("host", null) ?: return null, prefs.getInt("port", 8765),
            prefs.getString("fp", null) ?: return null, token, prefs.getString("computer", "PC") ?: "PC"
        )
    }

    fun save(p: Pairing) = prefs.edit()
        .putString("host", p.host).putInt("port", p.port).putString("fp", p.fingerprint)
        .putString("token", p.token).putString("computer", p.computer).apply()

    fun clear() = prefs.edit().clear().apply()

    var intervalSeconds: Int
        get() = prefs.getInt("interval", 2)
        set(v) = prefs.edit().putInt("interval", v.coerceIn(1, 3)).apply()
}
