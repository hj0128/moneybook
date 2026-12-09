package com.hj0128.moneybook.ui.ledger

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hj0128.moneybook.ui.designsystem.component.AddActionButton
import com.hj0128.moneybook.data.model.LedgerPeriod
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.ui.book.BookChip
import com.hj0128.moneybook.ui.book.LedgerBookSheet
import com.hj0128.moneybook.ui.book.LedgerBookViewModel
import com.hj0128.moneybook.ui.designsystem.theme.Spacing

/** 내역 화면에 두는 탭. 카테고리별은 하단 바의 '통계'가 맡는다. */
private val HistoryTabs = listOf(LedgerTab.DAILY, LedgerTab.MONTHLY)

/**
 * 원장. 하단 바의 '내역'(일별·월별)과 '통계'(카테고리별)가 이 화면 하나를 [stats] 로 나눠 쓴다.
 *
 * 둘이 같은 [viewModel] 을 받아 보던 기간이 이어진다. 내역에서 11월을 보다 통계로 가면 11월 통계가 나온다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    stats: Boolean,
    viewModel: LedgerViewModel,
    onAddTransaction: () -> Unit,
    onOpenCategory: (categoryId: Long, period: LedgerPeriod) -> Unit,
    onOpenUncategorized: (type: TransactionType, period: LedgerPeriod) -> Unit,
    onOpenAccount: (accountId: Long, type: TransactionType, period: LedgerPeriod) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier,
    bookViewModel: LedgerBookViewModel = viewModel(factory = LedgerBookViewModel.Factory),
) {
    LaunchedEffect(stats) { viewModel.showSection(stats) }

    val books by bookViewModel.books.collectAsStateWithLifecycle()
    // 가계부가 한 권이면 이름 줄을 감춘다. 한 권만 쓰는 사람에게는 예전 화면 그대로다.
    val currentBook = books.takeIf { it.size > 1 }?.firstOrNull { it.id == bookViewModel.currentBookId }
    var choosingBook by remember { mutableStateOf(false) }
    val selectedTab by viewModel.tab.collectAsStateWithLifecycle()
    // 탭을 바꾸는 LaunchedEffect 는 첫 그림 다음에 돈다. 그 한 장면에도 맞는 내용을 그리도록 여기서 정한다.
    val tab = when {
        stats -> LedgerTab.CATEGORY
        selectedTab == LedgerTab.CATEGORY -> LedgerTab.DAILY
        else -> selectedTab
    }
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
                            BookChip(book = currentBook, onClick = { choosingBook = true })
                        }
                        PeriodSelector(
                            // 한 해를 통째로 보는 중이면 제목도 연도만 쓴다. 화살표 보폭과 같은 기준이다.
                            label = when {
                                viewModel.isRangeView(tab, categoryMode) -> categoryPeriod.label
                                viewModel.isYearView(tab, categoryMode) -> "${yearMonth.year}년"
                                else -> "${yearMonth.year}년 ${yearMonth.monthValue}월"
                            },
                            // "2025.12.15 ~ 2026.1.14"는 큰 글씨로는 검색 버튼까지 밀고 들어간다.
                            compact = viewModel.isRangeView(tab, categoryMode),
                            onPrevious = viewModel::showPrevious,
                            onNext = viewModel::showNext,
                        )
                    }
                },
                actions = {
                    // 메뉴 안에 넣지 않는다. 자주 쓰는데 한 번 더 눌러야 하면 안 쓰게 된다.
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = "검색")
                    }
                    AddActionButton(contentDescription = "거래 추가", onClick = onAddTransaction)
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            if (!stats) {
                PrimaryTabRow(selectedTabIndex = HistoryTabs.indexOf(tab).coerceAtLeast(0)) {
                    HistoryTabs.forEach { entry ->
                        Tab(
                            selected = entry == tab,
                            onClick = { viewModel.selectTab(entry) },
                            text = { Text(entry.label) },
                        )
                    }
                }
            }

            when (tab) {
                LedgerTab.DAILY -> DailyTab(
                    viewModel = viewModel,
                    onRequestDelete = { pendingDeleteId = it },
                    onOpenTransaction = onOpenTransaction,
                    onAddTransaction = onAddTransaction,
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

/**
 * 기간 제목과 앞뒤 화살표. 기간이 바뀌면 누른 방향으로 제목이 밀려 나간다.
 * 어느 쪽으로 움직였는지 눈으로 따라갈 수 있어, 화살표를 잘못 눌렀을 때 바로 알아챈다.
 */
@Composable
private fun PeriodSelector(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    compact: Boolean = false,
) {
    var direction by remember { mutableIntStateOf(1) }
    val style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge
    // ‹ 날짜 › 순서. 날짜 폭이 달마다 바뀌면 › 가 손가락 밑에서 움직이니, 가장 긴 달 이름 폭은 늘 잡아 둔다.
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val minWidth = remember(style, density) {
        with(density) { measurer.measure("0000년 00월", style).size.width.toDp() }
    }
    // ‹ 는 버튼 안쪽 여백만큼 당겨, 화살표 모양이 자산·더보기 탭 제목과 같은 선에서 시작하게 한다.
    Row(
        modifier = Modifier.offset(x = -ChevronInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { direction = -1; onPrevious() }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "이전")
        }
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                (slideInHorizontally { it / 3 * direction } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 3 * direction } + fadeOut())
            },
            contentAlignment = Alignment.Center,
            modifier = Modifier.widthIn(min = minWidth),
            label = "period",
        ) { text ->
            Text(text = text, style = style, maxLines = 1)
        }
        IconButton(onClick = { direction = 1; onNext() }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "다음")
        }
    }
}

/** 48dp 버튼 안에서 ‹ 모양이 시작하기까지의 여백. */
private val ChevronInset = 20.dp

