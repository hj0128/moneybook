package com.hj0128.moneybook.ui.ledger

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hj0128.moneybook.data.model.LedgerPeriod
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.ui.book.BookChip
import com.hj0128.moneybook.ui.book.LedgerBookSheet
import com.hj0128.moneybook.ui.book.LedgerBookViewModel
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    onAddTransaction: () -> Unit,
    onOpenCategory: (categoryId: Long, period: LedgerPeriod) -> Unit,
    onOpenUncategorized: (type: TransactionType, period: LedgerPeriod) -> Unit,
    onOpenAccount: (accountId: Long, type: TransactionType, period: LedgerPeriod) -> Unit,
    onManageCategories: () -> Unit,
    onManageAccounts: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBudget: () -> Unit,
    onManageBooks: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LedgerViewModel = viewModel(
        factory = LedgerViewModel.factory(YearMonth.now())
    ),
    bookViewModel: LedgerBookViewModel = viewModel(factory = LedgerBookViewModel.Factory),
) {
    val books by bookViewModel.books.collectAsStateWithLifecycle()
    // 가계부가 한 권이면 이름 줄을 감춘다. 한 권만 쓰는 사람에게는 예전 화면 그대로다.
    val currentBook = books.takeIf { it.size > 1 }?.firstOrNull { it.id == bookViewModel.currentBookId }
    var choosingBook by remember { mutableStateOf(false) }
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val yearMonth by viewModel.yearMonth.collectAsStateWithLifecycle()
    val categoryType by viewModel.categoryType.collectAsStateWithLifecycle()
    val categoryMode by viewModel.categoryMode.collectAsStateWithLifecycle()
    val categoryPeriod by viewModel.categoryPeriod.collectAsStateWithLifecycle()
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                // 이름 줄이 붙으면 기본 높이에서는 날짜 줄이 눌린다.
                expandedHeight = if (currentBook != null) 88.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                title = {
                    Column {
                        if (currentBook != null) {
                            BookChip(
                                book = currentBook,
                                onClick = { choosingBook = true },
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                        PeriodSelector(
                        // 한 해를 통째로 보는 중이면 제목도 연도만 쓴다. 화살표 보폭과 같은 기준이다.
                        label = when {
                            viewModel.isRangeView(tab, categoryMode) -> categoryPeriod.label
                            viewModel.isYearView(tab, categoryMode) -> "${yearMonth.year}년"
                            else -> "${yearMonth.year}년 ${yearMonth.monthValue}월"
                        },
                        // "2025.12.15 ~ 2026.1.14"는 큰 글씨로는 검색·메뉴 버튼까지 밀고 들어간다.
                        compact = viewModel.isRangeView(tab, categoryMode),
                        onPrevious = viewModel::showPrevious,
                        onNext = viewModel::showNext,
                    )
                    }
                },
                actions = {
                    // 메뉴 안에 넣지 않는다. 자주 쓰는데 한 번 더 눌러야 하면 안 쓰게 된다.
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Default.Search, contentDescription = "검색")
                    }
                    OverflowMenu(
                        onManageCategories = onManageCategories,
                        onManageAccounts = onManageAccounts,
                        onOpenBackup = onOpenBackup,
                        onOpenRecurring = onOpenRecurring,
                        onOpenBudget = onOpenBudget,
                        onManageBooks = onManageBooks,
                    )
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTransaction) {
                Icon(Icons.Default.Add, contentDescription = "거래 추가")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            TabRow(selectedTabIndex = tab.ordinal) {
                LedgerTab.entries.forEach { entry ->
                    Tab(
                        selected = entry == tab,
                        onClick = { viewModel.selectTab(entry) },
                        text = { Text(entry.label) },
                    )
                }
            }

            when (tab) {
                LedgerTab.DAILY -> DailyTab(
                    viewModel = viewModel,
                    onRequestDelete = { pendingDeleteId = it },
                    onOpenTransaction = onOpenTransaction,
                )

                LedgerTab.MONTHLY -> MonthlyTab(viewModel = viewModel)

                LedgerTab.CATEGORY -> CategoryTab(
                    viewModel = viewModel,
                    // 지금 보고 있는 기간(한 달 또는 한 해)을 그대로 넘긴다. 상세는 그 기간에 고정된다.
                    onOpenCategory = { categoryId ->
                        onOpenCategory(categoryId, categoryPeriod)
                    },
                    onOpenUncategorized = {
                        onOpenUncategorized(categoryType, categoryPeriod)
                    },
                    onOpenAccount = { accountId ->
                        onOpenAccount(accountId, categoryType, categoryPeriod)
                    },
                    onOpenBudget = onOpenBudget,
                )
            }
        }
    }

    if (choosingBook) {
        LedgerBookSheet(
            viewModel = bookViewModel,
            onDismiss = { choosingBook = false },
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

/** 설정거리가 관리 화면 몇 개뿐이라 설정 화면을 따로 두지 않고 여기에 단다. */
@Composable
private fun OverflowMenu(
    onManageCategories: () -> Unit,
    onManageAccounts: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenBudget: () -> Unit,
    onManageBooks: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    IconButton(onClick = { expanded = true }) {
        Icon(Icons.Default.MoreVert, contentDescription = "메뉴")
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false },
    ) {
        DropdownMenuItem(
            text = { Text("카테고리 관리") },
            onClick = {
                expanded = false
                onManageCategories()
            },
        )
        DropdownMenuItem(
            text = { Text("자산 관리") },
            onClick = {
                expanded = false
                onManageAccounts()
            },
        )
        DropdownMenuItem(
            text = { Text("예산") },
            onClick = {
                expanded = false
                onOpenBudget()
            },
        )
        DropdownMenuItem(
            text = { Text("고정 지출") },
            onClick = {
                expanded = false
                onOpenRecurring()
            },
        )
        DropdownMenuItem(
            text = { Text("백업 / 내보내기") },
            onClick = {
                expanded = false
                onOpenBackup()
            },
        )
        // 맨 아래에 둔다. 가계부를 한 권만 쓰면 여기서 두 번째를 만든다.
        DropdownMenuItem(
            text = { Text("가계부 관리") },
            onClick = {
                expanded = false
                onManageBooks()
            },
        )
    }
}

@Composable
private fun PeriodSelector(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    compact: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "이전")
        }
        Text(
            text = label,
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            maxLines = 1,
        )
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "다음")
        }
    }
}
