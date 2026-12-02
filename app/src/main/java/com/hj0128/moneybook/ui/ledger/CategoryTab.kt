package com.hj0128.moneybook.ui.ledger

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hj0128.moneybook.ui.designsystem.theme.moneyTitle
import com.hj0128.moneybook.ui.designsystem.theme.moneyHero
import com.hj0128.moneybook.ui.designsystem.theme.moneyCaption
import com.hj0128.moneybook.ui.designsystem.component.animatedFraction
import com.hj0128.moneybook.ui.designsystem.theme.moneyRow
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.data.model.AccountBalance
import java.time.LocalDate
import com.hj0128.moneybook.data.model.PerformanceCycle
import com.hj0128.moneybook.data.model.CategorySortOrder
import com.hj0128.moneybook.data.model.CategoryTotal
import com.hj0128.moneybook.data.model.PeriodMode
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.data.model.UncategorizedTotal
import com.hj0128.moneybook.ui.designsystem.component.RangePickerDialog
import com.hj0128.moneybook.ui.designsystem.component.UsageGauge
import com.hj0128.moneybook.ui.designsystem.component.remainingWord
import com.hj0128.moneybook.ui.designsystem.theme.LocalLedgerColors
import com.hj0128.moneybook.util.formatWon
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

private val breakdownTypes = listOf(TransactionType.EXPENSE, TransactionType.INCOME)

private val breakdownBases = BreakdownBasis.entries

/**
 * 카테고리별 탭: 선택한 기간의 지출(또는 수입)이 어디로 갔는지 비중 순으로 보여준다.
 * 기준을 결제수단으로 바꾸면 같은 화면에서 어떤 수단으로 얼마 썼는지를 본다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryTab(
    viewModel: LedgerViewModel,
    onOpenCategory: (categoryId: Long) -> Unit,
    onOpenUncategorized: () -> Unit,
    onOpenAccount: (accountId: Long) -> Unit,
    onOpenBudget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.categoryState.collectAsStateWithLifecycle()
    val customRange by viewModel.customRange.collectAsStateWithLifecycle()
    val ledgerColors = LocalLedgerColors.current
    val listState = rememberLazyListState()
    var pickingRange by remember { mutableStateOf(false) }

    // 줄 순서가 통째로 바뀌면 보고 있던 자리는 의미가 없어진다. 그대로 두면 정렬을 바꾼 직후
    // 목록 한가운데를 보게 되고, 1위가 화면 위로 밀려 올라가 안 보인다.
    LaunchedEffect(state.sortOrder, state.type, state.period, state.basis) {
        listState.scrollToItem(0)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 무엇으로 묶을지가 가장 큰 갈래라 맨 위에 둔다. 그 아래가 수입/지출, 그 아래가 기간이다.
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.l, end = Spacing.l, top = Spacing.m, bottom = Spacing.xs),
        ) {
            breakdownBases.forEachIndexed { index, basis ->
                SegmentedButton(
                    selected = basis == state.basis,
                    onClick = { viewModel.selectCategoryBasis(basis) },
                    shape = SegmentedButtonDefaults.itemShape(index, breakdownBases.size),
                ) {
                    Text(basis.label)
                }
            }
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.l, end = Spacing.l, top = Spacing.xs, bottom = Spacing.s),
        ) {
            breakdownTypes.forEachIndexed { index, type ->
                SegmentedButton(
                    selected = type == state.type,
                    onClick = { viewModel.selectCategoryType(type) },
                    shape = SegmentedButtonDefaults.itemShape(index, breakdownTypes.size),
                ) {
                    Text(type.label)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.l, end = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PeriodModeSelector(
                selected = state.period.mode,
                onSelect = { mode ->
                    // "기간"은 이미 골라져 있어도 다시 누르면 날짜를 고친다. 따로 고치는 버튼을 두지 않는다.
                    if (mode == PeriodMode.RANGE) pickingRange = true else viewModel.selectCategoryMode(mode)
                },
            )
            Spacer(Modifier.weight(1f))
            SortSelector(
                selected = state.sortOrder,
                onSelect = viewModel::selectCategorySortOrder,
            )
        }

        if (pickingRange) {
            // 전에 고른 기간이 있으면 그걸로 연다. 매달 같은 카드 명세서 기간을 다시 고르는 일이 많다.
            val initial = customRange ?: state.period
            RangePickerDialog(
                initialStart = initial.start,
                initialEnd = initial.end,
                onConfirm = { start, end ->
                    viewModel.selectCustomRange(start, end)
                    pickingRange = false
                },
                onDismiss = { pickingRange = false },
            )
        }

        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = Spacing.xl)) {
            // 어떤 버튼을 눌러도 맨 위는 같은 카드다. 합계는 여기 한 번만 적는다.
            item(key = "summary") {
                StatsSummaryCard(state = state, onOpenBudget = onOpenBudget)
            }
            if (state.isEmpty) {
                item(key = "empty") {
                    Text(
                        text = "${state.period.thisLabel}에는 ${state.type.label} 내역이 없습니다.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.xxl),
                    )
                }
            }
            items(state.totals, key = { "${state.basis}-${it.categoryId}" }) { item ->
                CategoryRow(
                    item = item,
                    ratio = state.ratioOf(item),
                    limit = state.limitOf(item),
                    budget = state.budgetOf(item),
                    onClick = {
                        when (state.basis) {
                            BreakdownBasis.CATEGORY -> onOpenCategory(item.categoryId)
                            BreakdownBasis.ACCOUNT -> onOpenAccount(item.categoryId)
                        }
                    },
                )
            }
            // 미분류는 항상 맨 아래. 정리해야 할 것이지 카테고리가 아니다.
            if (!state.uncategorized.isEmpty) {
                item(key = "uncategorized") {
                    UncategorizedRow(
                        total = state.uncategorized,
                        ratio = state.ratioOf(state.uncategorized.total),
                        onClick = onOpenUncategorized,
                    )
                }
            }
        }
    }
}

/**
 * 한 달씩 볼지, 한 해를 통째로 볼지, 날짜를 직접 고를지. 일별 탭의 전체/수입/지출 칩과 같은 자리, 같은 모양이다.
 *
 * 년을 고르면 상단 제목과 화살표도 한 해 단위로 바뀐다. 기간을 고르면 그 기간 길이만큼 움직인다.
 */
@Composable
private fun PeriodModeSelector(
    selected: PeriodMode,
    onSelect: (PeriodMode) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        PeriodMode.entries.forEach { mode ->
            FilterChip(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                label = { Text(mode.label) },
            )
        }
    }
}

/**
 * 정렬 기준 선택.
 *
 * 일별 탭은 방향이 둘뿐이라 눌러 뒤집는 버튼이지만, 여기는 셋이라 눌러 돌리면
 * 원하는 것을 지나칠 수 있다. 무엇을 고를 수 있는지 펼쳐 보여준다.
 */
@Composable
private fun SortSelector(
    selected: CategorySortOrder,
    onSelect: (CategorySortOrder) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    // 메뉴는 누른 버튼 자리에서 펼쳐져야 한다. Box 로 묶어야 그 위치를 기준으로 잡는다.
    Box {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics {
                contentDescription = "정렬 ${selected.label}. 눌러서 변경"
            },
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(text = selected.label, style = MaterialTheme.typography.labelLarge)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CategorySortOrder.entries.forEach { order ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = order.label,
                            fontWeight = if (order == selected) FontWeight.SemiBold
                            else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(order)
                    },
                )
            }
        }
    }
}

/**
 * 미분류 줄.
 *
 * 카테고리 색 대신 테두리만 있는 회색 점을 쓴다. 색을 주면 정상 카테고리처럼 보이는데,
 * 이건 그냥 두면 안 되는 줄이라 다르게 보여야 한다.
 */
@Composable
private fun UncategorizedRow(
    total: UncategorizedTotal,
    ratio: Float,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "미분류 내역 정리", onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
            Spacer(Modifier.width(Spacing.m))
            Text(
                text = "미분류",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(Spacing.s))
            Text(
                text = "${total.entryCount}건",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${(ratio * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(Spacing.m))
            Text(
                text = total.total.formatWon(),
                style = MaterialTheme.typography.moneyRow,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(Spacing.s))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            if (ratio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction(ratio))
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(MaterialTheme.colorScheme.outline),
                )
            }
        }
    }
}

/**
 * 결제수단 줄 아래의 짧은 줄들. 예산 줄과 같은 "이름 기준 · 남은 것" 모양이다.
 * - 한도: "올해 한도 1,000,000원 · 157,500원 남음"
 * - 실적: "실적 700,000원 · 129,400원 남음" — 쓴 돈은 같은 줄 오른쪽에 있으니 다시 적지 않는다
 * - 결제: "12/14 결제 · 1,203,400원" — 결제일을 적은 신용카드만
 *
 * 셋 다 보고 있는 기간과 상관없이 늘 지금 기준이다. 지난 달을 보고 있어도 "지금 얼마 남았나"가 궁금하다.
 */
@Composable
private fun AccountNotes(account: AccountBalance) {
    val expense = LocalLedgerColors.current.expense
    account.limitAmount?.takeIf { account.hasLimit }?.let { limit ->
        NoteLine(
            lead = "${account.limitPeriodLabel} 한도 ${limit.formatWon()} · ",
            trail = remainingWord(account.limitRemaining),
            trailColor = if (account.limitRemaining < 0) expense else null,
        )
    }
    if (account.hasPerformance) {
        val target = account.performanceNextTarget ?: account.performanceTiers.last()
        NoteLine(
            lead = "실적 ${target.formatWon()} · ",
            trail = if (account.performanceAchieved) "달성" else remainingWord(account.performanceRemaining),
            // 못 채웠는데 주기가 이레도 안 남았으면 빨강. 그 전에는 굳이 재촉하지 않는다.
            trailColor = if (account.performanceEndingSoon()) expense else null,
        )
    }
    account.billingPaymentDate?.takeIf { account.hasBilling }?.let { date ->
        NoteLine(lead = "${date.monthValue}/${date.dayOfMonth} 결제 · ", trail = account.billingAmount.formatWon(), trailColor = null)
    }
}

/** 실적을 못 채웠고 이번 주기가 이레 안에 끝나는지. */
private fun AccountBalance.performanceEndingSoon(today: LocalDate = LocalDate.now()): Boolean {
    val period = performancePeriod ?: return false
    if (performanceAchieved) return false
    val end = PerformanceCycle.current(period, performanceStartDay, today).end
    return !end.isAfter(today.plusDays(6))
}

@Composable
private fun NoteLine(lead: String, trail: String, trailColor: Color?) {
    Row(modifier = Modifier.padding(start = Spacing.xl, top = Spacing.xxs)) {
        Text(lead, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = trail,
            style = MaterialTheme.typography.bodySmall,
            color = trailColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 통계 맨 위 요약 카드. 어떤 버튼(카테고리/결제수단, 지출/수입, 월/년/기간)을 눌러도 같은 모양이다.
 * 위에 합계를 크게, 아래 두 칸은 그 화면에서 합계 다음으로 궁금한 것.
 * - 카테고리 지출에 예산이 있으면: 예산 | 남음(초과). 합계 - 예산 이 그대로 초과다
 * - 결제수단 지출에 결제일 적은 신용카드가 있으면: 결제 예정 | 다음 결제
 * - 그 밖: 건수 | 하루(월) 평균. 카테고리 상세 위 카드와 같은 값이다
 */
@Composable
private fun StatsSummaryCard(state: CategoryUiState, onOpenBudget: () -> Unit) {
    val expense = LocalLedgerColors.current.expense
    val onSurface = MaterialTheme.colorScheme.onSurface
    val isExpense = state.type == TransactionType.EXPENSE
    val budget = state.budgetTotalForSum?.takeIf { isExpense && state.basis == BreakdownBasis.CATEGORY }
    val billing = state.limitAccounts.filter { it.hasBilling }
        .takeIf { isExpense && state.basis == BreakdownBasis.ACCOUNT && it.isNotEmpty() }
    val cells: List<Triple<String, String, Color>> = when {
        budget != null -> {
            val remaining = budget - state.sum
            listOf(
                Triple("예산", budget.formatWon(), onSurface),
                if (remaining < 0) Triple("초과", (-remaining).formatWon(), expense)
                else Triple("남음", remaining.formatWon(), onSurface),
            )
        }
        billing != null -> {
            val next = billing.mapNotNull { it.billingPaymentDate }.min()
            listOf(
                Triple("결제 예정", billing.sumOf { it.billingAmount }.formatWon(), onSurface),
                Triple("다음 결제", "${next.monthValue}/${next.dayOfMonth}", onSurface),
            )
        }
        else -> listOf(
            Triple("건수", "${state.entryCount}건", onSurface),
            Triple(state.period.averageLabel, state.period.averageOf(state.sum).formatWon(), onSurface),
        )
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s)
            // 예산을 보여줄 때만 누를 수 있다. 예산을 고치는 곳으로 간다.
            .then(if (budget != null) Modifier.clickable(onClickLabel = "예산 보기", onClick = onOpenBudget) else Modifier),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.l)) {
            Text(
                text = state.type.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = state.sum.formatWon(), style = MaterialTheme.typography.moneyHero, maxLines = 1)
            Spacer(Modifier.height(Spacing.m))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                cells.forEach { (label, value, color) ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(value, style = MaterialTheme.typography.moneyTitle, color = color, maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * 예산 있는 카테고리 줄 아래의 한 줄. "예산 550,000원 · 113,600원 초과".
 * 쓴 돈은 같은 줄 오른쪽에 크게 있으니 되풀이하지 않는다. 넘긴 금액만 지출 색이다.
 */
@Composable
private fun BudgetNote(spent: Long, budget: Long) {
    val remaining = budget - spent
    val over = remaining < 0
    Row(modifier = Modifier.padding(start = Spacing.xl, top = Spacing.xxs)) {
        Text(
            text = "예산 ${budget.formatWon()} · ",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = remainingWord(remaining),
            style = MaterialTheme.typography.bodySmall,
            color = if (over) LocalLedgerColors.current.expense else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategoryRow(
    item: CategoryTotal,
    ratio: Float,
    onClick: () -> Unit,
    limit: AccountBalance? = null,
    budget: Long? = null,
) {
    val color = Color(item.colorArgb)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "${item.name} 내역 보기", onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(Spacing.m))
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.width(Spacing.s))
            Text(
                text = "${item.entryCount}건",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${(ratio * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(Spacing.m))
            Text(
                text = item.total.formatWon(),
                style = MaterialTheme.typography.moneyRow,
            )
            // 눌러서 들어갈 수 있다는 표시. 없으면 합계만 보여주는 목록으로 읽힌다.
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        limit?.let { AccountNotes(it) }
        budget?.let { BudgetNote(spent = item.total, budget = it) }
        Spacer(Modifier.height(Spacing.s))
        // 비중 막대는 카테고리 색을 그대로 쓴다. 목록의 색 점과 같은 색이라 눈으로 잇기 쉽다.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            if (ratio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction(ratio))
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(color),
                )
            }
        }
    }
}
