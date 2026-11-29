package com.hj0128.moneybook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.hj0128.moneybook.ui.navigation.AppNavHost
import com.hj0128.moneybook.ui.designsystem.theme.MoneyBookTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val settings = (application as MoneyBookApp).container.settingsRepository
        setContent {
            // 설정을 읽기 전에는 그리지 않는다. 기본값으로 먼저 그렸다가 바뀌면 첫 화면 색이 한 번 번쩍인다.
            val dynamicColor by settings.dynamicColor.collectAsStateWithLifecycle(initialValue = null)
            dynamicColor?.let { dynamic ->
                MoneyBookTheme(dynamicColor = dynamic) {
                    AppNavHost()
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
        lifecycleScope.launch {
            (application as MoneyBookApp).container.ledgerRepository.applyRecurring()
        }
    }
}
