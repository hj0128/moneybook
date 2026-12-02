package com.hj0128.moneybook.ui.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hj0128.moneybook.ui.designsystem.preview.PreviewSurface
import com.hj0128.moneybook.ui.designsystem.preview.ThemePreviews
import com.hj0128.moneybook.ui.designsystem.theme.Spacing

/**
 * 알약 모양 토글. 둘(또는 몇) 중 하나를 고른다.
 *
 * 테두리 분할 버튼은 칸마다 선과 체크 표시가 붙어, 두 줄을 쌓으면 화면 위쪽이 버튼으로 가득 찬다.
 * 연한 바탕 하나 안에서 고른 칸만 채우면 무엇을 골랐는지는 색으로 바로 보이고 선이 없어 가볍다.
 * 화면 읽기에는 탭으로 읽힌다(하나만 고르는 묶음).
 */
@Composable
fun <T> PillToggle(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(3.dp)
            .selectableGroup(),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val container by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                animationSpec = tween(MbMotion.SHORT),
                label = "pill",
            )
            val content by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(MbMotion.SHORT),
                label = "pillText",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(container)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = label(option), style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
            }
        }
    }
}

@ThemePreviews
@Composable
private fun PillTogglePreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                PillToggle(listOf("카테고리", "결제수단"), "카테고리", {}, { it }, Modifier.weight(1.3f))
                PillToggle(listOf("지출", "수입"), "지출", {}, { it }, Modifier.weight(1f))
            }
        }
    }
}
