package com.hj0128.moneybook.ui.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * 앱 색상표. 밝은 파스텔 하늘색(#5B9BD5)을 원색으로, 그 톤 단계(10·30·40·80·90 …)를 따라 M3 의 모든 색 역할을 채운다.
 *
 * 쨍하지 않은 밝은 하늘색이다. 흰 바탕 위 하늘색 글씨가 흐려지지 않는 선까지만 밝혔다. 수입 색(진한 파랑, LedgerColors)과 나란히 있어도
 * 버튼·탭 색과 수입 금액이 헷갈리지 않게, 원색은 채도를 낮추고 수입은 진하게 둔다.
 * 버튼만이 아니라 바탕·카드·하단 바 같은 표면도 회색 대신 옅은 하늘빛 단계로 맞춰, 화면 전체가 하늘색 톤이다.
 * 선과 흐린 글씨도 하늘색을 조금 섞은 회색이다.
 *
 * 화면 코드는 여기 값을 직접 쓰지 않는다. MaterialTheme.colorScheme 의 역할 이름으로만 쓴다.
 */

internal val LightColors = lightColorScheme(
    primary = Color(0xFF5B9BD5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EBFA),
    onPrimaryContainer = Color(0xFF1F4E73),
    inversePrimary = Color(0xFFA8D3F5),
    secondary = Color(0xFF5E7F9C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9EAF8),
    onSecondaryContainer = Color(0xFF2E4D68),
    tertiary = Color(0xFF7A6A93),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFECDDFB),
    onTertiaryContainer = Color(0xFF5A4B72),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF6FAFE),
    onBackground = Color(0xFF172028),
    surface = Color(0xFFF6FAFE),
    onSurface = Color(0xFF172028),
    surfaceVariant = Color(0xFFDAE6F2),
    onSurfaceVariant = Color(0xFF415161),
    surfaceTint = Color(0xFF5B9BD5),
    inverseSurface = Color(0xFF2B3238),
    inverseOnSurface = Color(0xFFEDF3F9),
    outline = Color(0xFF6F8191),
    outlineVariant = Color(0xFFBFD0E0),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF6FAFE),
    surfaceDim = Color(0xFFD2DFEA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5FC),
    surfaceContainer = Color(0xFFE8F1FA),
    surfaceContainerHigh = Color(0xFFE0EDF8),
    surfaceContainerHighest = Color(0xFFD7E7F5),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFA8D3F5),
    onPrimary = Color(0xFF003350),
    primaryContainer = Color(0xFF2F5F84),
    onPrimaryContainer = Color(0xFFCFE5F7),
    inversePrimary = Color(0xFF5B9BD5),
    secondary = Color(0xFFB6CDE2),
    onSecondary = Color(0xFF1F3549),
    secondaryContainer = Color(0xFF34506A),
    onSecondaryContainer = Color(0xFFD9EAF8),
    tertiary = Color(0xFFD6C1F2),
    onTertiary = Color(0xFF3C2D55),
    tertiaryContainer = Color(0xFF54456D),
    onTertiaryContainer = Color(0xFFECDDFB),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E151C),
    onBackground = Color(0xFFDCE6F0),
    surface = Color(0xFF0E151C),
    onSurface = Color(0xFFDCE6F0),
    surfaceVariant = Color(0xFF3F4D5A),
    onSurfaceVariant = Color(0xFFBFCEDC),
    surfaceTint = Color(0xFFA8D3F5),
    inverseSurface = Color(0xFFDCE6F0),
    inverseOnSurface = Color(0xFF2B3238),
    outline = Color(0xFF8998A6),
    outlineVariant = Color(0xFF3F4D5A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF333E48),
    surfaceDim = Color(0xFF0E151C),
    surfaceContainerLowest = Color(0xFF0A1117),
    surfaceContainerLow = Color(0xFF151E26),
    surfaceContainer = Color(0xFF19232C),
    surfaceContainerHigh = Color(0xFF232E38),
    surfaceContainerHighest = Color(0xFF2E3943),
)
