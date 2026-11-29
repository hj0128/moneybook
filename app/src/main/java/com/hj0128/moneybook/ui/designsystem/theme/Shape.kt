package com.hj0128.moneybook.ui.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * 모서리 단계. 화면에서 RoundedCornerShape 를 직접 만들지 않고 MaterialTheme.shapes 로 고른다.
 *
 * extraSmall — 막대 그래프, 작은 표시
 * small      — 칩, 작은 버튼
 * medium     — 카드, 텍스트 필드
 * large      — 바텀시트 위 모서리, 큰 요약 카드
 * extraLarge — 다이얼로그
 */
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
