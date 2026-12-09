package com.hj0128.moneybook.ui.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.material3.TopAppBarDefaults
import com.hj0128.moneybook.ui.book.BookSwitchChip
import com.hj0128.moneybook.ui.book.currentBookIfMany
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import com.hj0128.moneybook.ui.designsystem.component.AddActionButton
import com.hj0128.moneybook.ui.designsystem.component.BenefitCard
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.ui.designsystem.theme.moneyRow
import com.hj0128.moneybook.ui.designsystem.theme.moneyHero
import com.hj0128.moneybook.ui.designsystem.theme.LocalLedgerColors
import com.hj0128.moneybook.ui.designsystem.theme.moneyTitle
import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountNode
import com.hj0128.moneybook.data.model.AccountType
import com.hj0128.moneybook.data.model.CategoryNode
import com.hj0128.moneybook.data.model.PeriodUnit
import com.hj0128.moneybook.data.repository.AccountBilling
import com.hj0128.moneybook.data.repository.DuePayment
import com.hj0128.moneybook.data.repository.AccountLimit
import com.hj0128.moneybook.data.repository.AccountPerformance
import com.hj0128.moneybook.ui.designsystem.component.PaletteGrid
import com.hj0128.moneybook.ui.designsystem.component.PerformanceGauge
import com.hj0128.moneybook.ui.designsystem.component.ReorderableList
import com.hj0128.moneybook.ui.designsystem.component.TopBarTitleLine
import com.hj0128.moneybook.ui.designsystem.theme.CategoryPalette
import com.hj0128.moneybook.ui.designsystem.theme.paletteColorOrDefault
import com.hj0128.moneybook.util.formatWon
import com.hj0128.moneybook.data.model.DiscountKind
import com.hj0128.moneybook.data.model.DiscountRule
import com.hj0128.moneybook.data.model.DiscountTarget
import com.hj0128.moneybook.util.withSubjectJosa

/** 종류 고르기의 큰 칸. 카드는 한 칸이고, 고르면 아래에서 신용/체크를 고른다. */
private val accountKinds = listOf(AccountType.CASH, AccountType.BANK, AccountType.CARD, AccountType.POINT)
private val cardTypes = listOf(AccountType.CARD, AccountType.CHECK_CARD)

/**
 * 자산 관리: 자산을 보고 추가/수정/삭제하고, 순서를 바꾼다.
 *
 * 한 줄짜리 목록이다. 줄을 누르면 그 자산의 상세(혜택·결제 예정·한도·실적·내역)로 가고, 수정은 연필로 한다.
 * 예전에는 상위 > 하위 두 단계였지만, 체크카드는 연결 계좌로, 카드별 합계는 통계로 보게 되어 단계를 없앴다.
 *
 * 여기서 정한 순서가 내역을 적을 때 결제수단이 놓이는 순서다. 자주 쓰는 것을 앞에 두면
 * 매번 찾아 누르는 손이 줄어든다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountManagerScreen(
    // 하단 바의 '자산' 탭으로 열리면 돌아갈 곳이 없어 비워 둔다.
    onBack: (() -> Unit)?,
    onOpenAccount: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountManagerViewModel = viewModel(factory = AccountManagerViewModel.factory()),
) {
    val nodes by viewModel.nodes.collectAsStateWithLifecycle()
    val accounts = nodes.flatMap { listOf(it.account) + it.children }
    val shownNodes by viewModel.shownNodes.collectAsStateWithLifecycle()
    val shown = shownNodes.flatMap { listOf(it.account) + it.children }
    val thisBookOnly by viewModel.thisBookOnly.collectAsStateWithLifecycle()
    val editTarget by viewModel.editTarget.collectAsStateWithLifecycle()
    val deleteTarget by viewModel.deleteTarget.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val reorderDraft by viewModel.reorderDraft.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val duePayments by viewModel.duePayments.collectAsStateWithLifecycle()
    var paying by remember { mutableStateOf<DuePayment?>(null) }
    val book = currentBookIfMany()

    // 순서 변경 중이면 뒤로가기는 모드만 끝낸다.
    BackHandler(enabled = reorderDraft != null) { viewModel.stopReorder() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                // 이름 줄이 붙으면 기본 높이에서는 제목이 눌린다. 내역 탭과 같은 높이다.
                expandedHeight = if (book != null && reorderDraft == null) 88.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                navigationIcon = {
                    if (reorderDraft != null || onBack != null) {
                        IconButton(onClick = { if (reorderDraft != null) viewModel.stopReorder() else onBack?.invoke() }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                        }
                    }
                },
                title = {
                    Column {
                        // 어느 탭에서든 같은 자리에서 가계부를 바꾼다. 순서를 바꾸는 중에는 감춘다.
                        if (book != null && reorderDraft == null) {
                            BookSwitchChip(book = book)
                        }
                        TopBarTitleLine { Text(if (reorderDraft != null) "순서 변경" else "자산") }
                    }
                },
                actions = {
                    if (reorderDraft != null) {
                        TextButton(onClick = viewModel::stopReorder) { Text("완료") }
                    } else if (accounts.size >= 2) {
                        // 하나뿐이면 순서라는 게 없다. 눌러도 아무 일 없는 버튼은 두지 않는다.
                        IconButton(onClick = viewModel::startReorder) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = "순서 변경")
                        }
                    }
                    // 순서를 바꾸는 중에는 추가 버튼을 감춘다. 목록이 바뀌면 끌던 자리가 어긋난다.
                    if (reorderDraft == null) {
                        AddActionButton(contentDescription = "자산 추가", onClick = viewModel::startAddTopLevel)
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
            val draft = reorderDraft
            if (draft != null) {
                ReorderableList(
                    items = draft,
                    keyOf = { it.id },
                    labelOf = { it.name },
                    onMove = viewModel::moveInDraft,
                    onDrop = viewModel::commitOrder,
                    contentPadding = PaddingValues(bottom = Spacing.xl),
                ) { account ->
                    ReorderRow(account = account)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                    item(key = "total") { RemainingCard(shown) }
                    // 자산은 모든 가계부가 같이 쓴다. 이 가계부에서 쓰는 것만 추려 볼 수 있다. 잔액은 어느 쪽이든 실제 잔액이다.
                    if (book != null) {
                        item(key = "scope") {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.l),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                            ) {
                                FilterChip(
                                    selected = !thisBookOnly,
                                    onClick = { viewModel.setThisBookOnly(false) },
                                    label = { Text("전체") },
                                )
                                FilterChip(
                                    selected = thisBookOnly,
                                    onClick = { viewModel.setThisBookOnly(true) },
                                    label = { Text(book.name) },
                                )
                            }
                        }
                    }
                    // 결제일이 된 카드값. 갚을 때까지 남는다. 자동으로 빼지 않는 건 실제 청구서와 금액이 자주 달라서다.
                    val shownIds = shown.mapTo(HashSet()) { it.id }
                    items(duePayments.filter { it.card.id in shownIds }, key = { "due-${it.card.id}" }) { due ->
                        DuePaymentRow(due = due, onPay = { paying = due })
                    }
                    // 종류별로 묶어 보인다. 체크카드는 연결 계좌 밑에 붙어 한 세트로 보인다.
                    items(groupAccountsForList(shown), key = { it.account.id }) { item ->
                        val account = item.account
                        AccountRow(
                            account = account,
                            nested = item.nested,
                            onOpen = { onOpenAccount(account.id) },
                            onEdit = { viewModel.startEdit(account) },
                            onDelete = { viewModel.startDelete(account) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    editTarget?.let { target ->
        AccountEditDialog(
            target = target,
            expenseCategories = expenseCategories,
            bankAccounts = accounts.filter { it.type == AccountType.BANK },
            errorMessage = errorMessage,
            onDismiss = viewModel::dismissEdit,
            onSubmit = viewModel::submitEdit,
            onErrorShown = viewModel::clearError,
        )
    }

    paying?.let { due ->
        PayCardDialog(
            due = due,
            accounts = accounts.filter { it.type == AccountType.BANK },
            onDismiss = { paying = null },
            onPay = { parts ->
                viewModel.payCard(due.card.id, parts)
                paying = null
            },
        )
    }

    deleteTarget?.let { target ->
        AccountDeleteDialog(
            target = target,
            onSelectTarget = viewModel::selectDeleteTarget,
            onDismiss = viewModel::dismissDelete,
            onConfirm = viewModel::confirmDelete,
        )
    }
}

/**
 * 자산 탭 맨 위. 순자산 = 현금·계좌·포인트 잔액 - 신용카드에 아직 안 낸 돈 전부.
 * "카드값까지 다 내면 얼마 남나"에 답한다. 자산 탭에 들어오는 이유가 대개 "지금 얼마 있지"라서 가장 크게 둔다.
 *
 * 카드는 다음 결제분이 아니라 안 낸 돈 전부를 뺀다. 다음 결제분만 빼면 결제일 뒤에 쓴 돈이 빠진다.
 * 신용카드 잔액은 쓴 만큼 마이너스로 쌓이니 모든 잔액을 더하면 곧 순자산이다.
 * 연결 계좌가 있는 체크카드는 잔액이 0이라 더해도 바뀌지 않는다(그 계좌 잔액에 이미 들어 있다).
 */
@Composable
private fun RemainingCard(accounts: List<AccountBalance>) {
    val netWorth = accounts.sumOf { it.balance }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.l)) {
            Text("순자산", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = netWorth.formatWon(),
                style = MaterialTheme.typography.moneyHero,
                color = if (netWorth < 0) LocalLedgerColors.current.expense else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

/**
 * 결제일이 된 카드값 알림. 위에 "생활 카드 12/14 결제", 아래에 낼 금액을 크게, 오른쪽에 [결제 완료].
 * 일부만 갚았으면 금액이 그만큼 줄고, 다 갚으면 사라진다.
 */
@Composable
private fun DuePaymentRow(due: DuePayment, onPay: () -> Unit) {
    val date = due.cycle.paymentDate
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.xs),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.l, end = Spacing.s, top = Spacing.s, bottom = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${due.card.name} ${date.monthValue}/${date.dayOfMonth} 결제",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    // 일부만 갚았어도 여기는 앞으로 낼 돈이다. "남은" 같은 말은 붙이지 않는다.
                    text = due.remaining.formatWon(),
                    style = MaterialTheme.typography.moneyTitle,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            FilledTonalButton(onClick = onPay) { Text("결제 완료") }
        }
    }
}

/**
 * 카드값 결제 창. 처음에는 결제 계좌에 남은 금액 전부가 채워져 있다.
 * 계좌를 바꾸거나, "다른 계좌에서 나눠 내기"로 줄을 늘려 반은 A 통장, 반은 B 통장처럼 낼 수 있다.
 * 합계가 청구 금액과 달라도 막지 않는다. 실제 청구서가 앱이 센 금액과 다를 수 있다.
 */
@Composable
private fun PayCardDialog(
    due: DuePayment,
    accounts: List<AccountBalance>,
    onDismiss: () -> Unit,
    onPay: (List<Pair<Long, Long>>) -> Unit,
) {
    val rows = remember(due) {
        mutableStateListOf(PayRow(due.card.paymentAccountId, due.remaining.toString()))
    }
    val total = rows.sumOf { it.amountText.toLongOrNull() ?: 0L }
    val left = due.remaining - total
    val valid = rows.isNotEmpty() && rows.all { it.accountId != null && (it.amountText.toLongOrNull() ?: 0L) > 0L }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${due.card.name} ${due.cycle.paymentDate.monthValue}/${due.cycle.paymentDate.dayOfMonth} 결제") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "결제할 금액 ${due.remaining.formatWon()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.m))
                rows.forEachIndexed { index, row ->
                    LinkedAccountPicker(
                        accounts = accounts,
                        selectedId = row.accountId,
                        onSelect = { rows[index] = row.copy(accountId = it) },
                        noneLabel = "계좌 고르기",
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = row.amountText,
                            onValueChange = { input -> rows[index] = row.copy(amountText = input.filter { it.isDigit() }.trimStart('0')) },
                            suffix = { Text("원") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        if (rows.size > 1) {
                            IconButton(onClick = { rows.removeAt(index) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "이 계좌 빼기")
                            }
                        }
                    }
                    Spacer(Modifier.height(Spacing.m))
                }
                TextButton(onClick = { rows.add(PayRow(null, left.coerceAtLeast(0L).takeIf { it > 0L }?.toString().orEmpty())) }) {
                    Text("+ 다른 계좌에서 나눠 내기")
                }
                Text(
                    text = if (left >= 0) "남은 금액 ${left.formatWon()}" else "청구 금액보다 ${(-left).formatWon()} 많습니다",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onPay(rows.map { it.accountId!! to (it.amountText.toLongOrNull() ?: 0L) }) },
                enabled = valid,
            ) { Text("저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

/** 결제 창의 한 줄: 어느 계좌에서 얼마. */
private data class PayRow(val accountId: Long?, val amountText: String)

/**
 * 자산 한 줄. 이름 · 종류 왼쪽, 잔액은 오른쪽에 크게. 내역 줄과 같은 자리에 금액이 온다.
 * 줄을 누르면 상세로 간다. 한도·실적은 상세에서 본다. 고치고 지우기는 ⋮ 에 모았다.
 */
@Composable
private fun AccountRow(
    account: AccountBalance,
    nested: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val payDate = account.billingPaymentDate?.takeIf { account.hasBilling }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "${account.name} 자세히 보기", onClick = onOpen)
            // 계좌에 딸린 체크카드는 계좌 이름 줄에 맞춰 들여 쓴다. 따로 노는 자산이 아니라 그 계좌의 카드로 보인다.
            .padding(start = if (nested) Spacing.l + 12.dp + Spacing.l else Spacing.l)
            .heightIn(min = if (nested) 52.dp else 64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color(account.colorArgb)),
        )
        Spacer(Modifier.width(Spacing.l))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // 체크카드는 어느 계좌에서 빠지는지, 결제일 있는 신용카드는 언제 결제인지 붙인다.
            // 이름이 곧 종류면("현금") 종류는 되풀이하지 않는다.
            // 결제일 있는 신용카드는 언제 결제인지만 붙인다. 금액은 오른쪽에 이미 있어 다시 적지 않는다.
            // 계좌 밑에 붙은 체크카드는 어느 계좌인지 자리로 보이니 종류만 적는다.
            val subtitle = account.type.label.takeIf { nested }
                ?: account.linkedAccountName?.let { "${account.type.label} · $it" }
                ?: payDate?.let { "${account.type.label} · ${it.monthValue}/${it.dayOfMonth} 결제" }
                ?: account.type.label.takeIf { it != account.name }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (account.linkedAccountName == null) {
            // 모든 줄이 잔액이다. 신용카드는 안 낸 돈 전부라 마이너스. 그래서 줄을 다 더하면 맨 위 순자산이 된다.
            val amount = account.balance
            Spacer(Modifier.width(Spacing.m))
            Text(
                text = amount.formatWon(),
                style = MaterialTheme.typography.moneyRow,
                color = if (amount < 0) LocalLedgerColors.current.expense else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        RowMenu(name = account.name, onEdit = onEdit, onDelete = onDelete)
    }
}

/** 고치기·지우기 메뉴. 줄마다 연필·휴지통을 늘어놓으면 잔액보다 버튼이 먼저 눈에 들어온다. */
@Composable
private fun RowMenu(name: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "$name 메뉴",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("수정") }, onClick = { expanded = false; onEdit() })
            DropdownMenuItem(text = { Text("삭제") }, onClick = { expanded = false; onDelete() })
        }
    }
}

/**
 * 체크카드의 연결 계좌 고르기. 누르면 계좌 목록이 펼쳐진다.
 * 계좌가 하나도 없으면 고를 것이 없다고만 적는다.
 */
@Composable
private fun LinkedAccountPicker(
    accounts: List<AccountBalance>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    noneLabel: String = "연결 안 함",
) {
    if (accounts.isEmpty()) {
        Text(
            text = "연결할 계좌가 없습니다. 먼저 계좌를 만들어 주세요.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    var expanded by remember { mutableStateOf(false) }
    val selected = accounts.firstOrNull { it.id == selectedId }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = selected?.name ?: noneLabel,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(noneLabel) }, onClick = { expanded = false; onSelect(null) })
            accounts.forEach { account ->
                DropdownMenuItem(
                    text = { Text(account.name) },
                    onClick = { expanded = false; onSelect(account.id) },
                )
            }
        }
    }
}

/** 순서 변경 모드의 줄. 이 모드에서는 눌러도 수정되지 않으므로 버튼을 빼고 이름만 남긴다. */
@Composable
private fun ReorderRow(account: AccountBalance) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.l)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color(account.colorArgb)),
        )
        Spacer(Modifier.width(Spacing.m))
        Text(
            text = account.name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(Spacing.s))
        Text(
            text = account.type.label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AccountEditDialog(
    target: AccountEditTarget,
    expenseCategories: List<CategoryNode>,
    bankAccounts: List<AccountBalance>,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        type: AccountType,
        colorArgb: Int,
        initialBalance: Long,
        limit: AccountLimit?,
        parentId: Long?,
        performance: AccountPerformance?,
        billing: AccountBilling?,
        linkedAccountId: Long?,
        paymentAccountId: Long?,
        discounts: List<DiscountRule>,
    ) -> Unit,
    onErrorShown: () -> Unit,
) {
    val existing = (target as? AccountEditTarget.Edit)?.account
    var name by remember(target) { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember(target) { mutableStateOf(existing?.type ?: AccountType.CASH) }
    var colorArgb by remember(target) {
        // 고칠 때는 지금 색을 그대로 둔다. 팔레트에 없는 예전 색이어도 저장만 했는데 색이 바뀌면 안 된다.
        // 팔레트에서 하나를 누르면 그때 바뀐다.
        mutableIntStateOf(existing?.colorArgb ?: paletteColorOrDefault(null))
    }
    // 초기 잔액은 현재 잔액이 아니다. 현재 잔액은 거래를 누적해 나오는 값이라 여기서 못 고친다.
    // 수정할 때는 저장된 값을 채워 둔다. 비워 두면 색만 바꿔도 시작 잔액이 0으로 덮인다.
    var initialBalanceText by remember(target) {
        mutableStateOf(existing?.initialBalance?.takeIf { it != 0L }?.toString().orEmpty())
    }
    var performancePeriod by remember(target) { mutableStateOf(existing?.performancePeriod) }
    // 단계마다 한 칸. 단계를 안 쓰면 한 칸뿐이다.
    val performanceTexts = remember(target) {
        mutableStateListOf<String>().apply {
            addAll(existing?.performanceTiers.orEmpty().map { it.toString() }.ifEmpty { listOf("") })
        }
    }
    val performanceAmounts = performanceTexts.map { it.toLongOrNull() ?: 0L }
    // 단계마다 받는 혜택. 금액 칸과 늘 같은 수만큼 있다.
    val benefitTexts = remember(target) {
        mutableStateListOf<String>().apply {
            addAll(existing?.performanceTierBenefits.orEmpty().ifEmpty { listOf("") })
        }
    }
    var startDayText by remember(target) {
        mutableStateOf((existing?.performanceStartDay ?: 1).toString())
    }
    // 매월일 때만 쓴다. 비우거나 범위를 벗어나면 저장을 막는다.
    val startDay = startDayText.toIntOrNull()?.takeIf { it in 1..31 }
    val shownStartDay = startDay ?: 1
    // 결제일 있는 신용카드에서 실적 기간을 결제 이용 기간과 따로 셀지. 기본은 따른다.
    var ownStartDay by remember(target) { mutableStateOf(existing?.performanceOwnStart ?: false) }
    var excluded by remember(target) {
        mutableStateOf((target as? AccountEditTarget.Edit)?.excludedCategoryIds.orEmpty())
    }
    var pickingExclusions by remember(target) { mutableStateOf(false) }
    // 상위는 수정 창에서 바꾸지 않는다. 카테고리 소분류처럼 들어온 자리가 곧 자리다.
    val parentId = existing?.parentId
    val effectiveType = type
    val hasNoOwnBalance = effectiveType == AccountType.CHECK_CARD
    val hasPerformance = effectiveType.isCard || effectiveType == AccountType.POINT
    // 결제일은 비워 둘 수 있다(결제 예정액을 안 본다). 적었으면 1~31.
    var billingDayText by remember(target) { mutableStateOf(existing?.billingDay?.toString().orEmpty()) }
    var statementStartText by remember(target) {
        mutableStateOf((existing?.statementStartDay ?: 1).toString())
    }
    val billingDay = billingDayText.toIntOrNull()?.takeIf { it in 1..31 }
    val statementStart = statementStartText.toIntOrNull()?.takeIf { it in 1..31 }
    val billingValid = !effectiveType.isCredit || billingDayText.isEmpty() || (billingDay != null && statementStart != null)
    // 체크카드가 돈을 빼 갈 계좌. 안 고르면 예전처럼 카드 자체 잔액을 센다.
    var linkedAccountId by remember(target) { mutableStateOf(existing?.linkedAccountId) }
    // 신용카드 결제 계좌. 결제 창에 미리 채울 뿐, 결제할 때 바꾸거나 나눌 수 있다.
    var paymentAccountId by remember(target) { mutableStateOf(existing?.paymentAccountId) }
    // 카드 자동 할인. 고르는 창에서 하나씩 더하고 고친다.
    val discounts = remember(target) { mutableStateListOf<DiscountRule>().apply { addAll(existing?.discounts.orEmpty()) } }
    // 고치는 할인 규칙의 자리. -1 이면 새로 더하는 중, null 이면 창이 닫혀 있다.
    var editingDiscount by remember(target) { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (target) {
                    AccountEditTarget.NewTopLevel -> "자산 추가"
                    is AccountEditTarget.Edit -> "자산 수정"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    // 실적 칸까지 처음부터 보이게 넉넉히 둔다. 잘려서 스크롤해야 보이면 있는 줄 모른다.
                    .heightIn(max = 600.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        onErrorShown()
                    },
                    label = { Text("이름") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )

                run {
                    Spacer(Modifier.height(Spacing.l))
                    DialogLabel("종류")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        accountKinds.forEachIndexed { index, option ->
                            val selected = if (option == AccountType.CARD) type.isCard else option == type
                            SegmentedButton(
                                selected = selected,
                                // 카드를 다시 눌러도 신용/체크 고른 것은 그대로 둔다.
                                onClick = { if (!(option == AccountType.CARD && type.isCard)) type = option },
                                shape = SegmentedButtonDefaults.itemShape(index, accountKinds.size),
                            ) {
                                Text(if (option == AccountType.CARD) "카드" else option.label)
                            }
                        }
                    }
                    if (type.isCard) {
                        Spacer(Modifier.height(Spacing.s))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            cardTypes.forEachIndexed { index, option ->
                                SegmentedButton(
                                    selected = option == type,
                                    onClick = { type = option },
                                    shape = SegmentedButtonDefaults.itemShape(index, cardTypes.size),
                                ) {
                                    Text(option.shortLabel)
                                }
                            }
                        }
                    }
                }

                if (effectiveType == AccountType.CHECK_CARD) {
                    Spacer(Modifier.height(Spacing.l))
                    DialogLabel("연결 계좌")
                    LinkedAccountPicker(
                        accounts = bankAccounts.filter { it.id != existing?.id },
                        selectedId = linkedAccountId,
                        onSelect = { linkedAccountId = it },
                    )
                }

                if (effectiveType.isCredit) {
                    Spacer(Modifier.height(Spacing.l))
                    DialogLabel("결제")
                    OutlinedTextField(
                        value = billingDayText,
                        onValueChange = { input -> billingDayText = input.filter { it.isDigit() }.take(2) },
                        label = { Text("결제일") },
                        prefix = { Text("매월 ") },
                        suffix = { Text("일") },
                        isError = billingDayText.isNotEmpty() && billingDay == null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (billingDayText.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.xs))
                        OutlinedTextField(
                            value = statementStartText,
                            onValueChange = { input -> statementStartText = input.filter { it.isDigit() }.take(2) },
                            label = { Text("이용 기간 시작") },
                            prefix = { Text("전월 ") },
                            suffix = { Text("일부터") },
                            isError = statementStart == null,
                            // 무엇을 내는지는 날짜 두 개로 바로 보인다. 다른 설명은 붙이지 않는다.
                            supportingText = statementStart?.let { start ->
                                {
                                    Text(
                                        if (start == 1) "전월 1일 ~ 전월 말일 사용분"
                                        else "전월 ${start}일 ~ 이번 달 ${start - 1}일 사용분",
                                    )
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    // 결제일·이용 기간과 한 묶음. 결제 창에 미리 채울 뿐, 결제할 때 바꾸거나 나눌 수 있다.
                    Spacer(Modifier.height(Spacing.s))
                    Text(
                        text = "결제 계좌",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    LinkedAccountPicker(
                        accounts = bankAccounts,
                        selectedId = paymentAccountId,
                        onSelect = { paymentAccountId = it },
                        noneLabel = "정하지 않음",
                    )
                }

                Spacer(Modifier.height(Spacing.l))
                DialogLabel("색상")
                PaletteGrid(selected = colorArgb, onSelect = { colorArgb = it })

                // 체크카드는 연결 계좌에서 돈이 빠지므로 자기 잔액이 없다. 시작 잔액도 묻지 않는다.
                if (!hasNoOwnBalance) {
                    Spacer(Modifier.height(Spacing.s))
                    OutlinedTextField(
                        value = initialBalanceText,
                        onValueChange = { input -> initialBalanceText = input.filter { it.isDigit() } },
                        label = { Text("시작 잔액") },
                        // 고칠 때만 적는다. 시작 잔액과 지금 잔액이 다른 까닭은 쓰는 사람이 바로 알기 어렵다.
                        supportingText = existing?.let { { Text("지금 잔액 ${it.balance.formatWon()} 은 거래에서 계산된 값입니다.") } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // 실적은 카드와 포인트(복지카드처럼 실적을 채워야 하는 것)만. 현금·계좌에는 실적이 없다.
                if (hasPerformance) {
                    Spacer(Modifier.height(Spacing.l))
                    DialogLabel("실적")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        periodOptions.forEachIndexed { index, option ->
                            SegmentedButton(
                                selected = option == performancePeriod,
                                onClick = { performancePeriod = option },
                                shape = SegmentedButtonDefaults.itemShape(index, periodOptions.size),
                            ) {
                                Text(option.periodLabel())
                            }
                        }
                    }
                    if (performancePeriod != null) {
                        Spacer(Modifier.height(Spacing.s))
                        // 카드사마다 실적을 1일부터 세지 않기도 한다("매월 15일 ~ 다음 달 14일"). 매년 실적은 늘 1월 1일부터다.
                        // 결제일 있는 신용카드는 실적도 결제 이용 기간으로 센다. 다르게 세는 카드만 따로 정한다.
                        val followsBilling = performancePeriod == PeriodUnit.MONTH && effectiveType.isCredit && billingDay != null
                        if (followsBilling) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .toggleable(value = ownStartDay, role = Role.Checkbox, onValueChange = { ownStartDay = it }),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = ownStartDay, onCheckedChange = null)
                                Spacer(Modifier.width(Spacing.s))
                                Text("실적 기간 따로 정하기", style = MaterialTheme.typography.bodyMedium)
                            }
                            if (!ownStartDay) {
                                val start = statementStart ?: 1
                                Text(
                                    text = if (start == 1) "결제 이용 기간과 같이 매월 1일부터 셉니다."
                                    else "결제 이용 기간과 같이 ${start}일부터 다음 달 ${start - 1}일까지 셉니다.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(Spacing.s))
                            }
                        }
                        if (performancePeriod == PeriodUnit.MONTH && (!followsBilling || ownStartDay)) {
                            OutlinedTextField(
                                value = startDayText,
                                onValueChange = { input -> startDayText = input.filter { it.isDigit() }.take(2) },
                                label = { Text("세기 시작하는 날") },
                                prefix = { Text("매월 ") },
                                suffix = { Text("일") },
                                isError = startDay == null,
                                // 1일이면 달력 그대로라 적을 것이 없다. 다른 날이면 언제까지인지가 바로 안 보인다.
                                supportingText = when {
                                    startDay == null -> { { Text("1부터 31 사이로 적어 주세요.") } }
                                    shownStartDay == 1 -> null
                                    else -> {
                                        {
                                            Text(
                                                "${shownStartDay}일부터 다음 달 ${shownStartDay - 1}일까지 셉니다. " +
                                                    "그날이 없는 달은 마지막 날부터 셉니다."
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(Spacing.xs))
                        }
                        performanceTexts.forEachIndexed { index, text ->
                            val isLast = index == performanceTexts.lastIndex
                            OutlinedTextField(
                                value = text,
                                onValueChange = { input -> performanceTexts[index] = input.filter { it.isDigit() } },
                                // 한 칸이면 예전처럼 "실적 금액". 단계를 더하면 몇 단계인지 적는다(저장할 때 작은 것부터 다시 매긴다).
                                label = { Text(if (performanceTexts.size == 1) "실적 금액" else "${index + 1}단계 금액") },
                                trailingIcon = if (performanceTexts.size > 1) {
                                    {
                                        IconButton(onClick = {
                                            performanceTexts.removeAt(index)
                                            benefitTexts.removeAt(index)
                                        }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "${index + 1}단계 빼기")
                                        }
                                    }
                                } else {
                                    null
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            // 금액 바로 아래에 둔다. 어느 금액의 혜택인지 칸 위치로 알 수 있다.
                            // 띄우지 않으면 혜택 칸의 라벨이 금액 칸 테두리에 붙는다.
                            Spacer(Modifier.height(Spacing.xs))
                            OutlinedTextField(
                                value = benefitTexts[index],
                                onValueChange = { input -> benefitTexts[index] = input.replace('\n', ' ').take(MaxBenefitLength) },
                                label = { Text(if (performanceTexts.size == 1) "혜택 (선택)" else "${index + 1}단계 혜택 (선택)") },
                                placeholder = { Text("예: 통신비 1만원 할인") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            // 다음 단계와 나눈다. 붙어 있으면 어느 혜택이 어느 금액 것인지 헷갈린다.
                            if (!isLast) Spacer(Modifier.height(Spacing.m))
                        }
                        // "30만원 이상 5%, 70만원 이상 10%"처럼 혜택이 단계로 나뉘는 카드용. 다섯 단계면 충분하다.
                        if (performanceTexts.size < MaxPerformanceTiers) {
                            TextButton(onClick = {
                                performanceTexts.add("")
                                benefitTexts.add("")
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(Spacing.xs))
                                Text("단계 추가")
                            }
                        }
                        ExclusionRow(
                            summary = exclusionSummary(excluded, expenseCategories),
                            onClick = { pickingExclusions = true },
                        )
                }
                }

                // 맞는 지출을 적으면 할인을 빼고 적는다. 카드에만 있다.
                if (effectiveType.isCard) {
                    Spacer(Modifier.height(Spacing.l))
                    DialogLabel("자동 할인")
                    discounts.forEachIndexed { index, rule ->
                        DiscountRuleRow(
                            summary = rule.describe(expenseCategories),
                            onClick = { editingDiscount = index },
                            onRemove = { discounts.removeAt(index) },
                        )
                    }
                    TextButton(onClick = { editingDiscount = -1 }) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(Spacing.xs))
                        Text("할인 추가")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSubmit(
                        name,
                        type,
                        colorArgb,
                        if (hasNoOwnBalance) 0L else initialBalanceText.toLongOrNull() ?: 0L,
                        // 한도는 쓰지 않는다. 시작 잔액이 곧 쓸 수 있는 돈이다. 고쳐 저장하면 예전 한도도 지운다.
                        null,
                        parentId,
                        performancePeriod?.takeIf { hasPerformance }?.let {
                            AccountPerformance.of(
                                performanceAmounts, it, excluded, startDay = shownStartDay, benefits = benefitTexts.toList(),
                                ownStartDay = ownStartDay,
                            )
                        },
                        billingDay?.takeIf { effectiveType.isCredit }?.let { AccountBilling(it, statementStart ?: 1) },
                        linkedAccountId.takeIf { effectiveType == AccountType.CHECK_CARD },
                        paymentAccountId.takeIf { effectiveType.isCredit },
                        if (effectiveType.isCard) discounts.toList() else emptyList(),
                    )
                },
                // 실적을 고르고 금액을 비워 두면 무엇을 셀지 정할 수 없다. 저장 전에 막는다.
                enabled = name.isNotBlank() && billingValid &&
                    (performancePeriod == null || !hasPerformance ||
                        (performanceAmounts.all { it > 0L } && performanceAmounts.distinct().size == performanceAmounts.size &&
                            (performancePeriod != PeriodUnit.MONTH || startDay != null))),
            ) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )

    editingDiscount?.let { index ->
        DiscountRuleDialog(
            initial = discounts.getOrNull(index),
            categories = expenseCategories,
            // 실적 조건은 실적을 세는 카드에서만 뜻이 있다.
            canNeedPerformance = hasPerformance && performancePeriod != null,
            onDismiss = { editingDiscount = null },
            onConfirm = { rule ->
                if (index in discounts.indices) discounts[index] = rule else discounts.add(rule)
                editingDiscount = null
            },
        )
    }

    if (pickingExclusions) {
        ExclusionPickerDialog(
            nodes = expenseCategories,
            initial = excluded,
            onDismiss = { pickingExclusions = false },
            onConfirm = {
                excluded = it
                pickingExclusions = false
            },
        )
    }
}

/** 할인 규칙 한 줄. 누르면 고치고, X 로 뺀다. */
@Composable
private fun DiscountRuleRow(summary: String, onClick: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = "할인 고치기", onClick = onClick)
            .padding(start = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(summary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = onRemove) { Icon(Icons.Rounded.Close, contentDescription = "할인 빼기") }
    }
}

/** "카페/간식 10% · 월 5,000원까지" */
private fun DiscountRule.describe(categories: List<CategoryNode>): String {
    val what = when (val t = target) {
        is DiscountTarget.Category ->
            categories.flatMap { listOf(it.category) + it.descendants }.firstOrNull { it.id == t.id }?.name ?: "지운 카테고리"
        is DiscountTarget.Merchant -> "'${t.text}'"
    }
    val how = if (kind == DiscountKind.PERCENT) "$value%" else value.formatWon()
    return listOfNotNull(
        "$what $how",
        monthlyMax?.let { "월 ${it.formatWon()}까지" },
        "실적 채우면".takeIf { needsPerformance },
    ).joinToString(" · ")
}

/** 할인 규칙 하나 정하기: 무엇에(카테고리 또는 가게 이름), 얼마나(% 또는 원), 한 달 최대, 실적 조건. */
@Composable
private fun DiscountRuleDialog(
    initial: DiscountRule?,
    categories: List<CategoryNode>,
    canNeedPerformance: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (DiscountRule) -> Unit,
) {
    var byCategory by remember { mutableStateOf(initial?.target !is DiscountTarget.Merchant) }
    var categoryId by remember { mutableStateOf((initial?.target as? DiscountTarget.Category)?.id) }
    var merchant by remember { mutableStateOf((initial?.target as? DiscountTarget.Merchant)?.text.orEmpty()) }
    var kind by remember { mutableStateOf(initial?.kind ?: DiscountKind.PERCENT) }
    var valueText by remember { mutableStateOf(initial?.value?.toString().orEmpty()) }
    var maxText by remember { mutableStateOf(initial?.monthlyMax?.toString().orEmpty()) }
    var needsPerformance by remember { mutableStateOf(initial?.needsPerformance ?: false) }
    val value = valueText.toLongOrNull()?.takeIf { if (kind == DiscountKind.PERCENT) it in 1..100 else it > 0 }
    val target = if (byCategory) categoryId?.let(DiscountTarget::Category) else merchant.trim().takeIf { it.isNotEmpty() }?.let(DiscountTarget::Merchant)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "할인 추가" else "할인 고치기") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(true to "카테고리", false to "가게 이름").forEachIndexed { index, (option, label) ->
                        SegmentedButton(
                            selected = byCategory == option,
                            onClick = { byCategory = option },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                        ) { Text(label) }
                    }
                }
                Spacer(Modifier.height(Spacing.s))
                if (byCategory) {
                    CategoryDropdown(categories = categories, selectedId = categoryId, onSelect = { categoryId = it })
                } else {
                    OutlinedTextField(
                        value = merchant,
                        onValueChange = { merchant = it.replace('\n', ' ').replace('\t', ' ').take(MaxBenefitLength) },
                        label = { Text("가게 이름") },
                        placeholder = { Text("예: 스타벅스") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(Spacing.l))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DiscountKind.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = kind == option,
                            onClick = { kind = option },
                            shape = SegmentedButtonDefaults.itemShape(index, DiscountKind.entries.size),
                        ) { Text(if (option == DiscountKind.PERCENT) "%" else "원") }
                    }
                }
                Spacer(Modifier.height(Spacing.s))
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { input -> valueText = input.filter { it.isDigit() }.take(9) },
                    label = { Text("할인") },
                    suffix = { Text(if (kind == DiscountKind.PERCENT) "%" else "원") },
                    isError = valueText.isNotEmpty() && value == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(Spacing.xs))
                OutlinedTextField(
                    value = maxText,
                    onValueChange = { input -> maxText = input.filter { it.isDigit() }.take(9) },
                    label = { Text("한 달 최대 (선택)") },
                    suffix = { Text("원") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (canNeedPerformance) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(value = needsPerformance, role = Role.Checkbox, onValueChange = { needsPerformance = it })
                            .padding(vertical = Spacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = needsPerformance, onCheckedChange = null)
                        Spacer(Modifier.width(Spacing.s))
                        Text("지난 실적을 채웠을 때만", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        DiscountRule(
                            target = requireNotNull(target),
                            kind = kind,
                            value = requireNotNull(value),
                            monthlyMax = maxText.toLongOrNull()?.takeIf { it > 0 },
                            needsPerformance = needsPerformance && canNeedPerformance,
                        )
                    )
                },
                enabled = target != null && value != null,
            ) { Text("확인") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

/** 지출 카테고리 고르기. 아래 단계는 들여 쓴다. 위 단계를 고르면 그 밑도 다 할인된다. */
@Composable
private fun CategoryDropdown(categories: List<CategoryNode>, selectedId: Long?, onSelect: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val all = categories.flatMap { listOf(it.category) + it.descendants }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = all.firstOrNull { it.id == selectedId }?.name ?: "카테고리 고르기",
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            categories.forEach { node ->
                DropdownMenuItem(text = { Text(node.category.name) }, onClick = { expanded = false; onSelect(node.category.id) })
                node.children.forEach { child ->
                    DropdownMenuItem(
                        text = { Text(child.name, modifier = Modifier.padding(start = Spacing.l)) },
                        onClick = { expanded = false; onSelect(child.id) },
                    )
                    node.childrenOf(child.id).forEach { leaf ->
                        DropdownMenuItem(
                            text = { Text(leaf.name, modifier = Modifier.padding(start = Spacing.l * 2)) },
                            onClick = { expanded = false; onSelect(leaf.id) },
                        )
                    }
                }
            }
        }
    }
}

/** "실적에서 뺄 카테고리" 줄. 누르면 고르는 창이 열린다. 수정 창 안에 체크 목록을 펼치면 너무 길어진다. */
@Composable
private fun ExclusionRow(summary: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = "실적에서 뺄 카테고리 고르기", onClick = onClick)
            .padding(vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("실적에서 뺄 카테고리", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
        )
    }
}

/** 고른 카테고리 이름을 목록 순서대로. */
private fun exclusionSummary(excluded: Set<Long>, nodes: List<CategoryNode>): String {
    val names = nodes.flatMap { listOf(it.category) + it.descendants }
        .filter { it.id in excluded }
        .map { it.name }
    return if (names.isEmpty()) "없음" else names.joinToString(", ")
}

/**
 * 실적에서 뺄 카테고리 고르기.
 *
 * 위 단계를 고르면 밑 단계도 함께 빠지므로 밑 칸은 체크된 채 잠근다. 따로 풀 수 있게 두면
 * "공과금은 빼되 전기는 센다"가 되는데, 그런 카드는 밑 단계만 골라 쓰면 된다.
 */
@Composable
private fun ExclusionPickerDialog(
    nodes: List<CategoryNode>,
    initial: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (Set<Long>) -> Unit,
) {
    var selected by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("실적에서 뺄 카테고리") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                nodes.forEach { node ->
                    val parentChecked = node.category.id in selected
                    ExclusionCheckRow(
                        name = node.category.name,
                        colorArgb = node.category.colorArgb,
                        checked = parentChecked,
                        enabled = true,
                        level = 0,
                        onToggle = {
                            // 위 단계가 밑을 덮으니 밑 체크는 지운다. 남겨 두면 위를 풀었을 때 몇 개만 살아난다.
                            val below = node.descendants.map { it.id }.toSet()
                            selected = if (parentChecked) {
                                selected - node.category.id
                            } else {
                                selected - below + node.category.id
                            }
                        },
                    )
                    node.children.forEach { child ->
                        val checked = child.id in selected
                        val childCovered = parentChecked || checked
                        ExclusionCheckRow(
                            name = child.name,
                            colorArgb = child.colorArgb,
                            checked = childCovered,
                            enabled = !parentChecked,
                            level = 1,
                            onToggle = {
                                val below = node.childrenOf(child.id).map { it.id }.toSet()
                                selected = if (checked) selected - child.id else selected - below + child.id
                            },
                        )
                        node.childrenOf(child.id).forEach { leaf ->
                            val leafChecked = leaf.id in selected
                            ExclusionCheckRow(
                                name = leaf.name,
                                colorArgb = leaf.colorArgb,
                                checked = childCovered || leafChecked,
                                enabled = !childCovered,
                                level = 2,
                                onToggle = { selected = if (leafChecked) selected - leaf.id else selected + leaf.id },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected) }) { Text("확인") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )
}

@Composable
private fun ExclusionCheckRow(
    name: String,
    colorArgb: Int,
    checked: Boolean,
    enabled: Boolean,
    /** 0 이 맨 위. 단계마다 들여 쓴다. */
    level: Int,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(start = Spacing.xl * level),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() }, enabled = enabled)
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(Color(colorArgb)),
        )
        Spacer(Modifier.width(Spacing.s))
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (level > 0) FontWeight.Normal else FontWeight.Medium,
        )
    }
}

/** 한도 선택지. null 은 "없음"이다. */
private val periodOptions: List<PeriodUnit?> = listOf(null, PeriodUnit.MONTH, PeriodUnit.YEAR)

private fun PeriodUnit?.periodLabel(): String = when (this) {
    null -> "없음"
    PeriodUnit.MONTH -> "매월"
    PeriodUnit.YEAR -> "매년"
}

@Composable
private fun DialogLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = Spacing.s),
    )
}


/**
 * 삭제 확인.
 *
 * 자산은 카테고리와 달리 비워둘 수 없다. transactions.account_id 가 NOT NULL 이고
 * 외래키가 CASCADE 라 그냥 지우면 그 자산의 거래가 함께 사라진다.
 * 그래서 옮길 곳을 반드시 고르게 하고, 마지막 자산은 지울 수 없다.
 */
@Composable
private fun AccountDeleteDialog(
    target: AccountDeleteTarget,
    onSelectTarget: (Long) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("'${target.account.name}' 삭제") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (target.isLast) {
                    Text(
                        text = "자산이 하나뿐입니다. 거래를 옮길 곳이 없어 지울 수 없습니다.",
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (!target.needsReassign) {
                    Text("이 자산을 쓴 내역이 없습니다. 바로 삭제합니다.")
                } else if (target.candidates.isEmpty()) {
                    Text(buildDeleteSummary(target))
                    Spacer(Modifier.height(Spacing.m))
                    Text(
                        text = "옮길 상위 자산이 없습니다. 먼저 다른 자산을 만들어 주세요.",
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text(buildDeleteSummary(target))
                    Spacer(Modifier.height(Spacing.m))
                    DialogLabel("어디로 옮길까요?")
                    Column(modifier = Modifier.selectableGroup()) {
                        target.candidates.forEach { candidate ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectTarget(candidate.id) }
                                    .padding(vertical = Spacing.xxs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = candidate.id == target.selectedTargetId,
                                    onClick = { onSelectTarget(candidate.id) },
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(candidate.colorArgb)),
                                )
                                Spacer(Modifier.width(Spacing.s))
                                Text(
                                    text = candidate.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                    if (target.selfTransfers > 0) {
                        Spacer(Modifier.height(Spacing.m))
                        Text(
                            text = "이체 ${target.selfTransfers}건은 출금과 입금이 같아져 " +
                                "함께 삭제됩니다.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = target.canDelete) { Text("삭제") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )
}

/** 카테고리 삭제 문구와 같은 모양. 하위는 내역째로 옮겨진다는 걸 함께 적는다. */
private fun buildDeleteSummary(target: AccountDeleteTarget): String {
    val parts = buildList {
        if (target.usage > 0) add("내역 ${target.usage}건")
        if (target.children > 0) add("하위 자산 ${target.children}개")
    }
    val summary = parts.joinToString(", ")
    return "이 자산에 ${summary.withSubjectJosa()} 달려 있습니다."
}

/** 실적 단계 수 상한. 카드 혜택이 그보다 잘게 나뉘는 일은 드물고, 칸이 늘면 수정 창이 길어진다. */
private const val MaxPerformanceTiers = 5

/** 혜택 한 줄의 길이. 막대 아래 한두 줄에 들어갈 만큼이면 된다. */
private const val MaxBenefitLength = 40
