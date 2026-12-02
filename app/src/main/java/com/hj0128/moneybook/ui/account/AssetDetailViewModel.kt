package com.hj0128.moneybook.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hj0128.moneybook.appContainer
import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountEntry
import com.hj0128.moneybook.data.model.LedgerPeriod
import com.hj0128.moneybook.data.model.TransactionDetail
import com.hj0128.moneybook.data.repository.LedgerRepository
import com.hj0128.moneybook.ui.ledger.DayGroup
import com.hj0128.moneybook.ui.ledger.collapseSplits
import com.hj0128.moneybook.ui.ledger.splitPartsByGroup
import com.hj0128.moneybook.ui.ledger.toDayGroups
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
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
    /** 이 달에 이 자산으로 들어온 돈과 나간 돈. 이체도 방향대로 넣는다. 필터와 상관없이 늘 둘 다다. */
    val incoming: Long = 0L,
    val outgoing: Long = 0L,
    val groups: List<DayGroup> = emptyList(),
    val splitParts: Map<Long, List<TransactionDetail>> = emptyMap(),
    /** 필터 전에 이 달 내역이 하나라도 있는지. "없음"과 "걸러져서 없음"을 구분한다. */
    val hasAny: Boolean = false,
) {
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
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val filter = MutableStateFlow(EntryFilter.ALL)

    val state: StateFlow<AssetDetailUiState> = combine(
        repository.observeAccount(accountId),
        month.flatMapLatest { repository.observeAccountEntries(accountId, LedgerPeriod.Month(it)) },
        month,
        filter,
    ) { account, entries, month, filter ->
        val shown = entries.filter { entry ->
            when (filter) {
                EntryFilter.ALL -> true
                EntryFilter.IN -> entry.incoming
                EntryFilter.OUT -> !entry.incoming
            }
        }.map(AccountEntry::detail)
        AssetDetailUiState(
            account = account,
            month = month,
            filter = filter,
            incoming = entries.filter { it.incoming }.sumOf { it.detail.amount },
            outgoing = entries.filter { !it.incoming }.sumOf { it.detail.amount },
            groups = shown.collapseSplits().toDayGroups(),
            splitParts = shown.splitPartsByGroup(),
            hasAny = entries.isNotEmpty(),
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
            initializer { AssetDetailViewModel(appContainer().ledgerRepository, accountId) }
        }
    }
}
