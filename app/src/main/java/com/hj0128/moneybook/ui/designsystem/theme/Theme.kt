package com.hj0128.moneybook.ui.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

/**
 * 앱 테마.
 *
 * 동적 색상(배경화면 색)은 기본으로 끈다. 가계부는 수입 파랑·지출 빨강이 의미를 가진 색이라
 * 배경화면이 primary 를 빨강이나 파랑 쪽으로 바꾸면 버튼과 금액이 부딪힌다. 원하면 설정에서 켠다.
 */
@Composable
fun MoneyBookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && supportsDynamicColor() -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }

    CompositionLocalProvider(
        LocalLedgerColors provides if (darkTheme) DarkLedgerColors else LightLedgerColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}

/** 동적 색상은 안드로이드 12(S)부터 있다. 설정 화면도 이걸로 토글을 보일지 정한다. */
fun supportsDynamicColor(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
