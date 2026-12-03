package com.hj0128.moneybook.ui.account

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.ui.designsystem.component.BenefitCard
import com.hj0128.moneybook.ui.designsystem.component.LimitGauge
import com.hj0128.moneybook.ui.designsystem.component.MbTopAppBar
import com.hj0128.moneybook.ui.designsystem.component.MoneyText
import com.hj0128.moneybook.ui.designsystem.component.MoneyTone
import com.hj0128.moneybook.ui.designsystem.component.PerformanceGauge
import com.hj0128.moneybook.ui.designsystem.theme.LocalLedgerColors
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.ui.designsystem.theme.moneyHero
import com.hj0128.moneybook.ui.designsystem.theme.moneyTitle
import com.hj0128.moneybook.ui.ledger.DayHeader
import com.hj0128.moneybook.ui.ledger.TransactionDivider
import com.hj0128.moneybook.ui.ledger.TransactionRow
import com.hj0128.moneybook.util.formatWon
import java.time.LocalDate

/**
 * 자산 상세. 맨 위에 지금 잔액, 그 아래 이 달에 들어온 돈 | 나간 돈, 그리고 그 자산의 모든 내역.
 * 카드면 혜택·결제 예정·한도·실적을 잔액 카드 아래에 둔다. 내역 탭과 같은 모양(카드 → 칩 → 날짜별 목록)이다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailScreen(
    accountId: Long,
    onBack: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssetDetailViewModel = viewModel(key = "asset-$accountId", factory = AssetDetailViewModel.factory(accountId)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val account = state.account

    Scaffold(
        modifier = modifier,
        topBar = { MbTopAppBar(title = account?.name.orEmpty(), onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = Spacing.xl),
        ) {
            item(key = "period") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = viewModel::showPrevious) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "이전 달")
                    }
                    Text(
                        text = "${state.month.year}년 ${state.month.monthValue}월",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = Spacing.s),
                    )
                    IconButton(onClick = viewModel::showNext) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "다음 달")
                    }
                }
            }
            if (account != null) {
                item(key = "balance") { BalanceCard(account = account, state = state) }
                item(key = "extras") { CardExtras(account, state) }
            }
            item(key = "filter") {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.l),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    // 신용카드는 들어오는 돈이 없어 [전체][사용][갚음]이다.
                    val filters = if (state.credit) listOf(EntryFilter.ALL, EntryFilter.OUT, EntryFilter.IN) else EntryFilter.entries
                    filters.forEach { filter ->
                        FilterChip(
                            selected = filter == state.filter,
                            onClick = { viewModel.selectFilter(filter) },
                            label = { Text(filter.labelFor(state.credit)) },
                        )
                    }
                }
            }
            if (state.groups.isEmpty()) {
                item(key = "empty") {
                    Text(
                        // 결제일 있는 신용카드는 이용 기간을, 나머지는 한 달을 본다.
                        text = (if (state.billing != null && state.credit) "이 기간" else "이 달").let { span ->
                            if (state.hasAny) "${span}에는 ${state.filter.labelFor(state.credit)} 내역이 없습니다." else "${span}의 내역이 없습니다."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.xxl),
                    )
                }
            }
            state.groups.forEach { group ->
                item(key = "header-${group.date}") { DayHeader(group) }
                items(group.items, key = { it.id }) { item ->
                    TransactionRow(
                        item = item,
                        parts = state.partsOf(item),
                        // 지우기는 내역을 열어서 한다. 자산을 보다가 길게 눌러 잘못 지우면 어디 있던 건지 찾기 어렵다.
                        onLongClick = {},
                        onClick = { onOpenTransaction(item.id) },
                    )
                    if (item.id != group.items.last().id) TransactionDivider()
                }
            }
        }
    }
}

/**
 * 잔액 카드. 지금 잔액을 크게, 그 아래 이 달에 들어온 돈 | 나간 돈.
 * 연결 계좌가 있는 체크카드는 잔액이 없다(그 계좌에서 빠진다). 잔액 자리에 어느 계좌인지 적는다.
 */
@Composable
private fun BalanceCard(account: AccountBalance, state: AssetDetailUiState) {
    val incoming = state.incoming
    val outgoing = state.outgoing
    val linked = account.linkedAccountName
    val billing = state.billing
    val expense = LocalLedgerColors.current.expense
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.l)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(account.colorArgb)),
                )
                Spacer(Modifier.width(Spacing.s))
                // 신용카드는 잔액(지금까지 안 갚은 돈 전부) 대신 이 달 결제 금액을 크게 둔다.
                // 카드에서 궁금한 건 "이번에 얼마 빠져나가나"이고, 잔액은 기간이 없어 무슨 돈인지 읽히지 않는다.
                val title = when {
                    linked != null -> "${account.type.label} · ${linked}에서 빠짐"
                    account.type.isCredit && billing != null -> {
                        val date = billing.paymentDate
                        "${date.monthValue}월 ${date.dayOfMonth}일 결제" + (if (date.isBefore(LocalDate.now())) "" else " 예정")
                    }
                    account.type.isCredit -> "${state.month.monthValue}월 카드 사용"
                    else -> "${account.type.label} 잔액"
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // 어느 기간에 쓴 돈의 결제인지 제목 옆에 작게 붙인다. 제목보다 덜 중요한 정보라 한 단계 작게.
                if (account.type.isCredit && billing != null) {
                    Text(
                        text = " (${billing.start.monthValue}월 ${billing.start.dayOfMonth}일 ~ " +
                            "${billing.end.monthValue}월 ${billing.end.dayOfMonth}일)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (linked == null) {
                // 신용카드 금액은 나갈 돈이라 마이너스로 적는다. 자산 목록의 카드 줄과 같은 숫자·같은 부호다.
                val amount = when {
                    account.type.isCredit && billing != null -> state.billingAmount
                    account.type.isCredit -> -outgoing
                    else -> account.balance
                }
                // 지난 결제에서 덜 낸 돈은 이번 결제에 붙고, 미리 더 낸 돈은 빠진다. 금액 옆에 작게, 없으면 적지 않는다.
                val carried = if (account.type.isCredit && billing != null) state.statement?.carried ?: 0L else 0L
                Row {
                    Text(
                        text = amount.formatWon(),
                        style = MaterialTheme.typography.moneyHero,
                        color = if (amount < 0) expense else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline(),
                    )
                    if (carried != 0L) {
                        Text(
                            text = if (carried > 0L) "  미납금 ${carried.formatWon()} 포함" else "  미리 낸 ${(-carried).formatWon()} 뺌",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                }
                if (account.type.isCredit && billing != null) {
                    val statement = state.statement
                    if (statement != null) {
                        Spacer(Modifier.height(Spacing.m))
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("납입 금액", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(statement.paid.formatWon(), style = MaterialTheme.typography.moneyTitle)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("남은 금액", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = statement.remaining.formatWon(),
                                    style = MaterialTheme.typography.moneyTitle,
                                    color = if (statement.remaining > 0L && !billing.paymentDate.isAfter(LocalDate.now())) expense
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
            // 결제일 있는 신용카드는 결제 예정일 · 금액 · 사용 기간 세 줄만. 아래 목록이 곧 그 금액의 내역이다.
            if (!(account.type.isCredit && billing != null)) Spacer(Modifier.height(Spacing.m))
            if (!(account.type.isCredit && billing != null)) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                if (state.credit) {
                    // 신용카드: 쓴 돈과 갚은 돈. 들어오는 돈이 없어 "들어온 돈"이라 부르지 않는다.
                    Column(modifier = Modifier.weight(1f)) {
                        Text("사용", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(outgoing, MoneyTone.EXPENSE, signed = false, style = MaterialTheme.typography.moneyTitle)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("갚은 돈", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(incoming, MoneyTone.NEUTRAL, signed = false, style = MaterialTheme.typography.moneyTitle)
                    }
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("들어온 돈", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(incoming, MoneyTone.INCOME, signed = false, style = MaterialTheme.typography.moneyTitle)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("나간 돈", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(outgoing, MoneyTone.EXPENSE, signed = false, style = MaterialTheme.typography.moneyTitle)
                    }
                }
            }
        }
    }
}

/**
 * 카드의 혜택·결제, 한도·실적. 해당하는 것만 나온다. 잔액보다 뒤라 잔액 카드 아래에 둔다.
 * 결제는 위 카드에 크게 있다. 한도·실적은 "지금" 상태라 이번 달을 볼 때만 보여준다.
 */
@Composable
private fun CardExtras(account: AccountBalance, state: AssetDetailUiState) {
    val current = state.isCurrentMonth
    Column {
        BenefitCard(account, Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s), showProgress = current)
        if (current && account.hasLimit) LimitGauge(account, Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s))
        if (current && account.hasPerformance) PerformanceGauge(account, Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s))
    }
}

/** 칩 이름. 신용카드는 들어오는 돈이 없어 "사용"(쓴 돈·환불)과 "갚음"(카드값 이체)으로 부른다. */
private fun EntryFilter.labelFor(credit: Boolean): String = when {
    !credit -> label
    this == EntryFilter.IN -> "갚음"
    this == EntryFilter.OUT -> "사용"
    else -> label
}
