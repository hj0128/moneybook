package com.hj0128.moneybook.ui.ledger

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hj0128.moneybook.data.model.MonthlySummary
import com.hj0128.moneybook.data.model.TransactionDetail
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.ui.designsystem.component.ConfirmDialog
import com.hj0128.moneybook.ui.designsystem.component.EmptyState
import com.hj0128.moneybook.ui.designsystem.component.ListDivider
import com.hj0128.moneybook.ui.designsystem.component.MoneyText
import com.hj0128.moneybook.ui.designsystem.component.MoneyTone
import com.hj0128.moneybook.ui.designsystem.component.SectionHeader
import com.hj0128.moneybook.ui.designsystem.component.tone
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.ui.designsystem.theme.moneyCaption
import com.hj0128.moneybook.util.formatListHeader
import com.hj0128.moneybook.util.formatWon
import com.hj0128.moneybook.ui.designsystem.component.SummaryCard as BaseSummaryCard

/** 일별/월별 탭 위에 공통으로 올라가는 요약 카드. */
@Composable
fun SummaryCard(
    summary: MonthlySummary,
    modifier: Modifier = Modifier,
) {
    BaseSummaryCard(
        income = summary.income,
        expense = summary.expense,
        net = summary.net,
        modifier = modifier,
    )
}

/**
 * 내역 줄 앞쪽 요소(색 점·체크박스)가 차지하는 폭. M3 Lists 의 앞쪽 아이콘 자리(24dp)와 같다.
 * 폭을 고정해 둬야 점이든 체크박스든 제목 글자가 같은 자리에서 시작한다.
 */
private val LeadingSlot = 24.dp

/** 줄 여백(16) + 앞쪽 자리(24) + 간격(16): 제목 글자가 시작하는 자리. 구분선도 여기서부터 긋는다. */
private val TextStart = Spacing.screen + LeadingSlot + Spacing.l

/**
 * 하루치 묶음의 머리글. 일별 탭과 카테고리 상세, 검색이 같은 모양을 쓴다.
 *
 * 검색처럼 여러 해에 걸친 목록은 [label] 로 연도를 붙여 넘긴다.
 */
@Composable
fun DayHeader(group: DayGroup, label: String = group.date.formatListHeader()) {
    SectionHeader(title = label) {
        if (group.dayTotal.income > 0) {
            MoneyText(
                amount = group.dayTotal.income,
                tone = MoneyTone.INCOME,
                signed = false,
                style = MaterialTheme.typography.moneyCaption,
            )
        }
        if (group.dayTotal.expense > 0) {
            MoneyText(
                amount = group.dayTotal.expense,
                tone = MoneyTone.EXPENSE,
                signed = false,
                style = MaterialTheme.typography.moneyCaption,
            )
        }
    }
}

/**
 * 내역 한 줄. 길게 누르면 삭제를 요청한다.
 *
 * [selectionMode] 가 켜지면 색 점 자리에 체크박스가 들어서고 탭이 선택 토글이 된다.
 * 기본값이 꺼짐이라 일별 탭은 예전과 똑같이 동작한다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionRow(
    item: TransactionDetail,
    onLongClick: () -> Unit,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit = {},
    parts: List<TransactionDetail> = emptyList(),
) {
    if (parts.size > 1) {
        SplitTransactionRow(item, parts, onLongClick, onClick)
        return
    }
    val background by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        label = "selected",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            // 평소에는 탭이 '열어서 고치기', 선택 모드에서는 '고르기'다. 어느 쪽인지는
            // 부르는 쪽이 onClick 에 담아 넘긴다.
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                role = if (selectionMode) Role.Checkbox else null,
            )
            .heightIn(min = 56.dp)
            .padding(horizontal = Spacing.screen, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(LeadingSlot), contentAlignment = Alignment.Center) {
            if (selectionMode) {
                // 줄 전체가 눌리는 자리라 체크박스는 보여주기만 한다. 따로 누를 곳이 둘이면 헷갈린다.
                Checkbox(
                    checked = selected,
                    onCheckedChange = null,
                    modifier = Modifier.size(LeadingSlot),
                )
            } else {
                CategoryDot(item.categoryColor, size = 12)
            }
        }
        Spacer(Modifier.width(Spacing.l))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                // 손으로 넣지 않았는데 생긴 줄이다. 무엇인지 모르고 지우지 않게 표시해 둔다.
                if (item.recurringId != null) {
                    Spacer(Modifier.width(Spacing.xs))
                    Icon(
                        imageVector = Icons.Rounded.Autorenew,
                        contentDescription = "고정 지출",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.outline,
                    )
                }
            }
            // 메모(무엇을 샀는지)를 카테고리·결제수단보다 위에 둔다. 나눈 결제의 줄과 같은 순서라
            // 일별 탭에서 두 모양이 섞여도 같은 자리에 같은 값이 온다.
            // 카테고리·결제수단과 한 줄에 잇지 않는 건 메모 길이를 가늠할 수 없어서다.
            if (item.memo.isNotBlank()) {
                Text(
                    text = item.memo,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(Spacing.m))
        MoneyText(amount = item.amount, tone = item.type.tone)
    }
}

/**
 * 나눈 결제 한 줄. 위에는 결제 전체(거래처 · 총액), 아래에는 나눈 줄을 하나씩 펼친다.
 *
 * 줄마다 무엇을 샀는지(메모), 어디로 분류했는지, 얼마인지를 따로 보여준다. 메모를 쉼표로 이어 붙이면
 * 어느 메모가 어느 카테고리 것인지 알 수 없다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SplitTransactionRow(
    item: TransactionDetail,
    parts: List<TransactionDetail>,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
) {
    val tone = if (item.type == TransactionType.INCOME) MoneyTone.INCOME else MoneyTone.EXPENSE

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = Spacing.screen, vertical = Spacing.m),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 나눈 결제는 카테고리가 여럿이라 색 점 하나로 대표할 수 없다. 자리만 비워 제목 줄을 맞춘다.
            Spacer(Modifier.width(LeadingSlot + Spacing.l))
            Text(
                text = item.merchant.ifBlank { "나눈 결제" },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(Spacing.m))
            MoneyText(amount = item.amount, tone = tone)
        }
        parts.forEach { part -> SplitPartLine(part) }
    }
}

/** 나눈 줄 하나: ● 라면  편의점 | 체크/신용카드 ······ 6,000원 */
@Composable
private fun SplitPartLine(part: TransactionDetail) {
    Row(
        modifier = Modifier.padding(top = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(LeadingSlot), contentAlignment = Alignment.Center) {
            CategoryDot(part.categoryColor, size = 8)
        }
        Spacer(Modifier.width(Spacing.l))
        Column(modifier = Modifier.weight(1f)) {
            // 메모가 있으면 그게 이 줄의 이름이다("라면"). 없으면 카테고리로 대신한다.
            Text(
                text = part.memo.ifBlank { part.categoryName ?: "미분류" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = part.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(Spacing.m))
        Text(
            text = part.amount.formatWon(),
            style = MaterialTheme.typography.moneyCaption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 카테고리 색 점. 카테고리가 없으면(미분류) 외곽선 색이다. */
@Composable
private fun CategoryDot(argb: Int?, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(argb?.let { Color(it) } ?: MaterialTheme.colorScheme.outline),
    )
}

/**
 * 같은 날 내역 사이의 구분선.
 *
 * 글자가 시작하는 자리부터 긋는다. 화면 끝까지 같은 선이면 "날짜가 바뀜"과 "같은 날 다음 내역"이
 * 구분되지 않아 하루가 여러 덩어리로 잘려 보인다. 나눈 결제처럼 줄이 여럿인 내역도 어디서 끝나는지 이 선으로 보인다.
 * 그날 마지막 내역 아래에는 긋지 않는다. 다음 날짜 머리글이 그 역할을 한다.
 */
@Composable
fun TransactionDivider() {
    ListDivider(inset = TextStart)
}

/** 내역 지우기 확인. 길게 눌러 지울 때 실수로 지워지지 않게 한 번 묻는다. */
@Composable
fun DeleteTransactionDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        title = "이 내역을 삭제할까요?",
        text = "삭제하면 되돌릴 수 없습니다.",
        confirmLabel = "삭제",
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/** 목록 자리의 빈 화면 안내. 목록 화면들이 같은 모양을 쓴다. */
@Composable
fun EmptyPlaceholder(
    message: String,
    description: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    EmptyState(
        title = message,
        description = description,
        actionLabel = actionLabel,
        onAction = onAction,
    )
}
