package com.hj0128.moneybook.ui.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * 앱 색상표. 밝은 파스텔 하늘색(#5B9BD5)을 원색으로, 그 톤 단계(10·30·40·80·90 …)를 따라 M3 의 모든 색 역할을 채운다.
 *
 * 쨍하지 않은 밝은 하늘색이다. 흰 바탕 위 하늘색 글씨가 흐려지지 않는 선까지만 밝혔다. 수입 색(진한 파랑, LedgerColors)과 나란히 있어도
 * 버튼·탭 색과 수입 금액이 헷갈리지 않게, 원색은 채도를 낮추고 수입은 진하게 둔다.
 * 표면은 아주 옅은 하늘빛 흰색이라 화면 전체가 같은 결로 보인다.
 *
 * 화면 코드는 여기 값을 직접 쓰지 않는다. MaterialTheme.colorScheme 의 역할 이름으로만 쓴다.
 */

internal val LightColors = lightColorScheme(
    primary = Color(0xFF5B9BD5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EBFA),
    onPrimaryContainer = Color(0xFF1F4E73),
    inversePrimary = Color(0xFFA8D3F5),
    secondary = Color(0xFF5A6E7E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE8F2),
    onSecondaryContainer = Color(0xFF3F5262),
    tertiary = Color(0xFF7A6A93),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFECDDFB),
    onTertiaryContainer = Color(0xFF5A4B72),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF7FAFD),
    onBackground = Color(0xFF181C20),
    surface = Color(0xFFF7FAFD),
    onSurface = Color(0xFF181C20),
    surfaceVariant = Color(0xFFDEE3EA),
    onSurfaceVariant = Color(0xFF42474E),
    surfaceTint = Color(0xFF5B9BD5),
    inverseSurface = Color(0xFF2D3135),
    inverseOnSurface = Color(0xFFEEF1F6),
    outline = Color(0xFF72777F),
    outlineVariant = Color(0xFFC2C7CE),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF7FAFD),
    surfaceDim = Color(0xFFD7DADF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F4F9),
    surfaceContainer = Color(0xFFEBEEF3),
    surfaceContainerHigh = Color(0xFFE5E8EE),
    surfaceContainerHighest = Color(0xFFDFE3E8),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFA8D3F5),
    onPrimary = Color(0xFF003350),
    primaryContainer = Color(0xFF2F5F84),
    onPrimaryContainer = Color(0xFFCFE5F7),
    inversePrimary = Color(0xFF5B9BD5),
    secondary = Color(0xFFBCC8D4),
    onSecondary = Color(0xFF26323D),
    secondaryContainer = Color(0xFF3F5262),
    onSecondaryContainer = Color(0xFFDCE8F2),
    tertiary = Color(0xFFD6C1F2),
    onTertiary = Color(0xFF3C2D55),
    tertiaryContainer = Color(0xFF54456D),
    onTertiaryContainer = Color(0xFFECDDFB),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101418),
    onBackground = Color(0xFFDFE3E8),
    surface = Color(0xFF101418),
    onSurface = Color(0xFFDFE3E8),
    surfaceVariant = Color(0xFF42474E),
    onSurfaceVariant = Color(0xFFC2C7CE),
    surfaceTint = Color(0xFFA8D3F5),
    inverseSurface = Color(0xFFDFE3E8),
    inverseOnSurface = Color(0xFF2D3135),
    outline = Color(0xFF8C9199),
    outlineVariant = Color(0xFF42474E),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF363A3E),
    surfaceDim = Color(0xFF101418),
    surfaceContainerLowest = Color(0xFF0B0F12),
    surfaceContainerLow = Color(0xFF181C20),
    surfaceContainer = Color(0xFF1C2024),
    surfaceContainerHigh = Color(0xFF272A2F),
    surfaceContainerHighest = Color(0xFF31353A),
)
