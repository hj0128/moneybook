package com.hj0128.moneybook.ui.account

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.rounded.ArrowDropDown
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.hj0128.moneybook.ui.designsystem.component.AddActionButton
import com.hj0128.moneybook.ui.designsystem.component.BenefitCard
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.ui.designsystem.theme.moneyTitle
import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountNode
import com.hj0128.moneybook.data.model.AccountType
import com.hj0128.moneybook.data.model.CategoryNode
import com.hj0128.moneybook.data.model.PeriodUnit
import com.hj0128.moneybook.data.repository.AccountBilling
import com.hj0128.moneybook.data.repository.AccountLimit
import com.hj0128.moneybook.data.repository.AccountPerformance
import com.hj0128.moneybook.ui.designsystem.component.PaletteGrid
import com.hj0128.moneybook.ui.designsystem.component.LimitGauge
import com.hj0128.moneybook.ui.designsystem.component.PerformanceGauge
import com.hj0128.moneybook.ui.designsystem.component.ReorderableList
import com.hj0128.moneybook.ui.designsystem.theme.CategoryPalette
import com.hj0128.moneybook.ui.designsystem.theme.paletteColorOrDefault
import com.hj0128.moneybook.util.formatWon
import com.hj0128.moneybook.util.withSubjectJosa

/** 종류 고르기의 큰 칸. 카드는 한 칸이고, 고르면 아래에서 신용/체크를 고른다. */
private val accountKinds = listOf(AccountType.CASH, AccountType.BANK, AccountType.CARD, AccountType.POINT)
private val cardTypes = listOf(AccountType.CARD, AccountType.CHECK_CARD)

/**
 * 자산 관리: 상위 > 하위 자산을 보고 추가/수정/삭제하고, 순서를 바꾼다.
 *
 * 카테고리 관리와 같은 모양이다. 상위 줄을 누르면 하위로 들어가고, 수정은 연필로 한다.
 * 자산도 카테고리처럼 두 단계라서, 같은 구조를 다른 손놀림으로 다루게 하지 않는다.
 *
 * 여기서 정한 순서가 내역을 적을 때 결제수단이 놓이는 순서다. 자주 쓰는 것을 앞에 두면
 * 매번 찾아 누르는 손이 줄어든다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountManagerScreen(
    // 하단 바의 '자산' 탭으로 열리면 돌아갈 곳이 없어 비워 둔다.
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    viewModel: AccountManagerViewModel = viewModel(factory = AccountManagerViewModel.factory()),
) {
    val nodes by viewModel.nodes.collectAsStateWithLifecycle()
    val openParent by viewModel.openParent.collectAsStateWithLifecycle()
    val editTarget by viewModel.editTarget.collectAsStateWithLifecycle()
    val deleteTarget by viewModel.deleteTarget.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val reorderDraft by viewModel.reorderDraft.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()

    // 뒤로가기는 한 겹씩만 벗긴다. 순서 변경 중이면 모드만 끝내고, 하위를 보는 중이면 상위 목록으로.
    BackHandler(enabled = reorderDraft != null) { viewModel.stopReorder() }
    BackHandler(enabled = reorderDraft == null && openParent != null) { viewModel.closeParent() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (reorderDraft != null || openParent != null || onBack != null) {
                        IconButton(
                            onClick = {
                                when {
                                    reorderDraft != null -> viewModel.stopReorder()
                                    openParent != null -> viewModel.closeParent()
                                    else -> onBack?.invoke()
                                }
                            },
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                        }
                    }
                },
                title = {
                    val parent = openParent
                    when {
                        reorderDraft != null -> Text("순서 변경")
                        parent == null -> Text("자산")
                        else -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(parent.account.colorArgb)),
                            )
                            Spacer(Modifier.width(Spacing.s))
                            Text(parent.account.name)
                        }
                    }
                },
                actions = {
                    if (reorderDraft != null) {
                        TextButton(onClick = viewModel::stopReorder) { Text("완료") }
                    } else if (canReorder(openParent, nodes)) {
                        IconButton(onClick = viewModel::startReorder) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = "순서 변경")
                        }
                    }
                    // 순서를 바꾸는 중에는 추가 버튼을 감춘다. 목록이 바뀌면 끌던 자리가 어긋난다.
                    if (reorderDraft == null) {
                        val parent = openParent
                        AddActionButton(
                            contentDescription = if (parent == null) "자산 추가" else "하위 자산 추가",
                            onClick = {
                                if (parent == null) viewModel.startAddTopLevel() else viewModel.startAddChild(parent.account)
                            },
                        )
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
            val parent = openParent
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
            } else if (parent == null) {
                LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                    items(nodes, key = { it.account.id }) { node ->
                        ParentRow(
                            node = node,
                            onOpen = { viewModel.openParent(node.account.id) },
                            onEdit = { viewModel.startEdit(node.account) },
                            onDelete = { viewModel.startDelete(node.account) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            } else if (parent.children.isEmpty()) {
                // 카드에 들어오면 맨 위에 혜택부터. 하위 자산이 없는 카드가 대부분이라 여기서도 보여준다.
                BenefitCard(
                    account = parent.account,
                    modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                )
                CardGauges(parent.account)
                EmptyChildren(parentName = parent.account.name)
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                    item(key = "benefit") {
                        BenefitCard(
                            account = parent.account,
                            modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                        )
                        CardGauges(parent.account)
                    }
                    items(parent.children, key = { it.id }) { child ->
                        ChildRow(
                            account = child,
                            onEdit = { viewModel.startEdit(child) },
                            onDelete = { viewModel.startDelete(child) },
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
            bankAccounts = nodes.flatMap { listOf(it.account) + it.children }.filter { it.type == AccountType.BANK },
            errorMessage = errorMessage,
            onDismiss = viewModel::dismissEdit,
            onSubmit = viewModel::submitEdit,
            onErrorShown = viewModel::clearError,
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

/** 옮길 것이 하나뿐이면 순서라는 게 없다. 눌러도 아무 일 없는 버튼은 두지 않는다. */
private fun canReorder(openParent: AccountNode?, nodes: List<AccountNode>): Boolean =
    if (openParent == null) nodes.size >= 2 else openParent.children.size >= 2

/**
 * 상위 자산 한 줄. 카테고리 관리의 대분류 줄과 같은 모양이다.
 *
 * 줄을 누르면 하위로 들어간다. 수정은 연필로만 한다. 줄 탭이 수정이면 하위를 보러 들어갈 길이 없어진다.
 * 하위가 있으면 잔액은 하위까지 합친 값이다. 이걸 보려고 묶는 것이다.
 */
@Composable
private fun ParentRow(
    node: AccountNode,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val account = node.account
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "${account.name} 하위 자산 보기", onClick = onOpen),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.l, end = Spacing.xs)
                .heightIn(min = 64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(account.colorArgb)),
            )
            Spacer(Modifier.width(Spacing.m))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (node.hasChildren) {
                        "하위 ${node.children.size}개 · ${node.totalBalance.formatWon()}"
                    } else {
                        account.typeAndBalance()
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            RowActions(name = account.name, onEdit = onEdit, onDelete = onDelete)
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
            Spacer(Modifier.width(Spacing.s))
        }
        LimitBar(account)
    }
}

/** 하위 자산 한 줄. 더 들어갈 곳이 없으므로 줄 탭이 수정이다(카테고리 소분류 줄과 같다). */
@Composable
private fun ChildRow(
    account: AccountBalance,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "${account.name} 수정", onClick = onEdit),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.l, end = Spacing.xs)
                .heightIn(min = 64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(account.colorArgb)),
            )
            Spacer(Modifier.width(Spacing.m))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = account.typeAndBalance(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            RowActions(name = account.name, onEdit = onEdit, onDelete = onDelete)
        }
        LimitBar(account)
    }
}

/**
 * 한도·실적 막대. 버튼 아래까지 넓게 쓴다. 버튼 옆 좁은 칸에 넣으면 "X원 남음"이 잘린다.
 * 이름 글자가 시작하는 자리(여백 16 + 점 12 + 간격 12)에 맞춘다.
 */
@Composable
private fun LimitBar(account: AccountBalance) {
    if (account.hasLimit) {
        LimitGauge(
            account = account,
            modifier = Modifier.padding(start = 40.dp, end = Spacing.l, bottom = Spacing.m),
        )
    }
    if (account.hasPerformance) {
        PerformanceGauge(
            account = account,
            modifier = Modifier.padding(start = 40.dp, end = Spacing.l, bottom = Spacing.m),
            showProgress = false,
        )
    }
}

/**
 * 체크카드의 연결 계좌 고르기. 누르면 계좌 목록이 펼쳐진다.
 * 계좌가 하나도 없으면 고를 것이 없다고만 적는다.
 */
@Composable
private fun LinkedAccountPicker(accounts: List<AccountBalance>, selectedId: Long?, onSelect: (Long?) -> Unit) {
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
                text = selected?.name ?: "연결 안 함",
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("연결 안 함") }, onClick = { expanded = false; onSelect(null) })
            accounts.forEach { account ->
                DropdownMenuItem(
                    text = { Text(account.name) },
                    onClick = { expanded = false; onSelect(account.id) },
                )
            }
        }
    }
}

/**
 * 카드에 들어갔을 때 혜택 상자 아래의 한도·실적 막대. 목록에서 뺀 "1단계 달성 · 129,400원 남음"까지 여기서 보여준다.
 */
@Composable
private fun CardGauges(account: AccountBalance) {
    // 신용카드면 다음에 낼 돈부터. 통장에 얼마를 남겨 둬야 하는지가 카드에서 가장 먼저 궁금하다.
    account.billingPaymentDate?.takeIf { account.hasBilling }?.let { date ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${date.monthValue}월 ${date.dayOfMonth}일 결제",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(account.billingAmount.formatWon(), style = MaterialTheme.typography.moneyTitle)
        }
    }
    if (account.hasLimit) {
        LimitGauge(account = account, modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s))
    }
    if (account.hasPerformance) {
        PerformanceGauge(account = account, modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s))
    }
}

@Composable
private fun RowActions(name: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    IconButton(onClick = onEdit) {
        Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "$name 수정",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    IconButton(onClick = onDelete) {
        Icon(
            imageVector = Icons.Rounded.Delete,
            contentDescription = "$name 삭제",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
private fun EmptyChildren(parentName: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$parentName 안에 하위 자산이 없습니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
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
    // null 이면 한도 없음. 대부분의 자산은 한도가 없어서 기본값도 없음이다.
    var limitPeriod by remember(target) { mutableStateOf(existing?.limitPeriod) }
    var limitText by remember(target) { mutableStateOf(existing?.limitAmount?.toString().orEmpty()) }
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
    var excluded by remember(target) {
        mutableStateOf((target as? AccountEditTarget.Edit)?.excludedCategoryIds.orEmpty())
    }
    var pickingExclusions by remember(target) { mutableStateOf(false) }
    // 상위는 수정 창에서 바꾸지 않는다. 카테고리 소분류처럼 들어온 자리가 곧 자리다.
    val parentId = existing?.parentId
    // 하위 자산은 상위의 종류를 따른다. 결제일 칸을 보일지도 실제로 저장될 종류로 정한다.
    val effectiveType = (target as? AccountEditTarget.NewChild)?.parent?.type ?: type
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (target) {
                    AccountEditTarget.NewTopLevel -> "자산 추가"
                    is AccountEditTarget.NewChild -> "${target.parent.name} 안에 하위 자산 추가"
                    is AccountEditTarget.Edit -> "자산 수정"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    // 한도 칸까지 처음부터 보이게 넉넉히 둔다. 잘려서 스크롤해야 보이면 있는 줄 모른다.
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

                // 하위 자산은 상위의 종류를 따른다. 체크카드 아래에서 현금/은행을 고르라고 하면 이상하다.
                val underParent = target is AccountEditTarget.NewChild || parentId != null
                if (!underParent) {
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
                }

                Spacer(Modifier.height(Spacing.l))
                DialogLabel("색상")
                PaletteGrid(selected = colorArgb, onSelect = { colorArgb = it })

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

                Spacer(Modifier.height(Spacing.l))
                DialogLabel("한도")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    limitOptions.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = option == limitPeriod,
                            onClick = { limitPeriod = option },
                            shape = SegmentedButtonDefaults.itemShape(index, limitOptions.size),
                        ) {
                            Text(option.limitLabel())
                        }
                    }
                }
                if (limitPeriod != null) {
                    Spacer(Modifier.height(Spacing.s))
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { input -> limitText = input.filter { it.isDigit() } },
                        label = { Text("한도 금액") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // 실적은 한도와 따로 정한다. 복지카드처럼 한도가 있으면서 실적도 채워야 하는 카드가 있다.
                Spacer(Modifier.height(Spacing.l))
                DialogLabel("실적")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    limitOptions.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = option == performancePeriod,
                            onClick = { performancePeriod = option },
                            shape = SegmentedButtonDefaults.itemShape(index, limitOptions.size),
                        ) {
                            Text(option.limitLabel())
                        }
                    }
                }
                if (performancePeriod != null) {
                    Spacer(Modifier.height(Spacing.s))
                    // 카드사마다 실적을 1일부터 세지 않기도 한다("매월 15일 ~ 다음 달 14일"). 매년 실적은 늘 1월 1일부터다.
                    if (performancePeriod == PeriodUnit.MONTH) {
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
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSubmit(
                        name,
                        type,
                        colorArgb,
                        initialBalanceText.toLongOrNull() ?: 0L,
                        limitPeriod?.let { AccountLimit(limitText.toLongOrNull() ?: 0L, it) },
                        parentId,
                        performancePeriod?.let {
                            AccountPerformance.of(
                                performanceAmounts, it, excluded, startDay = shownStartDay, benefits = benefitTexts.toList(),
                            )
                        },
                        billingDay?.takeIf { effectiveType.isCredit }?.let { AccountBilling(it, statementStart ?: 1) },
                        linkedAccountId.takeIf { effectiveType == AccountType.CHECK_CARD },
                    )
                },
                // 한도나 실적을 고르고 금액을 비워 두면 무엇을 셀지 정할 수 없다. 저장 전에 막는다.
                enabled = name.isNotBlank() && billingValid &&
                    (limitPeriod == null || (limitText.toLongOrNull() ?: 0L) > 0L) &&
                    (performancePeriod == null ||
                        (performanceAmounts.all { it > 0L } && performanceAmounts.distinct().size == performanceAmounts.size &&
                            (performancePeriod != PeriodUnit.MONTH || startDay != null))),
            ) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )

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
    val names = nodes.flatMap { listOf(it.category) + it.children }
        .filter { it.id in excluded }
        .map { it.name }
    return if (names.isEmpty()) "없음" else names.joinToString(", ")
}

/**
 * 실적에서 뺄 카테고리 고르기.
 *
 * 대분류를 고르면 소분류도 함께 빠지므로 소분류 칸은 체크된 채 잠근다. 따로 풀 수 있게 두면
 * "공과금은 빼되 전기는 센다"가 되는데, 그런 카드는 소분류만 골라 쓰면 된다.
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
                        indent = false,
                        onToggle = {
                            // 대분류가 소분류를 덮으니 소분류 체크는 지운다. 남겨 두면 대분류를 풀었을 때 몇 개만 살아난다.
                            val childIds = node.children.map { it.id }.toSet()
                            selected = if (parentChecked) {
                                selected - node.category.id
                            } else {
                                selected - childIds + node.category.id
                            }
                        },
                    )
                    node.children.forEach { child ->
                        val checked = child.id in selected
                        ExclusionCheckRow(
                            name = child.name,
                            colorArgb = child.colorArgb,
                            checked = parentChecked || checked,
                            enabled = !parentChecked,
                            indent = true,
                            onToggle = { selected = if (checked) selected - child.id else selected + child.id },
                        )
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
    indent: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(start = if (indent) Spacing.xl else 0.dp),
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
            fontWeight = if (indent) FontWeight.Normal else FontWeight.Medium,
        )
    }
}

/** 한도 선택지. null 은 "없음"이다. */
private val limitOptions: List<PeriodUnit?> = listOf(null, PeriodUnit.MONTH, PeriodUnit.YEAR)

private fun PeriodUnit?.limitLabel(): String = when (this) {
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
