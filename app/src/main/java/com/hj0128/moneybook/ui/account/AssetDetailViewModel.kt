package com.hj0128.moneybook.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hj0128.moneybook.appContainer
import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountEntry
import com.hj0128.moneybook.data.model.BillingCycle
import com.hj0128.moneybook.data.model.LedgerPeriod
import com.hj0128.moneybook.data.model.TransactionDetail
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.data.repository.BillingStatement
import com.hj0128.moneybook.data.repository.LedgerRepository
import com.hj0128.moneybook.ui.ledger.DayGroup
import com.hj0128.moneybook.ui.ledger.collapseSplits
import com.hj0128.moneybook.ui.ledger.splitPartsByGroup
import com.hj0128.moneybook.ui.ledger.toDayGroups
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

/** 자산 상세 목록에서 무엇만 볼지. */
enum class EntryFilter(val label: String) {
    ALL("전체"),
    IN("들어옴"),
    OUT("나감"),
}

data class AssetDetailUiState(
    val account: AccountBalance? = null,
    val month: YearMonth = YearMonth.now(),
    val filter: EntryFilter = EntryFilter.ALL,
    /**
     * 이 달에 이 자산으로 들어온 돈과 나간 돈. 이체도 방향대로 넣는다. 필터와 상관없이 늘 둘 다다.
     * 신용카드는 들어오는 돈이 없다. [incoming] 은 갚은 돈(카드값 이체), [outgoing] 은 사용(쓴 돈 - 환불)이다.
     */
    val incoming: Long = 0L,
    val outgoing: Long = 0L,
    val credit: Boolean = false,
    val groups: List<DayGroup> = emptyList(),
    val splitParts: Map<Long, List<TransactionDetail>> = emptyMap(),
    /** 필터 전에 이 달 내역이 하나라도 있는지. "없음"과 "걸러져서 없음"을 구분한다. */
    val hasAny: Boolean = false,
    /** 결제일을 적은 신용카드면 이 달에 있는 결제의 명세(결제 금액·사용분·납입금). */
    val statement: BillingStatement? = null,
) {
    val billing: BillingCycle? get() = statement?.cycle
    val billingAmount: Long get() = statement?.amount ?: 0L

    /** 이번 달을 보는지. 한도·실적처럼 "지금" 상태는 이번 달을 볼 때만 보여준다. */
    val isCurrentMonth: Boolean get() = month == YearMonth.now()

    fun partsOf(item: TransactionDetail): List<TransactionDetail> =
        item.splitGroupId?.let { splitParts[it] }.orEmpty()
}

/**
 * 자산 상세. 자산 탭에서 자산을 누르면 온다.
 *
 * 통계의 결제수단 상세(그 결제수단으로 쓴 돈)와 달리, 이 자산에 돈이 어떻게 들고 났는지를 본다.
 * 그래서 수입·지출·이체를 모두 보여주고, 맨 위에는 지금 잔액을 둔다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AssetDetailViewModel(
    repository: LedgerRepository,
    private val accountId: Long,
    /** 자산 탭에서 "이 가계부"로 골랐는지. 그러면 내역도 이 가계부에 적은 것만. 잔액·카드값은 늘 전체다. */
    thisBookOnly: Flow<Boolean>,
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val filter = MutableStateFlow(EntryFilter.ALL)

    private val account = repository.observeAccount(accountId)

    /** 보고 있는 달에 있는 결제. 9월을 보면 9월에 낸 결제다(늘 다음 결제를 보여주면 지난 달에도 12월 결제가 보인다). */
    private val period = combine(account, month) { account, month ->
        val day = account?.billingDay?.takeIf { account.type.isCredit }
        day?.let { BillingCycle.dueIn(it, account.statementStartDay, month) }
    }.distinctUntilChanged()

    private val cycle = period.map { it?.cycle }.distinctUntilChanged()

    private val billing = period.flatMapLatest { period ->
        if (period == null) flowOf(null) else repository.observeStatement(accountId, period)
    }

    val state: StateFlow<AssetDetailUiState> = combine(
        account,
        // 결제일 있는 신용카드는 그 결제의 이용 기간(11월 5일 ~ 12월 4일) 내역만. 나머지는 달력의 한 달.
        combine(month, cycle, thisBookOnly) { month, cycle, only ->
            (cycle?.let { LedgerPeriod.Range(it.start, it.end) } ?: LedgerPeriod.Month(month)) to only
        }.distinctUntilChanged().flatMapLatest { (period, only) ->
            repository.observeAccountEntries(accountId, period, only)
        },
        month,
        filter,
        billing,
    ) { account, entries, month, filter, billing ->
        val credit = account?.type?.isCredit == true
        // 신용카드에서 "들어온" 것은 카드값을 갚은 이체뿐이다. 환불은 쓴 돈을 줄이는 쪽(사용)에 넣는다.
        fun AccountEntry.isIn(): Boolean =
            if (credit) incoming && detail.type == TransactionType.TRANSFER else incoming
        val shown = entries.filter { entry ->
            when (filter) {
                EntryFilter.ALL -> true
                EntryFilter.IN -> entry.isIn()
                EntryFilter.OUT -> !entry.isIn()
            }
        }.map(AccountEntry::detail)
        AssetDetailUiState(
            account = account,
            month = month,
            filter = filter,
            incoming = entries.filter { it.isIn() }.sumOf { it.detail.amount },
            outgoing = entries.filter { !it.isIn() }.sumOf { if (it.incoming) -it.detail.amount else it.detail.amount },
            credit = credit,
            groups = shown.collapseSplits().toDayGroups(),
            splitParts = shown.splitPartsByGroup(),
            hasAny = entries.isNotEmpty(),
            statement = billing,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssetDetailUiState())

    fun showPrevious() {
        month.value = month.value.minusMonths(1)
    }

    fun showNext() {
        month.value = month.value.plusMonths(1)
    }

    fun selectFilter(value: EntryFilter) {
        filter.value = value
    }

    companion object {
        fun factory(accountId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                AssetDetailViewModel(
                    repository = container.ledgerRepository,
                    accountId = accountId,
                    thisBookOnly = combine(
                        container.settingsRepository.assetsThisBookOnly,
                        container.ledgerBooks.books,
                    ) { on, books -> on && books.size > 1 },
                )
            }
        }
    }
}
