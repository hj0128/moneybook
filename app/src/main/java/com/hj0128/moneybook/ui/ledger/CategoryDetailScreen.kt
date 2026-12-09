package com.hj0128.moneybook.ui.ledger

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hj0128.moneybook.ui.designsystem.theme.moneyTitle
import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.ui.designsystem.component.BenefitCard
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.data.local.entity.CategoryEntity
import com.hj0128.moneybook.data.model.CategoryTotal
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.ui.designsystem.component.LimitGauge
import com.hj0128.moneybook.ui.designsystem.component.PerformanceGauge
import com.hj0128.moneybook.ui.designsystem.component.UsageGauge
import com.hj0128.moneybook.ui.designsystem.theme.LocalLedgerColors
import com.hj0128.moneybook.util.formatWon
import com.hj0128.moneybook.data.model.LedgerPeriod
import kotlin.math.roundToInt

/**
 * 카테고리 상세: 카테고리별 탭에서 한 줄을 눌렀을 때 그 카테고리의 그 기간 내역만 보여준다.
 *
 * 넘겨받은 기간(한 달 또는 한 해)으로 시작하고, 위의 ‹ › 로 같은 단위만큼 옮길 수 있다.
 * 지난달과 견주려고 목록으로 나갔다 다시 들어오는 번거로움을 없앤다.
 * 뒤로 가면 목록은 원래 보던 기간 그대로다. 여기서 옮긴 기간을 목록까지 끌고 가면
 * 목록에서 무엇을 보고 있었는지 잃는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    source: DetailSource,
    period: LedgerPeriod,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** 소계 줄이 또 나뉜 카테고리일 때 그 상세로 들어간다. */
    onOpenCategory: (categoryId: Long, period: LedgerPeriod) -> Unit = { _, _ -> },
    viewModel: CategoryDetailViewModel = viewModel(
        factory = CategoryDetailViewModel.factory(source, period)
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // 제목의 기간은 내역보다 먼저 바뀌어야 한다. 불러오는 동안 이전 기간 이름이 남으면 안 눌린 줄 안다.
    val currentPeriod by viewModel.period.collectAsStateWithLifecycle()
    val inSelectionMode by viewModel.selectionMode.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val assignable by viewModel.assignableCategories.collectAsStateWithLifecycle()
    val assignableAccounts by viewModel.assignableAccounts.collectAsStateWithLifecycle()
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }
    /**
     * 추이를 볼 소분류. null 이면 카테고리 전체.
     * 재분류로 그 소분류 내역이 다 빠져 줄이 사라지면 전체로 돌아간다. 빈 막대만 남으면 고장 난 줄 안다.
     */
    var pickedChildId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedChild = state.childTotals.firstOrNull { it.categoryId == pickedChildId }
    val visibleGroups = remember(state, selectedChild) { state.groupsOf(selectedChild?.categoryId) }
    var showAssignSheet by remember { mutableStateOf(false) }
    var showAssignAccount by remember { mutableStateOf(false) }
    var showMoveMenu by remember { mutableStateOf(false) }

    // 선택 모드에서 뒤로가기는 화면을 나가는 대신 선택을 푼다.
    BackHandler(enabled = inSelectionMode) { viewModel.exitSelection() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = { if (inSelectionMode) viewModel.exitSelection() else onBack() },
                    ) {
                        if (inSelectionMode) {
                            Icon(Icons.Rounded.Close, contentDescription = "선택 해제")
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                        }
                    }
                },
                title = {
                    if (inSelectionMode) {
                        Text("${selectedIds.size}건 선택")
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            state.categoryColor?.let { argb ->
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb)),
                                )
                                Spacer(Modifier.width(Spacing.s))
                            }
                            Text(
                                text = state.categoryName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    if (inSelectionMode) {
                        TextButton(
                            onClick = {
                                viewModel.selectAll(visibleGroups.flatMap { group -> group.items.map { it.id } })
                            },
                        ) { Text("전체") }
                        // 카테고리와 결제수단 중 무엇을 바꿀지 먼저 고른다. 버튼을 둘 두면 상단바가 넘친다.
                        Box {
                            TextButton(
                                onClick = { showMoveMenu = true },
                                enabled = selectedIds.isNotEmpty(),
                            ) { Text("옮기기") }
                            DropdownMenu(
                                expanded = showMoveMenu,
                                onDismissRequest = { showMoveMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("카테고리 바꾸기") },
                                    onClick = {
                                        showMoveMenu = false
                                        showAssignSheet = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("${state.type.accountLabel} 바꾸기") },
                                    onClick = {
                                        showMoveMenu = false
                                        showAssignAccount = true
                                    },
                                )
                            }
                        }
                    } else if (!state.isEmpty) {
                        IconButton(onClick = viewModel::startSelection) {
                            Icon(Icons.Rounded.Checklist, contentDescription = "선택해서 옮기기")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            // 목록과 함께 스크롤하지 않는다. 내려가서 보다가도 바로 다음 달로 넘길 수 있어야 한다.
            DetailPeriodBar(
                label = currentPeriod.label,
                enabled = !inSelectionMode,
                onPrevious = viewModel::showPrevious,
                onNext = viewModel::showNext,
            )
            if (state.isEmpty) {
                state.account?.let { account ->
                    BenefitCard(account, Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s))
                    // 내역이 없는 달에도 한도·실적은 지금 주기 기준이라 그대로 보여준다.
                    if (account.hasLimit) LimitGauge(account, Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s))
                    if (account.hasPerformance) PerformanceGauge(account, Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s))
                }
                CategoryDetailHeader(state)
                EmptyPlaceholder("${state.period.label}에는\n${state.categoryName} 내역이 없습니다.")
            } else {
                // 요약·소분류·추이도 목록과 함께 스크롤한다. 한 해를 보면 위에 쌓이는 게 많아서
                // 고정해 두면 정작 내역 칸이 몇 줄 안 남는다.
                LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                    // 카드 혜택은 맨 위에. 등록해 둔 혜택은 기간과 상관없이 같다.
                    state.account?.let { account ->
                        item(key = "benefit") {
                            BenefitCard(account, Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s))
                        }
                    }
                    item(key = "summary") {
                        CategoryDetailHeader(state)
                    }
                    // 한도는 보고 있는 기간과 상관없이 늘 지금 주기(올해/이번 달) 기준이다.
                    // 막대에 "올해"가 함께 적혀 있어 지난 해를 보는 중이어도 헷갈리지 않는다.
                    state.account?.takeIf { it.hasLimit }?.let { account ->
                        item(key = "limit") {
                            LimitGauge(
                                account = account,
                                modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                            )
                        }
                    }
                    state.account?.takeIf { it.hasPerformance }?.let { account ->
                        item(key = "performance") {
                            PerformanceGauge(
                                account = account,
                                modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                            )
                        }
                    }
                    items(state.childGauges, key = { "gauge-${it.id}" }) { child ->
                        Column(modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(child.colorArgb)),
                                )
                                Spacer(Modifier.width(Spacing.s))
                                Text(
                                    text = child.name,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            Spacer(Modifier.height(Spacing.s))
                            LimitGauge(account = child)
                            if (child.hasLimit && child.hasPerformance) Spacer(Modifier.height(Spacing.m))
                            PerformanceGauge(account = child)
                        }
                    }
                    // 예산은 보고 있는 달 기준이다. 지난달로 넘기면 그 달에 예산을 지켰는지 본다.
                    state.budget?.let { budget ->
                        item(key = "budget") {
                            UsageGauge(
                                // 기간은 화면 위에 이미 적혀 있다. "11월 예산"처럼 되풀이하지 않는다.
                                periodLabel = "예산",
                                used = state.total,
                                limit = budget,
                                color = state.categoryColor?.let { Color(it) } ?: MaterialTheme.colorScheme.primary,
                                accessibilityName = state.categoryName,
                                modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                            )
                        }
                    }
                    if (state.showsTrend) {
                        item(key = "trend") {
                            TrendChart(state, selectedChild)
                        }
                    }
                    if (state.hasBreakdown) {
                        item(key = "breakdown") {
                            ChildBreakdown(
                                state = state,
                                selectedId = selectedChild?.categoryId,
                                // 같은 줄을 다시 누르면 전체로 돌아간다. 따로 "전체" 버튼을 두지 않아도 된다.
                                onSelect = { id -> pickedChildId = id.takeIf { it != pickedChildId } },
                                onOpen = { id -> onOpenCategory(id, currentPeriod) },
                            )
                        }
                    }
                    visibleGroups.forEach { group ->
                        item(key = "header-${group.date}") {
                            DayHeader(group)
                        }
                        items(group.items, key = { it.id }) { item ->
                            TransactionRow(
                                item = item,
                                selectionMode = inSelectionMode,
                                selected = item.id in selectedIds,
                                onClick = { viewModel.toggleSelection(item.id) },
                                // 선택 모드에서는 길게 눌러도 삭제되지 않는다. 실수로 지우기 쉽다.
                                onLongClick = {
                                    if (inSelectionMode) {
                                        viewModel.toggleSelection(item.id)
                                    } else {
                                        pendingDeleteId = item.id
                                    }
                                },
                            )
                            if (item.id != group.items.last().id) TransactionDivider()
                        }
                    }
                }
            }
        }
    }

    if (showAssignSheet) {
        AssignCategoryDialog(
            categories = assignable,
            count = selectedIds.size,
            onDismiss = { showAssignSheet = false },
            onSelect = { categoryId ->
                viewModel.assignSelected(categoryId)
                showAssignSheet = false
            },
        )
    }

    if (showAssignAccount) {
        AssignAccountDialog(
            accounts = assignableAccounts,
            count = selectedIds.size,
            title = state.type.accountLabel,
            onDismiss = { showAssignAccount = false },
            onSelect = { accountId ->
                viewModel.assignSelectedAccount(accountId)
                showAssignAccount = false
            },
        )
    }

    pendingDeleteId?.let { id ->
        DeleteTransactionDialog(
            onConfirm = {
                viewModel.delete(id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null },
        )
    }
}

/** 합계 · 건수 · 평균(한 달이면 하루, 한 해면 월). 일별 탭의 SummaryCard 와 같은 자리에 같은 모양으로 둔다. */
@Composable
private fun CategoryDetailHeader(state: CategoryDetailUiState) {
    val ledgerColors = LocalLedgerColors.current
    val totalColor = when (state.type) {
        TransactionType.INCOME -> ledgerColors.income
        else -> ledgerColors.expense
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.l),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            HeaderItem("총액", state.total.formatWon(), totalColor)
            HeaderItem("건수", "${state.entryCount}건", MaterialTheme.colorScheme.onSurface)
            HeaderItem(
                label = state.averageLabel,
                value = state.average.formatWon(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * 추이 막대. 한 해를 보면 1~12월, 한 달을 보면 1주차·2주차 … 달력 주별.
 * "그 기간 안에서 언제 많이 나갔나"를 보여준다. 다른 기간과의 비교는 넣지 않는다.
 *
 * 막대마다 금액을 적으면 숫자가 겹쳐 읽을 수 없다. 대신 누른 칸 하나만 위에 크게
 * 적는다. 처음에는 가장 많이 쓴 칸을 골라 둔다. 그게 이 그래프에서 제일 먼저 궁금한 답이다.
 */
@Composable
private fun TrendChart(state: CategoryDetailUiState, child: CategoryTotal?) {
    val bars = state.trend(child?.categoryId)
    val maxValue = bars.maxOfOrNull { it.amount } ?: 0L
    val peakIndex = bars.indexOfFirst { it.amount == maxValue }.coerceAtLeast(0)
    // 다른 기간·카테고리로 바뀌면 고른 칸도 그 데이터의 최대 칸으로 다시 잡는다.
    var selectedIndex by remember(bars) { mutableStateOf(peakIndex) }
    val selectedBar = bars.getOrNull(selectedIndex)
    val barColor = (child?.colorArgb ?: state.categoryColor)?.let { Color(it) }
        ?: MaterialTheme.colorScheme.outline

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                // 소분류를 골랐으면 제목에 적는다. 막대 색만으로는 무엇의 추이인지 확신하기 어렵다.
                text = child?.let { "${state.trendTitle} · ${it.name}" } ?: state.trendTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            selectedBar?.let { bar ->
                Text(
                    text = "${bar.label} ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (bar.isFuture) "-" else bar.amount.formatWon(),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
        Spacer(Modifier.height(Spacing.m))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(TrendBarMaxHeight),
            verticalAlignment = Alignment.Bottom,
        ) {
            bars.forEachIndexed { index, bar ->
                val selected = index == selectedIndex
                val fraction = if (maxValue <= 0L) 0f else (bar.amount.toDouble() / maxValue).toFloat()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(onClickLabel = "${bar.label} 금액 보기") { selectedIndex = index }
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${bar.label} ${bar.amount.formatWon()}"
                        },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            // 주별은 칸이 넓어 막대가 뭉툭해진다. 폭을 줄여 달별 막대와 비슷한 굵기로 둔다.
                            .padding(horizontal = if (bars.size > 6) Spacing.xs else Spacing.l)
                            .fillMaxWidth()
                            // 0원인 칸도 바닥에 얇게 남긴다. 아예 비면 그 칸이 빠진 줄 안다.
                            .height(TrendBarMaxHeight * fraction.coerceIn(0f, 1f) + 2.dp)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(
                                when {
                                    bar.isFuture -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    selected -> barColor
                                    // 고르지 않은 칸은 옅게. 고른 칸이 어느 것인지 색으로 바로 보인다.
                                    else -> barColor.copy(alpha = 0.35f)
                                }
                            ),
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Row(modifier = Modifier.fillMaxWidth()) {
            bars.forEachIndexed { index, bar ->
                val selected = index == selectedIndex
                Text(
                    text = bar.axisLabel,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

private val TrendBarMaxHeight = 96.dp

/**
 * 소분류별 소계. "식비 75,500원" 다음에 "외식 55,000 / 마트 20,500" 을 보여주는 자리다.
 *
 * 이 화면의 존재 이유라서 목록보다 위에 둔다. 아래 내역은 개별 건을 확인하는 용도고,
 * 어디에 쏠렸는지는 여기서 한눈에 끝나야 한다.
 */
/** ‹ 2026년 10월 › . 메인 화면 상단과 같은 모양이라 같은 동작으로 읽힌다. */
@Composable
private fun DetailPeriodBar(
    label: String,
    enabled: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious, enabled = enabled) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "이전")
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = Spacing.s),
        )
        IconButton(onClick = onNext, enabled = enabled) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "다음")
        }
    }
}

@Composable
private fun ChildBreakdown(
    state: CategoryDetailUiState,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    onOpen: (Long) -> Unit,
) {
    // 고르면 아래 내역과 위 추이 막대가 함께 그 줄로 좁혀진다.
    // 그 밑이 또 나뉜 줄은 그 카테고리 상세로 들어간다(통계 탭에서 줄을 누를 때와 같다).
    val selectable = state.breakdownFiltersTrend
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s, vertical = Spacing.xs),
    ) {
        Text(
            text = state.breakdownLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.s),
        )
        Spacer(Modifier.height(Spacing.s))
        state.childTotals.forEach { child ->
            val drillable = child.categoryId in state.drillableIds
            val selected = child.categoryId == selectedId && !drillable
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .then(
                        if (selected) {
                            Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                        } else {
                            Modifier
                        }
                    )
                    .clickable(
                        enabled = selectable || drillable,
                        onClickLabel = if (drillable) "${child.name} 열기" else "${child.name} 추이 보기",
                    ) { if (drillable) onOpen(child.categoryId) else onSelect(child.categoryId) }
                    .padding(horizontal = Spacing.s, vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(child.colorArgb)),
                )
                Spacer(Modifier.width(Spacing.m))
                Text(
                    text = child.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(Spacing.s))
                Text(
                    text = "${child.entryCount}건",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${(state.childRatioOf(child) * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(Spacing.m))
                Text(
                    text = child.total.formatWon(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (state.drillableIds.isNotEmpty()) {
                    // 줄마다 끝이 같은 자리에 오도록, 들어갈 수 없는 줄도 자리는 비워 둔다.
                    Box(Modifier.size(18.dp)) {
                        if (drillable) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 고른 내역을 어느 카테고리로 옮길지 고른다.
 *
 * 트리를 다시 그리는 대신 "식비 > 외식" 처럼 한 줄로 낸다. 다이얼로그에서 계층을
 * 그리면 세로로만 길어지고, 어차피 고를 수 있는 건 리프뿐이라 계층이 필요 없다.
 */
@Composable
private fun AssignCategoryDialog(
    categories: List<AssignableCategory>,
    count: Int,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${count}건을 옮길 카테고리") },
        text = {
            if (categories.isEmpty()) {
                Text("옮길 카테고리가 없습니다.")
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    categories.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(item.category.id) }
                                .padding(vertical = Spacing.m),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(item.category.colorArgb)),
                            )
                            Spacer(Modifier.width(Spacing.m))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )
}

/**
 * 고른 내역을 어느 자산으로 옮길지 고른다. 카테고리 옮기기와 같은 모양이다("체크카드 > 국민").
 *
 * 잔액과 한도·실적은 내역에서 그때그때 세므로, 옮기면 두 자산 숫자가 함께 바로 바뀐다.
 */
@Composable
private fun AssignAccountDialog(
    accounts: List<AssignableAccount>,
    count: Int,
    title: String,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${count}건을 옮길 $title") },
        text = {
            if (accounts.isEmpty()) {
                Text("옮길 곳이 없습니다.")
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    accounts.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(item.account.id) }
                                .padding(vertical = Spacing.m),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(item.account.colorArgb)),
                            )
                            Spacer(Modifier.width(Spacing.m))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )
}

@Composable
private fun HeaderItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = color,
        )
    }
}
