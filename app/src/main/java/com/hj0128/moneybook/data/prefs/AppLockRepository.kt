package com.hj0128.moneybook.data.prefs

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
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
 * 잠금은 앱을 새로 켰을 때, 앱이 화면에서 사라졌을 때(다른 앱으로 가거나 폰 화면이 꺼질 때) 건다.
 * [LockTimeout] 을 정해 두면 그만큼 안에 돌아온 것은 넘어간다(인증번호를 보러 문자 앱에 다녀오는 경우).
 * 폰 화면이 꺼지는 것은 시간과 상관없이 바로 잠근다.
 */
class AppLockRepository(context: Context) {

    private val store = context.applicationContext.lockStore

    val enabled: Flow<Boolean> = store.data.map { it[KEY_HASH] != null }

    val biometric: Flow<Boolean> = store.data.map { it[KEY_HASH] != null && (it[KEY_BIOMETRIC] ?: false) }

    private val _locked = MutableStateFlow(true)

    /** 지금 잠겨 있는지. 잠금을 안 쓰면 늘 false 로 본다(화면 쪽에서 [enabled] 와 함께 본다). */
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    init {
        // 폰을 잠갔다 풀면 앱도 잠겨 있어야 한다. 화면이 꺼지는 순간 잠근다(그동안 앱은 안 보인다).
        ContextCompat.registerReceiver(
            context.applicationContext,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    _locked.value = true
                }
            },
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    /** 앱이 스스로 화면을 다시 띄우는 중(가계부 바꾸기). 이때 앞 화면이 내려가는 것은 나간 것이 아니다. */
    @Volatile
    private var reopening = false

    fun onReopening() {
        reopening = true
    }

    /** 나갔다가 이만큼 안에 돌아오면 묻지 않는다. 앱이 나갈 때 바로 읽어야 해서 값을 들고 있는다. */
    @Volatile
    private var timeout: LockTimeout = LockTimeout.IMMEDIATE

    /** 앱이 화면에서 사라진 시각(부팅 뒤 흐른 시간). 돌아왔을 때 얼마나 나가 있었는지 센다. */
    @Volatile
    private var leftAt: Long? = null

    val lockTimeout: Flow<LockTimeout> = store.data.map { prefs ->
        LockTimeout.entries.firstOrNull { it.name == prefs[KEY_TIMEOUT] } ?: LockTimeout.IMMEDIATE
    }

    init {
        // 저장해 둔 잠금 시간을 읽어 둔다. 몇 바이트짜리 파일이라 앱을 켜는 동안 끝난다.
        // lockTimeout 이 만들어진 뒤여야 해서 여기 둔다.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            lockTimeout.collect { timeout = it }
        }
    }

    suspend fun setLockTimeout(value: LockTimeout) {
        store.edit { it[KEY_TIMEOUT] = value.name }
        timeout = value
    }

    /** 앱이 화면에서 사라졌다. 바로 잠그는 설정이면 지금, 아니면 돌아올 때 걸린 시간을 보고 정한다. */
    fun onBackground() {
        if (reopening) {
            reopening = false
            return
        }
        if (timeout == LockTimeout.IMMEDIATE) {
            _locked.value = true
        } else {
            leftAt = SystemClock.elapsedRealtime()
        }
    }

    /** 앱이 다시 화면에 나온다. 정한 시간보다 오래 나가 있었으면 잠근다. 화면을 그리기 전에 불러야 한다. */
    fun onForeground() {
        val left = leftAt ?: return
        leftAt = null
        if (SystemClock.elapsedRealtime() - left >= timeout.millis) _locked.value = true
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
        private val KEY_HASH = stringPreferencesKey("pin_hash")
        private val KEY_SALT = stringPreferencesKey("pin_salt")
        private val KEY_BIOMETRIC = booleanPreferencesKey("biometric")
        private val KEY_TIMEOUT = stringPreferencesKey("lock_timeout")
    }
}

/** 나갔다 와도 묻지 않는 시간. */
enum class LockTimeout(val label: String, val millis: Long) {
    IMMEDIATE("바로", 0L),
    ONE_MINUTE("1분", 60_000L),
    FIVE_MINUTES("5분", 300_000L),
}
