package com.hj0128.moneybook

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.hj0128.moneybook.ui.lock.LockScreen
import com.hj0128.moneybook.ui.navigation.AppNavHost
import com.hj0128.moneybook.ui.designsystem.theme.MoneyBookTheme
import kotlinx.coroutines.launch

/** 지문 창(BiometricPrompt)이 FragmentActivity 를 요구해서 ComponentActivity 대신 쓴다. */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as MoneyBookApp).container
        val settings = container.settingsRepository
        val lock = container.appLock
        setContent {
            // 설정을 읽기 전에는 그리지 않는다. 기본값으로 먼저 그렸다가 바뀌면 첫 화면 색이 한 번 번쩍인다.
            val dynamicColor by settings.dynamicColor.collectAsStateWithLifecycle(initialValue = null)
            val lockEnabled by lock.enabled.collectAsStateWithLifecycle(initialValue = null)
            val biometric by lock.biometric.collectAsStateWithLifecycle(initialValue = false)
            val locked by lock.locked.collectAsStateWithLifecycle()
            val dynamic = dynamicColor
            val enabled = lockEnabled
            if (dynamic != null && enabled != null) {
                MoneyBookTheme(dynamicColor = dynamic) {
                    // 잠금 화면은 위에 덮는다. 아래 화면을 지우지 않아야 풀었을 때 보던 곳 그대로다.
                    Box {
                        AppNavHost()
                        if (enabled && locked) LockScreen(repository = lock, biometric = biometric)
                    }
                }
            }
        }
    }

    /**
     * 앱이 앞으로 나올 때마다 차례가 온 고정 지출을 넣는다.
     *
     * 처음 켤 때만 하면 앱을 띄워 둔 채 날짜가 바뀐 경우를 놓친다. 넣을 것이 없으면 쿼리 한 번으로 끝난다.
     * 목록은 Flow 라서 넣고 나면 저절로 다시 그려진다.
     */
    override fun onStart() {
        super.onStart()
        (application as MoneyBookApp).container.appLock.onForeground()
        lifecycleScope.launch {
            (application as MoneyBookApp).container.ledgerRepository.applyRecurring()
        }
    }

    override fun onStop() {
        super.onStop()
        // 화면 회전으로 다시 만들어지는 것은 나간 것이 아니다.
        if (!isChangingConfigurations) (application as MoneyBookApp).container.appLock.onBackground()
    }
}
