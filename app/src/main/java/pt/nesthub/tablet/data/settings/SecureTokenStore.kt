package pt.nesthub.tablet.data.settings

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureTokenStore(context: Context) {
    private val masterKey = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
    private val prefs =
        EncryptedSharedPreferences.create(
            context,
            "nest_secure_tokens",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )

    fun getHaToken(): String = prefs.getString(KEY_HA, "").orEmpty()

    fun setHaToken(token: String) {
        prefs.edit().putString(KEY_HA, token).apply()
    }

    companion object {
        private const val KEY_HA = "ha_access_token"
    }
}