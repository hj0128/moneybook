package com.hj0128.moneybook.ui.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * M3 색상표에 없는 가계부 전용 색.
 *
 * 한국 가계부 관습대로 수입은 파랑, 지출은 빨강으로 통일한다. 이체는 돈이 늘지도 줄지도 않으니 무채색이다.
 * 동적 색상을 켜도 이 색은 바뀌지 않는다. 의미가 있는 색이라 배경화면 따라 바뀌면 안 된다.
 */
@Immutable
data class LedgerColors(
    val income: Color,
    val expense: Color,
    val transfer: Color,
)

internal val LightLedgerColors = LedgerColors(
    income = Color(0xFF1565C0),
    expense = Color(0xFFC62828),
    transfer = Color(0xFF5C6660),
)

/** 다크 모드는 같은 색상환에서 톤만 올린다. 어두운 바탕에서 진한 파랑·빨강은 읽기 어렵다. */
internal val DarkLedgerColors = LedgerColors(
    income = Color(0xFF64B5F6),
    expense = Color(0xFFEF9A9A),
    transfer = Color(0xFFA9B3AC),
)

val LocalLedgerColors: ProvidableCompositionLocal<LedgerColors> =
    staticCompositionLocalOf { LightLedgerColors }
