package com.hj0128.moneybook.ui.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hj0128.moneybook.ui.designsystem.preview.PreviewSurface
import com.hj0128.moneybook.ui.designsystem.preview.ThemePreviews
import com.hj0128.moneybook.ui.designsystem.theme.Spacing

/**
 * 색 동그라미 안의 아이콘. 메뉴 줄 앞에 둔다.
 *
 * 회색 선 아이콘만 늘어놓으면 줄이 다 비슷해 보여 글자를 읽어야 찾는다.
 * 기능마다 색을 하나씩 주면 "분홍 돼지저금통이 예산"처럼 그림만 보고도 찾는다.
 * 바탕은 같은 색을 옅게 깔아 라이트·다크 어디서나 아이콘이 또렷하다.
 */
@Composable
fun IconBadge(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

/** 메뉴마다 고정한 색. 카테고리 팔레트와 같은 계열이라 앱 안에서 튀지 않는다. */
object BadgeColors {
    val pink = Color(0xFFEC407A)
    val blue = Color(0xFF42A5F5)
    val orange = Color(0xFFFFA726)
    val teal = Color(0xFF26A69A)
    val indigo = Color(0xFF5C6BC0)
    val purple = Color(0xFFAB47BC)
}

@ThemePreviews
@Composable
private fun IconBadgePreview() {
    PreviewSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            IconBadge(Icons.Rounded.Savings, BadgeColors.pink)
            IconBadge(Icons.Rounded.EventRepeat, BadgeColors.blue)
            IconBadge(Icons.Rounded.Category, BadgeColors.orange)
            IconBadge(Icons.Rounded.AutoStories, BadgeColors.teal)
            IconBadge(Icons.Rounded.CloudUpload, BadgeColors.indigo)
            IconBadge(Icons.Rounded.Palette, BadgeColors.purple)
        }
    }
}
