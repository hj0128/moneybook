package com.hj0128.moneybook.ui.entry

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hj0128.moneybook.ui.account.typeAndBalance
import com.hj0128.moneybook.ui.designsystem.component.SheetTitle
import com.hj0128.moneybook.ui.designsystem.theme.moneyDisplay
import com.hj0128.moneybook.ui.designsystem.theme.moneyRow
import com.hj0128.moneybook.ui.designsystem.component.ConfirmDialog
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.data.book.LedgerBook
import com.hj0128.moneybook.ui.book.BookDot
import androidx.compose.material.icons.rounded.Add
import com.hj0128.moneybook.ui.category.CategoryEditTarget
import com.hj0128.moneybook.ui.category.CategoryEditDialog
import com.hj0128.moneybook.ui.designsystem.component.limitSummary
import com.hj0128.moneybook.ui.designsystem.component.performanceSummary
import com.hj0128.moneybook.data.local.entity.CategoryEntity
import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountNode
import com.hj0128.moneybook.data.model.CategoryNode
import com.hj0128.moneybook.data.model.RepeatUnit
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.data.model.toAccountNodes
import com.hj0128.moneybook.ui.designsystem.theme.LocalLedgerColors
import com.hj0128.moneybook.util.formatAmount
import com.hj0128.moneybook.util.formatFull
import com.hj0128.moneybook.util.formatWon
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val entryTypes = listOf(
    TransactionType.EXPENSE,
    TransactionType.INCOME,
    TransactionType.TRANSFER,
)

/** 라벨 칸 너비. 값이 어느 줄에서나 같은 자리에서 시작해야 눈으로 훑기 쉽다. */
private val LabelWidth = 88.dp

/** 어느 자산 칸을 고르는 중인지. 이체는 출금/입금 두 칸을 쓴다. */
private enum class AccountTarget { FROM, TO }

/** 열린 선택 시트. [partIndex] 가 있으면 나눠서 입력 중인 그 줄의 값을 고른다. */
private sealed interface EntrySheet {
    data class Category(val partIndex: Int? = null) : EntrySheet
    data class Account(
        val target: AccountTarget,
        val title: String,
        val partIndex: Int? = null,
    ) : EntrySheet
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    onClose: () -> Unit,
    /** 저장하거나 지운 뒤. 새로 쓴 내역이면 그 날짜를 넘긴다. 목록이 그 날로 옮겨 간다. */
    onSaved: (savedNewDate: LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    editingId: Long? = null,
    recurringId: Long? = null,
    startRepeating: Boolean = false,
    onOpenRecurring: (Long) -> Unit = {},
    viewModel: EntryViewModel = viewModel(
        // 고치는 내역이 바뀌면 다른 ViewModel 이어야 한다. key 를 안 주면 같은 것을 재사용해
        // 먼저 열었던 내역이 그대로 남는다.
        key = editingId?.let { "entry-$it" } ?: recurringId?.let { "recurring-$it" },
        factory = EntryViewModel.factory(editingId, recurringId, startRepeating),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<EntrySheet?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    // 금액 말고 다른 것을 만지기 시작하면 숫자 키패드도 시스템 키보드도 자리를 비켜준다.
    val dismissInputs = {
        focusManager.clearFocus()
        viewModel.hideKeypad()
    }

    // 저장이나 삭제가 끝나면 화면을 닫는다.
    LaunchedEffect(state.isSaved, state.isDeleted) {
        if (state.isSaved || state.isDeleted) {
            // 다른 가계부에 적었으면 보던 목록에는 없으니 옮길 곳이 없다.
            val isNew = state.isSaved && !state.isEditing && !state.isEditingRecurring && state.bookId == state.startBookId
            onSaved(state.date.takeIf { isNew })
        }
    }
    var choosingBook by remember { mutableStateOf(false) }
    if (choosingBook) {
        EntryBookSheet(
            books = state.books,
            selectedId = state.bookId,
            onPick = { id ->
                choosingBook = false
                viewModel.selectBook(id)
            },
            onDismiss = { choosingBook = false },
        )
    }
    val snackbarScope = rememberCoroutineScope()
    LaunchedEffect(state.errorMessage) {
        // 보여 준 뒤 지운다. 남겨 두면 같은 이유로 다시 눌렀을 때 아무것도 안 뜬다.
        // 지우면 이 효과가 다시 돌므로 알림은 바깥 범위에서 띄운다. 안 그러면 뜨자마자 닫힌다.
        state.errorMessage?.let { message ->
            viewModel.errorShown()
            snackbarScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    val action = when {
                        state.isEditingRecurring -> "고정 지출 수정"
                        state.isEditing -> "내역 수정"
                        // 반복을 켜면 저장되는 것이 달라진다. 제목도 따라 바꿔 무엇을 만드는지 알린다.
                        state.repeatUnit != null -> "고정 지출 추가"
                        else -> "내역 추가"
                    }
                    // 가계부가 여러 권이면 어디에 적는지 붙인다. 엉뚱한 가계부에 적고 나서야 알면 늦다.
                    // 누르면 다른 가계부를 고른다. 이미 쓴 내역이면 그 가계부로 옮긴다.
                    val book = state.bookName
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = if (state.canPickBook) {
                            Modifier.clickable(onClickLabel = "가계부 고르기") { dismissInputs(); choosingBook = true }
                        } else {
                            Modifier
                        },
                    ) {
                        Text(
                            text = if (book != null) "$action · $book" else action,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (state.canPickBook) Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "닫기")
                    }
                },
                actions = {
                    // 목록에서 길게 눌러 지우는 길만 있으면 찾기 어렵다. 여기에도 둔다.
                    if (state.isEditing || state.isEditingRecurring) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = if (state.isEditingRecurring) "고정 지출 그만두기" else "이 내역 삭제",
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                // 폰 키보드가 뜨면 그 위로 저장 버튼까지 올린다.
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    // 빈 곳을 누르면 열려 있던 키패드와 키보드를 닫는다. 줄이나 입력칸 위의
                    // 탭은 그쪽에서 먼저 먹으므로 여기까지 오지 않는다.
                    .pointerInput(Unit) { detectTapGestures { dismissInputs() } },
            ) {
                TypeSelector(
                    selected = state.type,
                    onSelect = { dismissInputs(); viewModel.selectType(it) },
                )
                AmountDisplay(
                    state = state,
                    // 메모를 적다가 금액을 누르면 시스템 키보드는 내려가야 한다.
                    onClick = { focusManager.clearFocus(); viewModel.showKeypad() },
                )
                Spacer(Modifier.height(Spacing.s))

                // 줄들을 카드 하나로 묶는다. 화면 끝까지 그어진 실선은 값과 라벨을
                // 나누는 게 아니라 화면을 잘라 보이게 해서, 입력 칸이 여러 덩어리로 읽힌다.
                RowCard {
                    // 나눠서 입력 중이면 카테고리와 결제수단은 줄마다 따로 고르므로 아래 칸으로 옮겨 간다.
                    if (!state.isTransfer && !state.isSplit) {
                        PickerRow(
                            label = "카테고리",
                            value = state.selectedCategory?.label,
                            colorArgb = state.selectedCategory?.category?.colorArgb,
                            onClick = { dismissInputs(); sheet = EntrySheet.Category() },
                        )
                    }
                    // 내 자산이 아닌 곳으로 보낸 이체는 누구에게 보냈는지 적을 칸이 필요하다.
                    if (!state.isTransfer || state.toOutside) {
                        InputRow(
                            label = "거래처",
                            value = state.merchant,
                            onValueChange = viewModel::updateMerchant,
                            onFocused = viewModel::hideKeypad,
                        )
                    }

                    // 나눠서 입력 중이면 메모는 줄마다 따로 적는다.
                    if (!state.isSplit) {
                        InputRow(
                            label = "메모",
                            value = state.memo,
                            onValueChange = viewModel::updateMemo,
                            onFocused = viewModel::hideKeypad,
                        )
                    }

                    PickerRow(
                        // 고정 지출을 고칠 때 날짜는 언제 썼는지가 아니라 언제 넣을지다.
                        label = if (state.isEditingRecurring) "다음 날짜" else "날짜",
                        value = state.date.formatFull(),
                        divider = !state.isSplit,
                        onClick = { dismissInputs(); showDatePicker = true },
                    )

                    // 이미 있는 내역을 고칠 때는 고르지 않는다. 그 내역 한 줄을 고치는 화면이라
                    // 여기서 반복을 켜면 무엇이 생기는지 알기 어렵다. 나눈 결제도 반복하지 않는다.
                    if (!state.isEditing && !state.isSplit) {
                        RepeatRow(
                            selected = state.repeatUnit,
                            anchor = state.repeatAnchor,
                            date = state.date,
                            // 고정 지출을 고치는 중에 "안 함"을 고르면 무엇이 되는지 애매하다. 그만두기는 삭제 버튼으로 한다.
                            allowNone = !state.isEditingRecurring,
                            onOpen = dismissInputs,
                            onSelect = viewModel::setRepeatUnit,
                            onPickDay = viewModel::setRepeatDay,
                        )
                        // 반복을 고른 뒤에만. 은행 자동이체·월급처럼 주말이면 밀리는 것을 그대로 적는다.
                        if (state.repeatUnit != null) {
                            BusinessDayRow(checked = state.businessDay, onCheckedChange = viewModel::setBusinessDay)
                        }
                    }

                    if (state.isTransfer) {
                        PickerRow(
                            label = "출금 자산",
                            value = state.selectedAccountName,
                            onClick = {
                                dismissInputs()
                                sheet = EntrySheet.Account(AccountTarget.FROM, "출금 자산")
                            },
                        )
                        PickerRow(
                            label = "입금 자산",
                            value = if (state.toOutside) OutsideLabel else state.selectedToAccountName,
                            divider = false,
                            onClick = {
                                dismissInputs()
                                sheet = EntrySheet.Account(AccountTarget.TO, "입금 자산")
                            },
                        )
                    } else if (!state.isSplit) {
                        PickerRow(
                            label = state.type.accountLabel,
                            value = state.selectedAccountName,
                            divider = state.showsPerformanceToggle || state.showsDiscount,
                            onClick = {
                                dismissInputs()
                                sheet = EntrySheet.Account(
                                    AccountTarget.FROM,
                                    state.type.accountLabel,
                                )
                            },
                        )
                        if (state.showsDiscount) {
                            DiscountRow(
                                discount = state.discount,
                                checked = state.applyDiscount,
                                divider = state.showsPerformanceToggle,
                                onCheckedChange = viewModel::setApplyDiscount,
                            )
                        }
                        if (state.showsPerformanceToggle) {
                            if (state.type == TransactionType.INCOME) {
                                // 수입은 거꾸로 묻는다. "환불"이 켜져 있으면 실적에서 뺀다.
                                RefundRow(
                                    target = state.refundTargetLabel.orEmpty(),
                                    checked = !state.excludedFromPerformance,
                                    onCheckedChange = { viewModel.setExcludedFromPerformance(!it) },
                                )
                            } else {
                                PerformanceExcludeRow(
                                    checked = state.excludedFromPerformance,
                                    onCheckedChange = viewModel::setExcludedFromPerformance,
                                )
                            }
                        }
                    }
                }

                state.sourceRecurring?.let { source ->
                    RecurringNotice(
                        label = source.label,
                        onOpen = { onOpenRecurring(source.id) },
                    )
                }

                if (state.repeatUnit != null && !state.isEditing) {
                    RepeatHint(state)
                }

                if (!state.isTransfer && !state.savesRecurring) {
                    if (state.isSplit) {
                        Spacer(Modifier.height(Spacing.l))
                        SplitSection(
                            state = state,
                            onPickCategory = { index ->
                                dismissInputs()
                                sheet = EntrySheet.Category(partIndex = index)
                            },
                            onPickAccount = { index ->
                                dismissInputs()
                                sheet = EntrySheet.Account(
                                    AccountTarget.FROM,
                                    state.type.accountLabel,
                                    partIndex = index,
                                )
                            },
                            onEditAmount = { index ->
                                focusManager.clearFocus()
                                viewModel.editPartAmount(index)
                            },
                            onRemove = viewModel::removePart,
                            onMemoChange = viewModel::updatePartMemo,
                            onMemoFocused = viewModel::hideKeypad,
                            onExcludeChange = viewModel::setPartExcludedFromPerformance,
                            onAdd = { focusManager.clearFocus(); viewModel.addPart() },
                        )
                    } else {
                        // 한 번 긁은 결제에 여러 카테고리가 섞였거나(다이소: 면봉 + 라면),
                        // 여러 수단으로 나눠 냈을 때(체크카드 + 현금) 쓴다.
                        TextButton(
                            onClick = { focusManager.clearFocus(); viewModel.startSplit() },
                            modifier = Modifier.padding(horizontal = Spacing.s),
                        ) {
                            Text("나눠서 입력 (카테고리·결제수단별)")
                        }
                    }
                }
                Spacer(Modifier.height(Spacing.l))
            }

            // 금액을 누르면 폰의 숫자 키보드가 뜬다. 저장은 키보드 바로 위에 붙어 늘 손에 닿는다.
            if (state.keypadVisible) {
                SystemNumberInput(
                    text = with(viewModel) { state.targetText },
                    target = state.keypadTarget,
                    onChange = viewModel::setTargetAmount,
                    // 키보드의 완료를 누르면 키보드도 함께 내린다.
                    onClose = dismissInputs,
                )
            }
            SaveBar(onSave = viewModel::save, enabled = state.canSave)
        }
    }

    when (val open = sheet) {
        null -> Unit

        is EntrySheet.Category -> CategoryPickerSheet(
            nodes = state.categoryNodes,
            selectedId = open.partIndex?.let { state.parts.getOrNull(it)?.categoryId }
                ?: state.selectedCategoryId.takeIf { open.partIndex == null },
            onPick = {
                val index = open.partIndex
                if (index != null) viewModel.selectPartCategory(index, it) else viewModel.selectCategory(it)
                sheet = null
            },
            onDismiss = { sheet = null },
            onAdd = viewModel::addCategory,
            onEdit = viewModel::editCategory,
        )

        is EntrySheet.Account -> PickerSheet(
            title = open.title,
            onDismiss = { sheet = null },
        ) {
            // 이체의 입금 쪽은 내 자산이 아닐 수 있다. 다른 사람 계좌로 보낸 돈이다.
            if (open.target == AccountTarget.TO && open.partIndex == null) {
                OutsideOption(selected = state.toOutside) {
                    viewModel.selectToOutside()
                    sheet = null
                }
            }
            AccountSheetContent(
                state = state,
                target = open.target,
                partIndex = open.partIndex,
                onPick = {
                    val index = open.partIndex
                    when {
                        index != null -> viewModel.selectPartAccount(index, it)
                        open.target == AccountTarget.FROM -> viewModel.selectAccount(it)
                        else -> viewModel.selectToAccount(it)
                    }
                    sheet = null
                },
            )
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = when {
                state.isEditingRecurring -> "고정 지출을 그만둘까요?"
                state.editingSplit -> "나눈 결제 전체를 삭제할까요?"
                else -> "이 내역을 삭제할까요?"
            },
            text = when {
                state.isEditingRecurring -> "다음 달부터 자동으로 들어가지 않습니다. 이미 들어간 내역은 그대로 남습니다."
                state.editingSplit -> "나눠 저장한 줄이 모두 삭제됩니다. 되돌릴 수 없습니다."
                else -> "삭제하면 되돌릴 수 없습니다."
            },
            confirmLabel = if (state.isEditingRecurring) "그만두기" else "삭제",
            destructive = true,
            onConfirm = { confirmDelete = false; viewModel.delete() },
            onDismiss = { confirmDelete = false },
        )
    }

    if (showDatePicker) {
        DatePickerSheet(
            initialDate = state.date,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                viewModel.selectDate(it)
                showDatePicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeSelector(
    selected: TransactionType,
    onSelect: (TransactionType) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
    ) {
        entryTypes.forEachIndexed { index, type ->
            SegmentedButton(
                selected = type == selected,
                onClick = { onSelect(type) },
                shape = SegmentedButtonDefaults.itemShape(index, entryTypes.size),
            ) {
                Text(type.label)
            }
        }
    }
}

/**
 * 금액.
 *
 * 이 화면에서 가장 중요한 값이고 눌러야 키패드가 올라오므로, 카드로 띄워
 * "여기가 중심이고 눌러도 되는 자리"임을 형태로 알린다.
 * 배경에 종류 색을 아주 연하게 깔아 지출/수입을 숫자 색 말고도 읽히게 한다.
 */
@Composable
private fun AmountDisplay(state: EntryUiState, onClick: () -> Unit) {
    val ledgerColors = LocalLedgerColors.current
    val color = when (state.type) {
        TransactionType.INCOME -> ledgerColors.income
        TransactionType.EXPENSE -> ledgerColors.expense
        TransactionType.TRANSFER -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = color.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.xs),
    ) {
        Column(
            modifier = Modifier
                .clickable(onClickLabel = "금액 입력", onClick = onClick)
                .padding(horizontal = Spacing.xl, vertical = Spacing.l),
        ) {
            Text(
                text = "${state.type.label} 금액",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.s))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = state.amount.formatAmount(),
                    style = MaterialTheme.typography.moneyDisplay,
                    color = if (state.amount == 0L) MaterialTheme.colorScheme.outline else color,
                )
                Spacer(Modifier.width(Spacing.xs))
                Text(
                    text = "원",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Spacing.xs),
                )
            }
        }
    }
}

/** 입력 줄들을 담는 카드. */
@Composable
private fun RowCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.large,
            ),
    ) {
        Column(content = content)
    }
}

@Composable
private fun RowLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.width(LabelWidth),
    )
}

/** 눌러서 고르는 줄. 값이 없으면 "선택"으로 비어 있음을 알린다. */
@Composable
private fun PickerRow(
    label: String,
    value: String?,
    colorArgb: Int? = null,
    divider: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "$label 선택", onClick = onClick)
            .padding(horizontal = Spacing.l)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowLabel(label)
        Spacer(Modifier.weight(1f))
        colorArgb?.let { argb ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(argb)),
            )
            Spacer(Modifier.width(Spacing.s))
        }
        Text(
            text = value ?: "선택",
            style = MaterialTheme.typography.bodyLarge,
            color = if (value == null) MaterialTheme.colorScheme.outline
            else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.outline,
        )
    }
    if (divider) RowDivider()
}

/**
 * 이 내역만 실적에서 빼기. 상품권처럼 카테고리로는 가를 수 없는 결제에 쓴다.
 * 결제수단 바로 아래에 둔다. 실적은 그 카드의 이야기라 카드를 고른 자리 옆에 있어야 무엇을 빼는지 읽힌다.
 */
@Composable
private fun PerformanceExcludeRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = Spacing.l)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("실적에서 빼기", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** 고른 카드의 자동 할인. 켜 두면 할인을 뺀 금액으로 적는다. */
@Composable
private fun DiscountRow(discount: Long, checked: Boolean, divider: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = Spacing.l)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("카드 할인", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            text = "-${discount.formatWon()}",
            style = MaterialTheme.typography.bodyLarge,
            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = Spacing.m),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
    if (divider) RowDivider()
}

/** 고정 지출 날짜가 주말·공휴일이면 다음 영업일에 넣기. "5일이 토요일이면 7일(월)". */
@Composable
private fun BusinessDayRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = Spacing.l)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("주말·공휴일이면 다음 영업일", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
    RowDivider()
}

/**
 * 한도나 실적이 있는 자산으로 들어온 돈이 결제 취소(환불)인지. 켜져 있으면 그만큼 쓴 돈에서 빠진다.
 *
 * 처음부터 켜 둔다. 카드로 들어오는 돈은 거의 다 취소한 결제다. 캐시백처럼 카드사가 실적에서
 * 빼지 않는 돈만 끄면 된다.
 */
@Composable
private fun RefundRow(target: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = Spacing.l)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("환불", style = MaterialTheme.typography.bodyLarge)
            Text(
                text = if (checked) "결제를 취소해 돌려받은 돈이라 ${target}에서 뺍니다"
                else "캐시백처럼 환불이 아닌 돈이라 ${target}${if (target.endsWith("적")) "은" else "는"} 그대로입니다",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

/**
 * 반복 고르기. 안 함 / 매주 / 매월 / 매년.
 *
 * 고를 것마다 지금 날짜로 무엇이 되는지("매주 일요일", "매년 11월 1일")를 같이 보여준다.
 * "매주"만 적어 두면 무슨 요일인지 고르고 나서야 알 수 있다.
 */
@Composable
private fun RepeatRow(
    selected: RepeatUnit?,
    anchor: LocalDate,
    date: LocalDate,
    allowNone: Boolean,
    onOpen: () -> Unit,
    onSelect: (RepeatUnit?) -> Unit,
    onPickDay: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var pickingDay by remember { mutableStateOf(false) }
    // 메뉴를 줄 바로 아래에 띄우려고 Box 로 감싼다. 줄과 구분선은 Column 에 담아야 Box 안에서 겹치지 않는다.
    Box {
        Column {
            PickerRow(
                label = "반복",
                value = selected?.describe(anchor) ?: "안 함",
                onClick = {
                    onOpen()
                    expanded = true
                },
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(x = LabelWidth, y = 0.dp),
        ) {
            if (allowNone) {
                RepeatOption(text = "안 함", checked = selected == null) {
                    expanded = false
                    onSelect(null)
                }
            }
            RepeatUnit.entries.forEach { unit ->
                // 지금 고른 주기는 지켜 둔 기준일로, 다른 주기는 바꾸면 기준이 될 화면의 날짜로 보여준다.
                RepeatOption(
                    text = unit.describe(if (unit == selected) anchor else date),
                    checked = unit == selected,
                ) {
                    expanded = false
                    onSelect(unit)
                }
                // 이번 날짜와 매달 넣을 날이 다를 때. 5일 결제가 주말이라 7일에 나간 달에 쓴다.
                if (unit == RepeatUnit.MONTH) {
                    RepeatOption(text = "매월 다른 날…", checked = false) {
                        expanded = false
                        pickingDay = true
                    }
                }
            }
        }
    }
    if (pickingDay) {
        val current = if (selected == RepeatUnit.MONTH) anchor.dayOfMonth else date.dayOfMonth
        MonthDayDialog(
            selected = current,
            onPick = { day ->
                pickingDay = false
                onPickDay(day)
            },
            onDismiss = { pickingDay = false },
        )
    }
}

/** 1일부터 31일까지 한 칸씩. 고르면 바로 닫힌다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthDayDialog(selected: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("매월 며칠") },
        text = {
            FlowRow(maxItemsInEachRow = 7, modifier = Modifier.fillMaxWidth()) {
                (1..31).forEach { day ->
                    val isSelected = day == selected
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { onPick(day) },
                    ) {
                        Text(
                            text = "$day",
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                // 마지막 줄(29~31)이 7칸 폭을 나눠 갖지 않게 빈 칸으로 채운다.
                repeat(4) { Spacer(Modifier.weight(1f)) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
private fun RepeatOption(text: String, checked: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, fontWeight = if (checked) FontWeight.SemiBold else null) },
        trailingIcon = {
            if (checked) Icon(Icons.Rounded.Check, contentDescription = "선택됨", modifier = Modifier.size(18.dp))
        },
        onClick = onClick,
    )
}

/**
 * 반복을 골랐을 때 저장하면 무엇이 일어나는지. 오늘·지난 날·앞날에 따라 달라서 미리 알려준다.
 * 지난 날이면 몇 건이 한꺼번에 들어가는지까지 센다. 1월 1일 시작 매주로 저장했다가 40건이 쏟아지면 놀란다.
 */
@Composable
private fun RepeatHint(state: EntryUiState) {
    val unit = state.repeatUnit ?: return
    val today = LocalDate.now()
    val text = when {
        state.isEditingRecurring -> "바꾼 내용은 다음 날짜부터 들어갑니다. 이미 들어간 내역은 바뀌지 않습니다."
        state.date.isAfter(today) -> "${state.date.formatFull()}부터 ${unit.describe(state.repeatAnchor)}에 자동으로 들어갑니다."
        else -> {
            val count = generateSequence(state.date) { unit.occurrenceAfter(it, state.repeatAnchor) }
                .takeWhile { !it.isAfter(today) }
                .count()
            if (count <= 1) {
                "저장하면 이번 것이 바로 들어가고, 다음부터 자동으로 들어갑니다."
            } else {
                "저장하면 ${state.date.formatFull()}부터 오늘까지 밀린 ${count}건이 한꺼번에 들어갑니다."
            }
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.s),
    )
}

/** 고정 지출이 넣은 내역을 고칠 때. 이 줄만 바뀐다는 것과, 앞으로의 것을 바꾸는 길을 같이 보여준다. */
@Composable
private fun RecurringNotice(label: String, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.xl, end = Spacing.s, top = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Autorenew,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(Spacing.s))
        Text(
            text = "$label 고정 지출로 들어간 내역입니다. 여기서 고치면 이 내역만 바뀝니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onOpen) { Text("고정 지출") }
    }
}

/** 카드 안쪽 구분선. 라벨 시작점에 맞춰 들여써서 카드 테두리까지 닿지 않게 한다. */
@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(start = Spacing.l),
    )
}

/**
 * 줄 안에서 바로 적는 칸.
 *
 * OutlinedTextField 를 쓰면 테두리 때문에 줄 높이가 두 배가 되어 다른 줄과 어긋난다.
 * 값만 오른쪽에 두어 고르는 줄들과 같은 자리에 값이 오게 한다.
 */
@Composable
private fun InputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onFocused: () -> Unit,
    divider: Boolean = true,
) {
    // 줄 어디를 눌러도 커서가 들어와야 한다. 값 칸만 반응하면 라벨 쪽을 눌렀을 때
    // 아무 일도 일어나지 않아 고장 난 것처럼 보인다.
    //
    // requestFocus() 는 포커스만 준다. 키보드는 따로 띄워야 한다. 안 그러면
    // 커서만 깜빡이고 키보드가 안 올라와서 더 고장 난 것처럼 보인다.
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    // 커서 위치를 직접 들고 있는다. 값만 넘기면 이미 글자가 있는 칸에 들어갔을 때
    // 커서가 맨 앞에 놓여 새로 친 글자가 앞에 끼어든다("기술서적" -> "Kotlin기술서적").
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    if (field.text != value) {
        field = TextFieldValue(value, TextRange(value.length))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "$label 입력") {
                focusRequester.requestFocus()
                keyboard?.show()
            }
            .padding(horizontal = Spacing.l)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowLabel(label)
        // 입력칸은 글자 폭만 차지하고, 왼쪽 빈 공간은 이 Box 가 받는다.
        // 입력칸이 남은 폭을 다 먹으면 오른쪽 정렬된 글자 왼쪽을 누른 것이
        // "맨 앞 글자 앞"으로 해석되어 새로 친 글자가 앞에 끼어든다.
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "—",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            BasicTextField(
                value = field,
                onValueChange = {
                    field = it
                    onValueChange(it.text)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .widthIn(min = 1.dp)
                    .focusRequester(focusRequester)
                    .onFocusChanged {
                        if (it.isFocused) {
                            onFocused()
                            // 줄의 빈 곳을 눌러 들어온 경우다. 이어서 적는 게 보통이므로 끝에 둔다.
                            field = field.copy(selection = TextRange(field.text.length))
                        }
                    },
            )
        }
        // 고르는 줄의 화살표만큼 자리를 비워 값 끝이 세로로 맞는다.
        Spacer(Modifier.width(Spacing.xl))
    }
    if (divider) RowDivider()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickerSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        // 내용은 좌우 여백 없이 넘긴다. 줄을 누르는 자리(물결)가 시트 끝까지 닿아야 줄 전체가 버튼으로 읽힌다.
        Column(modifier = Modifier.padding(bottom = Spacing.xl)) {
            SheetTitle(title)
            content()
        }
    }
}

/**
 * 카테고리 선택. 왼쪽에 대분류, 오른쪽에 그 대분류에서 고를 수 있는 것.
 *
 * 예전에는 대분류 타일을 눌러 소분류 타일로 들어갔다 나오는 방식이었다. 들어가야 소분류가 보이고,
 * 다른 대분류로 가려면 ‹ 로 나왔다 다시 들어가야 했다. 두 칸으로 나누면 대분류를 바꿔 가며
 * 소분류를 바로 훑을 수 있고, 들어갔다 나오는 단계가 없다.
 *
 * 소분류가 없는 대분류는 왼쪽에서 누르면 바로 골라진다. 오른쪽에 자기 이름을 한 번 더 띄우면
 * 대분류인지 소분류인지 헷갈린다. 펼칠 것이 있는 대분류에만 › 를 달아 누르면 무엇이 일어날지
 * 미리 보이게 한다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryPickerSheet(
    nodes: List<CategoryNode>,
    selectedId: Long?,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
    onAdd: (name: String, colorArgb: Int, parentId: Long?, onResult: (Result<Long>) -> Unit) -> Unit,
    onEdit: (id: Long, name: String, colorArgb: Int, onResult: (Result<Unit>) -> Unit) -> Unit,
) {
    // 찾는 카테고리가 없으면 여기서 바로 만든다(만들면 바로 고른다). 길게 누르면 이름·색을 고친다.
    // 지우기와 순서 바꾸기는 더보기의 카테고리 관리에서 한다. 내역을 옮겨야 해서 여기서 하기엔 무겁다.
    var editTarget by remember { mutableStateOf<CategoryEditTarget?>(null) }
    var editError by remember { mutableStateOf<String?>(null) }
    // 이미 고른 소분류가 있으면 그 대분류를 펼쳐 둔다. 다시 열었을 때 어디 있었는지 바로 보인다.
    // 펼칠 수 있는 건 소분류가 있는 대분류뿐이다.
    var focusedId by remember {
        mutableStateOf(
            nodes.firstOrNull { node -> node.hasChildren && node.selectable.any { it.id == selectedId } }
                ?.category?.id
                ?: nodes.firstOrNull { it.hasChildren }?.category?.id
        )
    }
    val focused = nodes.firstOrNull { it.category.id == focusedId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(modifier = Modifier.padding(bottom = Spacing.xl)) {
            SheetTitle("카테고리 선택")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(modifier = Modifier.height(CategoryPaneHeight)) {
                Column(
                    modifier = Modifier
                        .width(ParentPaneWidth)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .verticalScroll(rememberScrollState()),
                ) {
                    nodes.forEach { node ->
                        ParentItem(
                            node = node,
                            focused = node.category.id == focusedId,
                            holdsSelection = node.selectable.any { it.id == selectedId },
                            onClick = {
                                if (node.hasChildren) focusedId = node.category.id else onPick(node.category.id)
                            },
                            onLongClick = { editTarget = CategoryEditTarget.Edit(node.category) },
                        )
                    }
                    AddCategoryItem { editTarget = CategoryEditTarget.NewTopLevel }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = Spacing.s),
                ) {
                    focused?.children?.forEach { category ->
                        val grandchildren = focused.childrenOf(category.id)
                        if (grandchildren.isEmpty()) {
                            CategoryOption(
                                category = category,
                                selected = category.id == selectedId,
                                onClick = { onPick(category.id) },
                                onLongClick = { editTarget = CategoryEditTarget.Edit(category) },
                            )
                        } else {
                            // 세 번째 단계가 있으면 두 번째 단계는 소제목이고, 그 밑을 고른다.
                            CategoryGroupLabel(category.name)
                            grandchildren.forEach { leaf ->
                                CategoryOption(
                                    category = leaf,
                                    selected = leaf.id == selectedId,
                                    onClick = { onPick(leaf.id) },
                                    onLongClick = { editTarget = CategoryEditTarget.Edit(leaf) },
                                    indented = true,
                                )
                            }
                        }
                    }
                    focused?.let { parent ->
                        AddCategoryItem { editTarget = CategoryEditTarget.NewChild(parent.category) }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }

    editTarget?.let { target ->
        fun close() {
            editTarget = null
            editError = null
        }
        CategoryEditDialog(
            target = target,
            errorMessage = editError,
            onDismiss = ::close,
            onSubmit = { name, color ->
                when (target) {
                    is CategoryEditTarget.Edit -> onEdit(target.category.id, name, color) { result ->
                        result.onSuccess { close() }.onFailure { editError = it.message }
                    }
                    else -> {
                        val parentId = (target as? CategoryEditTarget.NewChild)?.parent?.id
                        onAdd(name, color, parentId) { result ->
                            result.onSuccess { id -> close(); onPick(id) }.onFailure { editError = it.message }
                        }
                    }
                }
            },
            onErrorShown = { editError = null },
        )
    }
}

/** 카테고리 고르는 창 각 칸 맨 아래의 "+ 추가". */
@Composable
private fun AddCategoryItem(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "카테고리 추가", onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = Spacing.m + Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(Spacing.s))
        Text("추가", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
    }
}

private val CategoryPaneHeight = 420.dp
private val ParentPaneWidth = 132.dp

/**
 * 왼쪽 대분류 한 줄. 펼친 줄은 바탕을 오른쪽과 같은 색으로 칠해 오른쪽 칸과 이어져 보이게 한다.
 * 고른 것(자신 또는 그 소분류)이 있으면 체크를 단다. 다른 대분류를 보는 중에도 지금 무엇을
 * 골라 뒀는지 잃지 않는다. 펼칠 소분류가 있으면 › 를 단다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParentItem(
    node: CategoryNode,
    focused: Boolean,
    holdsSelection: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (focused) BottomSheetDefaults.ContainerColor else Color.Transparent)
            .combinedClickable(
                onClickLabel = if (node.hasChildren) "${node.category.name} 펼치기" else "${node.category.name} 선택",
                onLongClickLabel = "${node.category.name} 고치기",
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(Color(node.category.colorArgb)),
        )
        Spacer(Modifier.width(Spacing.m))
        Text(
            text = node.category.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal,
            color = if (focused) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (holdsSelection) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "선택됨",
                modifier = Modifier.size(16.dp),
                tint = Color(node.category.colorArgb),
            )
        }
        if (node.hasChildren) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

/** 오른쪽 칸의 소제목. 세 단계 카테고리의 가운데 단계(생활비 > **식비** > 마트). 누르지 않는다. */
@Composable
private fun CategoryGroupLabel(name: String) {
    Text(
        text = name,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        // 점과 같은 자리에서 시작한다. 밑의 세 번째 단계는 한 칸 더 들어간다.
        modifier = Modifier.padding(start = Spacing.m + Spacing.m, end = Spacing.m, top = Spacing.m, bottom = Spacing.xxs),
    )
}

/** 오른쪽에서 실제로 고르는 한 줄. 누르면 바로 골라지고 시트가 닫힌다. */
@Composable
private fun CategoryOption(
    category: CategoryEntity,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    /** 세 번째 단계. 소제목 밑에 들여 써서, 소제목이 없는 바로 아래 단계와 섞여 보이지 않게 한다. */
    indented: Boolean = false,
) {
    val color = Color(category.colorArgb)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) Spacing.m + Spacing.l else Spacing.m, end = Spacing.m, top = Spacing.xxs, bottom = Spacing.xxs)
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) color.copy(alpha = 0.16f) else Color.Transparent)
            .combinedClickable(onLongClickLabel = "${category.name} 고치기", onLongClick = onLongClick, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(Spacing.m))
        Text(
            text = category.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "선택됨",
                modifier = Modifier.size(20.dp),
                tint = color,
            )
        }
    }
}

@Composable
private fun AccountSheetContent(
    state: EntryUiState,
    target: AccountTarget,
    partIndex: Int? = null,
    onPick: (Long) -> Unit,
) {
    // 이체에서 출금과 입금이 같은 자산이면 안 되므로 반대쪽에 고른 것은 막는다.
    // 나눈 줄은 이체가 아니라 막을 것이 없다.
    val blockedId = when {
        partIndex != null -> null
        target == AccountTarget.FROM -> state.selectedToAccountId
        else -> state.selectedAccountId
    }
    val selectedId = when {
        partIndex != null -> state.parts.getOrNull(partIndex)?.accountId
        target == AccountTarget.FROM -> state.selectedAccountId
        else -> state.selectedToAccountId
    }

    val nodes = remember(state.accounts) { state.accounts.toAccountNodes() }

    // 하위 자산이 하나도 없으면 오른쪽 칸이 늘 빈다. 그때는 예전처럼 한 줄 목록이 낫다.
    if (nodes.none { it.hasChildren }) {
        Column(
            modifier = Modifier
                .heightIn(max = AccountListMaxHeight)
                .verticalScroll(rememberScrollState()),
        ) {
            nodes.forEach { node ->
                AccountOption(
                    account = node.account,
                    selected = node.account.id == selectedId,
                    enabled = node.account.id != blockedId,
                    onClick = { onPick(node.account.id) },
                )
            }
        }
        return
    }

    // 카테고리 선택과 같은 두 칸. 왼쪽에 상위, 오른쪽에 그 상위에서 고를 수 있는 하위.
    // 이미 고른 하위가 있으면 그 상위를 펼쳐 둔다. 다시 열었을 때 어디 있었는지 바로 보인다.
    var focusedId by remember {
        mutableStateOf(
            nodes.firstOrNull { node -> node.hasChildren && node.children.any { it.id == selectedId } }
                ?.account?.id
                ?: nodes.firstOrNull { it.hasChildren }?.account?.id
        )
    }
    val focused = nodes.firstOrNull { it.account.id == focusedId }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(modifier = Modifier.height(AccountPaneHeight)) {
        Column(
            modifier = Modifier
                .width(AccountParentPaneWidth)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .verticalScroll(rememberScrollState()),
        ) {
            nodes.forEach { node ->
                AccountParentItem(
                    node = node,
                    focused = node.account.id == focusedId,
                    holdsSelection = node.selectable.any { it.id == selectedId },
                    // 하위가 없는 상위는 여기서 바로 고른다. 이체 반대쪽에 고른 것이면 막는다.
                    enabled = node.hasChildren || node.account.id != blockedId,
                    onClick = {
                        if (node.hasChildren) focusedId = node.account.id else onPick(node.account.id)
                    },
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = Spacing.s),
        ) {
            focused?.children?.forEach { account ->
                AccountOption(
                    account = account,
                    selected = account.id == selectedId,
                    enabled = account.id != blockedId,
                    onClick = { onPick(account.id) },
                )
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** 자산이 많아도 시트가 화면을 다 덮지 않게. 넘치면 안에서 스크롤한다. */
private val AccountListMaxHeight = 480.dp
private val AccountPaneHeight = 400.dp
/** 카테고리 칸보다 조금 넓다. 상위 줄에 "-5,112,450원" 같은 잔액이 함께 들어가야 한다. */
private val AccountParentPaneWidth = 156.dp

/**
 * 왼쪽 상위 자산 한 줄. 카테고리 선택의 대분류 줄([ParentItem])과 같은 모양이다.
 * 잔액은 하위까지 합친 값을 작게 붙인다. 고르기 전에 "이 묶음에 얼마 남았나"를 본다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountParentItem(
    node: AccountNode,
    focused: Boolean,
    holdsSelection: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val account = node.account
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (focused) BottomSheetDefaults.ContainerColor else Color.Transparent)
            .clickable(
                enabled = enabled,
                onClickLabel = if (node.hasChildren) "${account.name} 펼치기" else "${account.name} 선택",
                onClick = onClick,
            )
            .heightIn(min = 56.dp)
            .padding(horizontal = Spacing.m, vertical = Spacing.s)
            .alpha(if (enabled) 1f else 0.38f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(Color(account.colorArgb)),
        )
        Spacer(Modifier.width(Spacing.m))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal,
                color = if (focused) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = node.totalBalance.formatWon(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (holdsSelection) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "선택됨",
                modifier = Modifier.size(16.dp),
                tint = Color(account.colorArgb),
            )
        }
        if (node.hasChildren) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

/**
 * 결제수단 한 줄. [색 배지] 이름 / 종류 · 잔액 (· 한도 남은 금액) ……… ✓
 *
 * 고를 때 보고 싶은 값을 한 줄에 모은다. 잔액은 "이걸로 내도 되나", 한도는 복지포인트처럼
 * "얼마 남았나"를 고르기 전에 확인하려는 것이다. 자산 관리 화면까지 가지 않아도 된다.
 *
 * 배지는 자산 색에 이름 첫 글자를 얹는다. 점 하나보다 커서 색으로 먼저 찾을 수 있다.
 */
@Composable
private fun AccountOption(
    account: AccountBalance,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val color = Color(account.colorArgb)
    val ledgerColors = LocalLedgerColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) color.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = Spacing.m, vertical = Spacing.s)
            // 이체에서 반대쪽에 이미 고른 자산은 흐리게. 숨기면 목록 순서가 달라져 찾기 어렵다.
            .alpha(if (enabled) 1f else 0.38f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = account.name.take(1),
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
        }
        Spacer(Modifier.width(Spacing.m))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // 이름이 곧 종류면("현금") 종류는 빼고 잔액만. "현금 / 현금 · 1,000원"은 군더더기다.
            Text(
                text = if (account.name == account.type.label && account.linkedAccountName == null) {
                    account.balance.formatWon()
                } else {
                    account.typeAndBalance()
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (account.hasLimit) {
                val over = account.limitRemaining < 0
                Text(
                    text = limitSummary(account),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (over) ledgerColors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // 어느 카드로 긁을지 고르는 자리라, 실적이 얼마 남았는지가 바로 쓸모 있다.
            if (account.hasPerformance) {
                Text(
                    text = performanceSummary(account),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (account.performanceAchieved) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "선택됨",
                modifier = Modifier.size(20.dp),
                tint = color,
            )
        }
    }
}

/**
 * 나눠서 입력하는 칸. 줄마다 카테고리 · 결제수단 · 금액.
 *
 * 마지막 줄은 남은 금액을 자동으로 받는다. 둘로 나누는 흔한 경우에는 첫 줄 금액만 적으면 끝난다.
 */
@Composable
private fun SplitSection(
    state: EntryUiState,
    onPickCategory: (Int) -> Unit,
    onPickAccount: (Int) -> Unit,
    onEditAmount: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMemoChange: (Int, String) -> Unit,
    onMemoFocused: () -> Unit,
    onExcludeChange: (Int, Boolean) -> Unit,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.xl, end = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "나눠서 입력",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onAdd) { Text("+ 줄 추가") }
    }
    RowCard {
        state.parts.forEachIndexed { index, part ->
            SplitPartRow(
                state = state,
                index = index,
                part = part,
                onPickCategory = { onPickCategory(index) },
                onPickAccount = { onPickAccount(index) },
                onEditAmount = { onEditAmount(index) },
                onRemove = { onRemove(index) },
                onMemoChange = { onMemoChange(index, it) },
                onMemoFocused = onMemoFocused,
                onExcludeChange = { onExcludeChange(index, it) },
            )
            if (index != state.parts.lastIndex) RowDivider()
        }
    }
    Text(
        text = "마지막 줄에는 남은 금액이 자동으로 들어갑니다. 한 줄만 남기면 나누기가 끝납니다.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.s),
    )
}

@Composable
private fun SplitPartRow(
    state: EntryUiState,
    index: Int,
    part: SplitPart,
    onPickCategory: () -> Unit,
    onPickAccount: () -> Unit,
    onEditAmount: () -> Unit,
    onRemove: () -> Unit,
    onMemoChange: (String) -> Unit,
    onMemoFocused: () -> Unit,
    onExcludeChange: (Boolean) -> Unit,
) {
    val category = state.categoryNodes.findSelected(part.categoryId)
    val accountName = state.accounts.firstOrNull { it.id == part.accountId }?.name
    val isRemainder = index == state.parts.lastIndex
    val amount = state.partAmount(index)
    val editing = state.keypadVisible && state.keypadTarget == index
    val amountColor = when {
        // 앞 줄들이 총액을 넘겨 남은 금액이 0 이하면 저장할 수 없다. 색으로 먼저 알린다.
        isRemainder && amount <= 0 -> MaterialTheme.colorScheme.error
        editing -> MaterialTheme.colorScheme.primary
        !isRemainder && part.amountText.isEmpty() -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(modifier = Modifier.padding(start = Spacing.l, top = Spacing.xs, bottom = Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClickLabel = "카테고리 선택", onClick = onPickCategory)
                    .heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            category?.category?.colorArgb?.let { Color(it) }
                                ?: MaterialTheme.colorScheme.outlineVariant
                        ),
                )
                Spacer(Modifier.width(Spacing.s))
                Text(
                    text = category?.label ?: "카테고리 선택",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (category == null) MaterialTheme.colorScheme.outline
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(enabled = !isRemainder, onClickLabel = "금액 입력", onClick = onEditAmount)
                    .padding(horizontal = Spacing.s, vertical = Spacing.xs),
            ) {
                Text(
                    text = if (!isRemainder && part.amountText.isEmpty()) "금액" else "${amount.formatAmount()}원",
                    style = MaterialTheme.typography.moneyRow,
                    color = amountColor,
                )
                if (isRemainder) {
                    Text(
                        text = "남은 금액",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "이 줄 삭제",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
        }
        Row(
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(onClickLabel = "결제수단 선택", onClick = onPickAccount)
                .padding(start = Spacing.l, end = Spacing.xs, top = Spacing.xxs, bottom = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = accountName ?: "${state.type.accountLabel} 선택",
                style = MaterialTheme.typography.bodyMedium,
                color = if (accountName == null) MaterialTheme.colorScheme.outline
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
        }
        PartMemoField(
            value = part.memo,
            onValueChange = onMemoChange,
            onFocused = onMemoFocused,
        )
        // 실적 있는 카드를 고른 줄에만. 결제수단 글자와 같은 들여쓰기라 그 줄에 딸린 값으로 읽힌다.
        if (state.partShowsPerformanceToggle(index)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = part.excludedFromPerformance,
                        role = Role.Switch,
                        onValueChange = onExcludeChange,
                    )
                    .padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "실적에서 빼기",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = part.excludedFromPerformance, onCheckedChange = null)
            }
        }
    }
}

/**
 * 나눈 줄의 메모. 같은 결제라도 줄마다 산 것이 다르다(식비 "라면", 생활용품 "면봉").
 *
 * 결제수단 글자와 같은 들여쓰기·크기로 두어 그 줄에 딸린 값으로 읽히게 한다.
 */
@Composable
private fun PartMemoField(
    value: String,
    onValueChange: (String) -> Unit,
    onFocused: () -> Unit,
) {
    Box(modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.s)) {
        if (value.isEmpty()) {
            Text(
                text = "메모",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onFocused() },
        )
    }
}

/** 저장 버튼. 키패드가 접혀 있어도 눌러야 하므로 키패드 밖에 둔다. */
@Composable
private fun SaveBar(onSave: () -> Unit, enabled: Boolean) {
    // 덜 채웠으면 회색으로 보이되 누를 수는 있다. 누르면 무엇이 빠졌는지 아래에 알려 준다.
    // 그냥 막아 두면 왜 안 되는지 알 길이 없다.
    val colors = if (enabled) {
        ButtonDefaults.buttonColors()
    } else {
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
    }
    Surface(tonalElevation = 2.dp) {
        Button(
            onClick = onSave,
            colors = colors,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.s)
                .heightIn(min = 52.dp),
        ) {
            Text("저장", style = MaterialTheme.typography.titleMedium)
        }
    }
}

/**
 * 금액 입력용 폰 숫자 키보드.
 *
 * 보이는 금액은 위의 큰 숫자(콤마, "원")가 그대로 맡고, 이 칸은 숫자 키보드를 띄워 글자만 받는다.
 * 키보드 종류를 숫자로 정해 두어 한글·영어 자판이 먼저 뜨지 않는다. 커서는 늘 끝이다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SystemNumberInput(
    text: String,
    /** 어느 칸을 고치는지(총액이면 null). 바뀌면 키보드를 다시 붙인다. */
    target: Int?,
    onChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    BasicTextField(
        value = TextFieldValue(text, TextRange(text.length)),
        onValueChange = { onChange(it.text) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onClose() }),
        modifier = Modifier
            .size(1.dp)
            .alpha(0f)
            .focusRequester(focusRequester),
    )
    LaunchedEffect(target) {
        focusRequester.requestFocus()
        keyboard?.show()
    }
    // 키보드를 뒤로가기나 키보드의 ⌄ 로 내리면 금액 고치기도 끝난 것이다.
    val imeVisible = WindowInsets.isImeVisible
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible) {
        if (imeVisible) shown = true else if (shown) onClose()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerSheet(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    // DatePicker 는 UTC 자정 기준 millis 를 쓴다. 로컬 타임존으로 변환하면 하루가 밀린다.
    val pickerState = androidx.compose.material3.rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toEpochDay() * MILLIS_PER_DAY,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        onConfirm(
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        )
                    } else {
                        onDismiss()
                    }
                }
            ) { Text("확인") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

private const val MILLIS_PER_DAY = 24L * 60 * 60 * 1000

/** 적을 가계부 고르기. 가계부 바꾸기 창과 같은 모양이지만, 고르면 이 내역만 그 가계부로 간다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryBookSheet(
    books: List<LedgerBook>,
    selectedId: Long,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle("가계부")
        books.forEach { book ->
            val selected = book.id == selectedId
            ListItem(
                leadingContent = { BookDot(book.colorArgb) },
                headlineContent = { Text(book.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                trailingContent = if (selected) {
                    { Icon(Icons.Rounded.Check, contentDescription = "선택됨", tint = MaterialTheme.colorScheme.primary) }
                } else {
                    null
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { if (selected) onDismiss() else onPick(book.id) },
            )
        }
        Spacer(Modifier.height(Spacing.l))
    }
}

private const val OutsideLabel = "내 자산 아님"

/** 이체 입금 자산 맨 위의 "내 자산 아님". 자산 줄과 같은 모양으로, 동그라미에는 바깥으로 나가는 화살표를 둔다. */
@Composable
private fun OutsideOption(selected: Boolean, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.outline
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) color.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(Spacing.m))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = OutsideLabel,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(
                text = "지출에는 넣지 않습니다",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "선택됨", modifier = Modifier.size(20.dp))
        }
    }
}
