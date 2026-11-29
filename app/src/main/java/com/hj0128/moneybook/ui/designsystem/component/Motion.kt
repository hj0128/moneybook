package com.hj0128.moneybook.ui.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue

/** 움직임 길이. M3 의 짧은 전환(200~300ms) 안에서만 쓴다. 길면 숫자를 읽기 전에 기다리게 된다. */
object MbMotion {
    const val SHORT = 200
    const val MEDIUM = 300
}

/**
 * 막대 길이를 바뀐 값까지 미끄러지듯 늘이고 줄인다.
 *
 * 기간을 넘기거나 내역을 고쳤을 때 막대가 뚝 바뀌면 어느 막대가 얼마나 변했는지 놓친다.
 * 처음 그릴 때는 움직이지 않는다(첫 값에서 시작한다). 화면을 열 때마다 막대가 차오르면 번거롭다.
 */
@Composable
fun animatedFraction(target: Float): Float {
    val value by animateFloatAsState(
        targetValue = target.coerceIn(0f, 1f),
        animationSpec = tween(MbMotion.MEDIUM),
        label = "bar",
    )
    return value
}
