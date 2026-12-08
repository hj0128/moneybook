package com.hj0128.moneybook.data.prefs

import android.content.Context
import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.lockStore: DataStore<Preferences> by preferencesDataStore(name = "app_lock")

/**
 * 앱 잠금. 4자리 비밀번호와, 켜면 지문으로도 푼다.
 *
 * 비밀번호는 그대로 두지 않고 소금을 친 해시만 둔다. 가계부 데이터 파일과도 따로 두어 백업 파일에 섞이지 않는다.
 * 잠금은 앱을 새로 켰을 때, 그리고 [GRACE_MILLIS] 넘게 밖에 있다 돌아왔을 때 건다.
 * 바로 돌아오면 잠그지 않는다. 백업 파일을 고르러 잠깐 나갔다 오거나 가계부를 바꿔 화면을 다시 띄울 때마다 묻지 않으려는 것이다.
 */
class AppLockRepository(context: Context) {

    private val store = context.applicationContext.lockStore

    val enabled: Flow<Boolean> = store.data.map { it[KEY_HASH] != null }

    val biometric: Flow<Boolean> = store.data.map { it[KEY_HASH] != null && (it[KEY_BIOMETRIC] ?: false) }

    private val _locked = MutableStateFlow(true)

    /** 지금 잠겨 있는지. 잠금을 안 쓰면 늘 false 로 본다(화면 쪽에서 [enabled] 와 함께 본다). */
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private var backgroundAt: Long? = null

    /** 앱이 화면에서 사라졌다. */
    fun onBackground() {
        backgroundAt = SystemClock.elapsedRealtime()
    }

    /** 앱이 다시 보인다. 오래 나가 있었으면 잠근다. */
    fun onForeground() {
        val since = backgroundAt ?: return
        backgroundAt = null
        if (SystemClock.elapsedRealtime() - since >= GRACE_MILLIS) _locked.value = true
    }

    suspend fun unlock(pin: String): Boolean {
        val ok = matches(pin)
        if (ok) _locked.value = false
        return ok
    }

    /** 지문으로 풀었다. 확인은 시스템이 했다. */
    fun unlockByBiometric() {
        _locked.value = false
    }

    suspend fun matches(pin: String): Boolean {
        val preferences = store.data.first()
        val hash = preferences[KEY_HASH] ?: return true
        val salt = preferences[KEY_SALT] ?: return false
        return MessageDigest.isEqual(hash.toByteArray(), hashOf(pin, salt).toByteArray())
    }

    /** 비밀번호를 정한다(처음이거나 바꿀 때). 정한 직후에는 풀린 상태다. */
    suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also(SecureRandom()::nextBytes).toHex()
        store.edit {
            it[KEY_SALT] = salt
            it[KEY_HASH] = hashOf(pin, salt)
        }
        _locked.value = false
    }

    suspend fun disable() {
        store.edit {
            it.remove(KEY_HASH)
            it.remove(KEY_SALT)
            it.remove(KEY_BIOMETRIC)
        }
        _locked.value = false
    }

    suspend fun setBiometric(on: Boolean) {
        store.edit { it[KEY_BIOMETRIC] = on }
    }

    private fun hashOf(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + pin).toByteArray()).toHex()

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }

    companion object {
        const val PIN_LENGTH = 4
        const val GRACE_MILLIS = 30_000L
        private val KEY_HASH = stringPreferencesKey("pin_hash")
        private val KEY_SALT = stringPreferencesKey("pin_salt")
        private val KEY_BIOMETRIC = booleanPreferencesKey("biometric")
    }
}
