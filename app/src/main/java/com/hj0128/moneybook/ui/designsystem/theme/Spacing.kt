package com.hj0128.moneybook.ui.designsystem.theme

import androidx.compose.ui.unit.dp

/**
 * 간격 단계. 4dp 를 기본 단위로 두고 그 배수만 쓴다.
 *
 * 화면 좌우 여백과 목록 줄 안쪽 여백은 [l](16dp) — M3 Lists 기준.
 * 섹션 사이는 [xl](24dp).
 */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** 화면 좌우 여백. */
    val screen = l

    /** FAB 가 마지막 줄을 가리지 않게 목록 끝에 두는 여백. FAB 56dp + 위아래 16dp. */
    val fabClearance = 88.dp
}
