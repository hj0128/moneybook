package com.hj0128.moneybook.ui.navigation

import android.os.Bundle
import androidx.compose.runtime.Composable
import com.hj0128.moneybook.ui.designsystem.component.IconBadge
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.twotone.PieChart
import androidx.compose.material.icons.twotone.GridView
import androidx.compose.material.icons.twotone.AccountBalanceWallet
import androidx.compose.material.icons.automirrored.twotone.ReceiptLong
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import com.hj0128.moneybook.ui.ledger.LedgerViewModel
import com.hj0128.moneybook.ui.more.MoreScreen
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hj0128.moneybook.data.model.LedgerPeriod
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.ui.account.AccountManagerScreen
import com.hj0128.moneybook.ui.account.AssetDetailScreen
import com.hj0128.moneybook.ui.backup.BackupScreen
import com.hj0128.moneybook.ui.budget.BudgetScreen
import com.hj0128.moneybook.ui.category.CategoryManagerScreen
import com.hj0128.moneybook.ui.entry.EntryScreen
import com.hj0128.moneybook.ui.ledger.CategoryDetailScreen
import com.hj0128.moneybook.ui.book.LedgerBookManagerScreen
import com.hj0128.moneybook.ui.ledger.DetailSource
import com.hj0128.moneybook.ui.ledger.LedgerScreen
import com.hj0128.moneybook.ui.recurring.RecurringScreen
import com.hj0128.moneybook.ui.search.SearchScreen
import java.time.LocalDate
import java.time.YearMonth

object Routes {
    /** 하단 바 '내역'. 일별·월별 탭. */
    const val LEDGER = "ledger"

    /** 하단 바 '통계'. 카테고리·결제수단별 합계. */
    const val STATS = "stats"

    /** 자산 상세. 자산 탭에서 자산을 누르면 온다(잔액과 그 자산의 모든 내역). */
    const val ASSET_DETAIL = "asset/{accountId}"

    fun assetDetail(accountId: Long): String = "asset/$accountId"

    /** 하단 바 '더보기'. 관리 화면과 설정. */
    const val MORE = "more"
    const val ENTRY = "entry"

    /** 기존 내역 수정. 입력 화면을 그대로 쓰고 채워둘 내역 id 만 넘긴다. */
    const val ENTRY_EDIT = "entry/{transactionId}"

    fun entryEdit(transactionId: Long): String = "entry/$transactionId"
    const val CATEGORY_MANAGER = "categories"
    const val ACCOUNT_MANAGER = "accounts"
    const val BACKUP = "backup"
    const val RECURRING = "recurring"
    const val SEARCH = "search"
    const val BUDGET = "budget"
    const val LEDGER_BOOKS = "books"

    /** 고정 지출 추가. 입력 화면을 반복을 켠 채로 연다. */
    const val RECURRING_NEW = "recurring/new"

    /** 고정 지출 수정. 입력 화면에 그 고정 지출을 채워서 연다. */
    const val RECURRING_EDIT = "recurring/edit/{recurringId}"

    fun recurringEdit(recurringId: Long): String = "recurring/edit/$recurringId"

    /**
     * 직접 고른 기간은 연/월 두 칸으로 나타낼 수 없어 시작·끝 날짜(epoch day)를 뒤에 붙인다.
     * 연/월 자리에는 시작한 달을 넣어 둔다. 날짜가 없으면 예전처럼 연/월로 읽는다.
     */
    const val RANGE_QUERY = "?from={from}&to={to}"
    const val NO_DATE = Long.MIN_VALUE

    /**
     * 카테고리 상세. 보고 있던 기간을 같이 넘긴다.
     *
     * 기간을 통째로 넘기는 대신 연/월 정수로 쪼갠 이유는, 프로세스가 죽었다 살아나도
     * 문자열 파싱 없이 그대로 복원되고 딥링크로도 읽기 쉬운 형태이기 때문이다.
     * month 가 0 이면 그 해 전체다. 실제 달은 1~12 라 겹치지 않는다.
     */
    const val CATEGORY_DETAIL = "category/{categoryId}/{year}/{month}$RANGE_QUERY"

    fun categoryDetail(categoryId: Long, period: LedgerPeriod): String =
        "category/$categoryId/${period.toPathSegments()}"

    /** 미분류는 카테고리 id 가 없으니 수입/지출로 좁힌다. */
    const val UNCATEGORIZED = "uncategorized/{type}/{year}/{month}$RANGE_QUERY"

    fun uncategorized(type: TransactionType, period: LedgerPeriod): String =
        "uncategorized/${type.name}/${period.toPathSegments()}"

    /** 결제수단 상세. 자산은 수입·지출이 다 오가므로 어느 쪽을 볼지도 넘긴다. */
    const val ACCOUNT_DETAIL = "account/{accountId}/{type}/{year}/{month}$RANGE_QUERY"

    fun accountDetail(accountId: Long, type: TransactionType, period: LedgerPeriod): String =
        "account/$accountId/${type.name}/${period.toPathSegments()}"

    private const val WHOLE_YEAR = 0

    private fun LedgerPeriod.toPathSegments(): String = when (this) {
        is LedgerPeriod.Month -> "${yearMonth.year}/${yearMonth.monthValue}"
        is LedgerPeriod.Year -> "$year/$WHOLE_YEAR"
        is LedgerPeriod.Range ->
            "${start.year}/${start.monthValue}?from=${start.toEpochDay()}&to=${end.toEpochDay()}"
    }

    fun periodFrom(year: Int, month: Int, from: Long = NO_DATE, to: Long = NO_DATE): LedgerPeriod = when {
        from != NO_DATE && to != NO_DATE && to >= from ->
            LedgerPeriod.Range(LocalDate.ofEpochDay(from), LocalDate.ofEpochDay(to))
        month == WHOLE_YEAR -> LedgerPeriod.Year(year)
        else -> LedgerPeriod.Month(YearMonth.of(year, month))
    }
}

/** 하단 바에 두는 최상위 화면. 이 화면들에서만 바가 보인다. */
private enum class TopLevel(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HISTORY(Routes.LEDGER, "내역", Icons.AutoMirrored.TwoTone.ReceiptLong),
    STATS(Routes.STATS, "통계", Icons.TwoTone.PieChart),
    ACCOUNTS(Routes.ACCOUNT_MANAGER, "자산", Icons.TwoTone.AccountBalanceWallet),
    MORE(Routes.MORE, "더보기", Icons.TwoTone.GridView),
}

/**
 * 앱 전체 화면 길.
 *
 * 하단 바는 최상위 네 화면에서만 보인다. 입력·상세·관리 화면은 화면 전체를 쓴다.
 * 바깥 Scaffold 는 시스템 바 여백을 잡지 않고 하단 바 높이만 안쪽에 넘긴다.
 * 시스템 바 여백은 안쪽 화면이 각자 잡고, 하단 바가 이미 잡은 만큼은 빼고 잡는다.
 */
@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    // 내역과 통계가 함께 쓴다. 액티비티 범위라 두 화면을 오가도 보던 기간이 이어진다.
    // 가계부를 바꾸면 액티비티를 새로 띄우므로 다른 가계부의 상태가 섞이지 않는다.
    val ledgerViewModel: LedgerViewModel = viewModel(factory = LedgerViewModel.factory(YearMonth.now()))
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentTop = TopLevel.entries.firstOrNull { it.route == currentRoute }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (currentTop != null) {
                NavigationBar {
                    TopLevel.entries.forEach { top ->
                        val selected = top == currentTop
                        // 더보기 메뉴와 같은 두 톤 그림. 고른 탭은 앱 색(하늘색) 동그라미 안에 두고,
                        // 안 고른 탭은 회색으로 둔다. 기본 알약 표시는 색 동그라미가 대신한다.
                        NavigationBarItem(
                            selected = selected,
                            onClick = { if (!selected) navController.navigateToTop(top.route) },
                            icon = {
                                if (selected) {
                                    IconBadge(top.icon, MaterialTheme.colorScheme.primary, size = 36.dp)
                                } else {
                                    Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                        Icon(top.icon, contentDescription = null, modifier = Modifier.size(22.dp))
                                    }
                                }
                            },
                            label = { Text(top.label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Color.Transparent,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        AppNavGraph(
            navController = navController,
            ledgerViewModel = ledgerViewModel,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}

/**
 * 하단 바 탭 사이 이동. 탭마다 보던 자리(스크롤, 열어 둔 상위 자산)를 남겨 두고,
 * 같은 탭을 여러 번 눌러도 뒤로 가기 기록이 쌓이지 않게 한다.
 */
private fun NavHostController.navigateToTop(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun AppNavGraph(
    navController: NavHostController,
    ledgerViewModel: LedgerViewModel,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Routes.LEDGER,
        modifier = modifier,
    ) {
        composable(Routes.LEDGER) {
            LedgerScreen(
                stats = false,
                viewModel = ledgerViewModel,
                onAddTransaction = { navController.navigate(Routes.ENTRY) },
                onOpenCategory = { categoryId, period ->
                    navController.navigate(Routes.categoryDetail(categoryId, period))
                },
                onOpenUncategorized = { type, period ->
                    navController.navigate(Routes.uncategorized(type, period))
                },
                onOpenAccount = { accountId, type, period ->
                    navController.navigate(Routes.accountDetail(accountId, type, period))
                },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                onOpenBudget = { navController.navigate(Routes.BUDGET) },
                onOpenTransaction = { navController.navigate(Routes.entryEdit(it)) },
            )
        }
        composable(Routes.STATS) {
            LedgerScreen(
                stats = true,
                viewModel = ledgerViewModel,
                onAddTransaction = { navController.navigate(Routes.ENTRY) },
                onOpenCategory = { categoryId, period ->
                    navController.navigate(Routes.categoryDetail(categoryId, period))
                },
                onOpenUncategorized = { type, period ->
                    navController.navigate(Routes.uncategorized(type, period))
                },
                onOpenAccount = { accountId, type, period ->
                    navController.navigate(Routes.accountDetail(accountId, type, period))
                },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                onOpenBudget = { navController.navigate(Routes.BUDGET) },
                onOpenTransaction = { navController.navigate(Routes.entryEdit(it)) },
            )
        }
        composable(
            route = Routes.ASSET_DETAIL,
            arguments = listOf(navArgument("accountId") { type = NavType.LongType }),
        ) { backStackEntry ->
            AssetDetailScreen(
                accountId = backStackEntry.arguments?.getLong("accountId") ?: 0L,
                onBack = { navController.popBackStack() },
                onOpenTransaction = { navController.navigate(Routes.entryEdit(it)) },
            )
        }
        composable(Routes.MORE) {
            MoreScreen(
                onManageCategories = { navController.navigate(Routes.CATEGORY_MANAGER) },
                onOpenBudget = { navController.navigate(Routes.BUDGET) },
                onOpenRecurring = { navController.navigate(Routes.RECURRING) },
                onOpenBackup = { navController.navigate(Routes.BACKUP) },
                onManageBooks = { navController.navigate(Routes.LEDGER_BOOKS) },
            )
        }
        composable(Routes.LEDGER_BOOKS) {
            LedgerBookManagerScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.ENTRY_EDIT,
            arguments = listOf(navArgument("transactionId") { type = NavType.LongType }),
        ) { backStackEntry ->
            EntryScreen(
                onClose = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
                editingId = backStackEntry.arguments?.getLong("transactionId"),
                onOpenRecurring = { navController.navigate(Routes.recurringEdit(it)) },
            )
        }
        composable(Routes.CATEGORY_MANAGER) {
            CategoryManagerScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.ACCOUNT_MANAGER) {
            AccountManagerScreen(
                onBack = null,
                onOpenAccount = { id -> navController.navigate(Routes.assetDetail(id)) },
            )
        }
        composable(Routes.BACKUP) {
            BackupScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.BUDGET) {
            BudgetScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onOpenTransaction = { navController.navigate(Routes.entryEdit(it)) },
            )
        }
        composable(Routes.RECURRING) {
            RecurringScreen(
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(Routes.RECURRING_NEW) },
                onOpen = { navController.navigate(Routes.recurringEdit(it)) },
            )
        }
        composable(Routes.RECURRING_NEW) {
            EntryScreen(
                onClose = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
                startRepeating = true,
            )
        }
        composable(
            route = Routes.RECURRING_EDIT,
            arguments = listOf(navArgument("recurringId") { type = NavType.LongType }),
        ) { backStackEntry ->
            EntryScreen(
                onClose = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
                recurringId = backStackEntry.arguments?.getLong("recurringId"),
            )
        }
        composable(Routes.ENTRY) {
            EntryScreen(
                onClose = { navController.popBackStack() },
                // 목록은 Flow 라 저절로 새로 들어온다. 다만 보던 자리에 그대로 있으면 저장됐는지 안 보여서
                // 방금 쓴 날짜로 옮겨 준다.
                onSaved = { date ->
                    date?.let(ledgerViewModel::showSaved)
                    navController.popBackStack()
                },
            )
        }
        composable(
            route = Routes.CATEGORY_DETAIL,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.LongType },
                navArgument("year") { type = NavType.IntType },
                navArgument("month") { type = NavType.IntType },
            ) + rangeArguments,
        ) { backStackEntry ->
            val args = backStackEntry.arguments
            CategoryDetailScreen(
                source = DetailSource.Category(args?.getLong("categoryId") ?: 0L),
                period = args.toPeriod(),
                onBack = { navController.popBackStack() },
                onOpenCategory = { categoryId, period ->
                    navController.navigate(Routes.categoryDetail(categoryId, period))
                },
            )
        }
        composable(
            route = Routes.ACCOUNT_DETAIL,
            arguments = listOf(
                navArgument("accountId") { type = NavType.LongType },
                navArgument("type") { type = NavType.StringType },
                navArgument("year") { type = NavType.IntType },
                navArgument("month") { type = NavType.IntType },
            ) + rangeArguments,
        ) { backStackEntry ->
            val args = backStackEntry.arguments
            CategoryDetailScreen(
                source = DetailSource.Account(
                    id = args?.getLong("accountId") ?: 0L,
                    type = args.toTransactionType(),
                ),
                period = args.toPeriod(),
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = Routes.UNCATEGORIZED,
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("year") { type = NavType.IntType },
                navArgument("month") { type = NavType.IntType },
            ) + rangeArguments,
        ) { backStackEntry ->
            val args = backStackEntry.arguments
            CategoryDetailScreen(
                source = DetailSource.Uncategorized(args.toTransactionType()),
                period = args.toPeriod(),
                onBack = { navController.popBackStack() },
            )
        }
    }
}

private fun Bundle?.toTransactionType(): TransactionType = runCatching {
    TransactionType.valueOf(this?.getString("type").orEmpty())
}.getOrDefault(TransactionType.EXPENSE)

private fun Bundle?.toPeriod(): LedgerPeriod = Routes.periodFrom(
    year = this?.getInt("year") ?: YearMonth.now().year,
    month = this?.getInt("month") ?: YearMonth.now().monthValue,
    from = this?.getLong("from", Routes.NO_DATE) ?: Routes.NO_DATE,
    to = this?.getLong("to", Routes.NO_DATE) ?: Routes.NO_DATE,
)

/** 상세 화면 세 곳이 함께 받는 직접 고른 기간의 양 끝. 연/월로 열면 비어 있다. */
private val rangeArguments = listOf(
    navArgument("from") {
        type = NavType.LongType
        defaultValue = Routes.NO_DATE
    },
    navArgument("to") {
        type = NavType.LongType
        defaultValue = Routes.NO_DATE
    },
)
