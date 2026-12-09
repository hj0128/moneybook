package com.hj0128.moneybook.ui.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.material3.TopAppBarDefaults
import com.hj0128.moneybook.ui.book.BookSwitchChip
import com.hj0128.moneybook.data.book.LedgerBook
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hj0128.moneybook.ui.designsystem.preview.PreviewSurface
import com.hj0128.moneybook.ui.designsystem.preview.ThemePreviews
import com.hj0128.moneybook.ui.designsystem.theme.Spacing

/**
 * 관리·상세 화면의 위쪽 바. 뒤로 가기와 제목이 늘 같은 자리에 있다.
 * [onBack] 이 없으면 하단 바의 최상위 화면이라 뒤로 버튼을 두지 않는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MbTopAppBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    // 하단 바 탭이면 넘긴다. 제목 위에 "● 집 ▾"를 두어 어느 탭에서든 가계부를 바꿀 수 있다.
    book: LedgerBook? = null,
) {
    TopAppBar(
        // 이름 줄이 붙으면 기본 높이에서는 제목이 눌린다. 내역 탭과 같은 높이다.
        expandedHeight = if (book != null) 88.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
        title = {
            Column {
                if (book != null) BookSwitchChip(book = book)
                TopBarTitleLine { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                }
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior,
        modifier = modifier,
    )
}

/**
 * 가계부 이름 밑의 제목 줄. 내역·통계의 날짜 줄(화살표 버튼 높이)과 높이를 맞춘다.
 * 높이가 다르면 상단 바가 가운데로 맞추면서 탭마다 가계부 이름의 자리가 달라진다.
 */
@Composable
fun TopBarTitleLine(content: @Composable () -> Unit) {
    Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) { content() }
}

/**
 * 상단 바 오른쪽의 추가 버튼.
 *
 * 떠 있는 버튼(FAB)은 목록 마지막 줄의 금액을 가렸다. 상단 바에 두면 아무것도 가리지 않고,
 * 채운 동그라미라 옆의 검색·정렬 아이콘보다 먼저 눈에 들어온다. 추가가 있는 화면은 모두 같은 자리다.
 */
@Composable
fun AddActionButton(contentDescription: String, onClick: () -> Unit) {
    FilledIconButton(onClick = onClick) {
        Icon(Icons.Rounded.Add, contentDescription = contentDescription)
    }
}

/**
 * 빈 화면 안내. 무엇이 없는지 한 줄, 왜 비었는지나 무엇을 하면 되는지 한 줄, 그리고 할 수 있으면 바로 할 버튼.
 *
 * "없습니다" 한 줄만 두면 데이터가 날아간 건지, 아직 안 넣은 건지, 무엇을 눌러야 하는지 알 수 없다.
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector = Icons.Outlined.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.xxl, vertical = Spacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(Spacing.l))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (description != null) {
            Spacer(Modifier.height(Spacing.s))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.xl))
            FilledTonalButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/**
 * 목록 구역 머리글. 날짜별 묶음, 주기별 묶음처럼 목록을 끊어 읽게 한다.
 * 배경은 표면보다 한 단계 짙은 색이라 다크 모드에서도 구역이 보인다.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = Spacing.screen, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/** 구역 제목만 있는 가벼운 머리글. 배경 없이 primary 글자로 구역을 연다(설정 목록 모양). */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(
            start = Spacing.screen,
            end = Spacing.screen,
            top = Spacing.l,
            bottom = Spacing.xs,
        ),
    )
}

/** 목록 줄 사이 구분선. [inset] 만큼 앞을 비워 앞쪽 아이콘·점 아래로는 선이 지나가지 않게 한다. */
@Composable
fun ListDivider(modifier: Modifier = Modifier, inset: Dp = Spacing.screen) {
    HorizontalDivider(
        modifier = modifier.padding(start = inset),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** 바텀시트 맨 위 제목 줄. 오른쪽에 "모두 해제" 같은 보조 동작을 둘 수 있다. */
@Composable
fun SheetTitle(
    title: String,
    modifier: Modifier = Modifier,
    action: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Spacing.xl, end = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = Spacing.m),
        )
        action()
    }
}

/**
 * 확인 다이얼로그. 지우기처럼 되돌릴 수 없는 일은 [destructive] 로 확인 버튼을 오류 색으로 칠한다.
 * 버튼 이름은 "확인" 대신 할 일("삭제")을 적는다. 무엇이 일어나는지 버튼만 보고도 안다.
 */
@Composable
fun ConfirmDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    text: String? = null,
    destructive: Boolean = false,
    dismissLabel: String = "취소",
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = text?.let { { Text(it) } },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel) } },
    )
}

/** 알리기만 하는 다이얼로그. 할 수 있는 일이 없으니 버튼은 하나다. */
@Composable
fun NoticeDialog(title: String, text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("확인") } },
    )
}

@ThemePreviews
@Composable
private fun EmptyStatePreview() {
    PreviewSurface {
        EmptyState(
            title = "이 달의 내역이 없습니다",
            description = "오른쪽 아래 + 로 첫 내역을 적어 보세요.",
            actionLabel = "내역 추가",
            onAction = {},
        )
    }
}

@ThemePreviews
@Composable
private fun SectionHeaderPreview() {
    PreviewSurface {
        Column {
            SectionHeader("11월 29일 (토)") {
                MoneyText(12_000, MoneyTone.EXPENSE, signed = false)
            }
            SectionLabel("매월")
        }
    }
}
