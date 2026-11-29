package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.moneyMateDataStore: DataStore<Preferences> by preferencesDataStore(name = "moneymate_prefs")

class PinSecurityManager(private val context: Context) {

    private val keyPinEnabled = booleanPreferencesKey("pin_enabled")
    private val keyPinHash = stringPreferencesKey("pin_hash")
    private val keyPinSalt = stringPreferencesKey("pin_salt")
    private val keyDemoActive = booleanPreferencesKey("demo_mode_active")

    val isPinEnabledFlow: Flow<Boolean> = context.moneyMateDataStore.data.map { prefs ->
        prefs[keyPinEnabled] == true && !prefs[keyPinHash].isNullOrBlank()
    }

    val isDemoModeActiveFlow: Flow<Boolean> = context.moneyMateDataStore.data.map { prefs ->
        prefs[keyDemoActive] == true
    }

    suspend fun setDemoModeActive(active: Boolean) {
        context.moneyMateDataStore.edit { prefs ->
            prefs[keyDemoActive] = active
        }
    }

    suspend fun enablePin(pin: String) {
        require(pin.length == 4 && pin.all { it.isDigit() }) { "PIN must be 4 digits" }
        val salt = generateSalt()
        val hash = hashPin(pin, salt)
        context.moneyMateDataStore.edit { prefs ->
            prefs[keyPinSalt] = salt
            prefs[keyPinHash] = hash
            prefs[keyPinEnabled] = true
        }
    }

    suspend fun disablePin() {
        context.moneyMateDataStore.edit { prefs ->
            prefs[keyPinEnabled] = false
            prefs.remove(keyPinHash)
            prefs.remove(keyPinSalt)
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.moneyMateDataStore.data.first()
        val storedHash = prefs[keyPinHash] ?: return false
        val storedSalt = prefs[keyPinSalt] ?: return false
        return hashPin(pin, storedSalt) == storedHash
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin:MoneyMateOfflineV1".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }
}
