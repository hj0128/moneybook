package com.hj0128.moneybook.ui.book

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hj0128.moneybook.appContainer
import com.hj0128.moneybook.data.book.LedgerBook
import com.hj0128.moneybook.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

/** 가계부를 지우기 전에 묻는 내용. 지금 보는 가계부면 지울 수 없다고만 알린다. */
sealed interface BookDeleteTarget {
    val book: LedgerBook

    data class Current(override val book: LedgerBook) : BookDeleteTarget

    data class Other(override val book: LedgerBook, val transactionCount: Int) : BookDeleteTarget
}

/** 가계부 고르기·만들기·고치기·지우기. 고르는 창과 가계부 관리 화면이 함께 쓴다. */
class LedgerBookViewModel(private val container: AppContainer) : ViewModel() {

    val books: StateFlow<List<LedgerBook>> = container.ledgerBooks.books.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    /** 이 화면이 떠 있는 동안에는 바뀌지 않는다. 가계부를 바꾸면 화면을 새로 띄운다. */
    val currentBookId: Long get() = container.currentBookId

    private val _monthExpenses = MutableStateFlow<Map<Long, Long>>(emptyMap())

    /** 가계부별 이번 달 지출. 고르는 창을 열 때 [loadMonthExpenses] 로 채운다. */
    val monthExpenses: StateFlow<Map<Long, Long>> = _monthExpenses.asStateFlow()

    private val _reorderDraft = MutableStateFlow<List<LedgerBook>?>(null)
    val reorderDraft: StateFlow<List<LedgerBook>?> = _reorderDraft.asStateFlow()

    private val _deleteTarget = MutableStateFlow<BookDeleteTarget?>(null)
    val deleteTarget: StateFlow<BookDeleteTarget?> = _deleteTarget.asStateFlow()

    /**
     * 열 때마다 다시 센다. 다른 가계부의 내역은 이 화면에서 바뀌지 않지만, 지금 가계부는
     * 창을 닫았다 여는 사이에 내역을 적었을 수 있다.
     */
    fun loadMonthExpenses() {
        viewModelScope.launch {
            val month = YearMonth.now()
            _monthExpenses.value = container.ledgerBooks.books.first()
                .associate { it.id to container.monthExpense(it, month) }
        }
    }

    suspend fun switchTo(book: LedgerBook) = container.switchTo(book)

    suspend fun create(name: String, colorArgb: Int): Result<LedgerBook> =
        container.ledgerBooks.add(name, colorArgb)

    suspend fun update(book: LedgerBook, name: String, colorArgb: Int): Result<Unit> =
        container.ledgerBooks.update(book.id, name, colorArgb)

    fun startDelete(book: LedgerBook) {
        viewModelScope.launch {
            _deleteTarget.value = if (book.id == currentBookId) {
                BookDeleteTarget.Current(book)
            } else {
                BookDeleteTarget.Other(book, container.transactionCount(book))
            }
        }
    }

    fun cancelDelete() {
        _deleteTarget.value = null
    }

    fun confirmDelete() {
        val target = _deleteTarget.value as? BookDeleteTarget.Other ?: return
        _deleteTarget.value = null
        viewModelScope.launch { container.deleteBook(target.book) }
    }

    fun startReorder() {
        _reorderDraft.value = books.value
    }

    fun moveInDraft(from: Int, to: Int) {
        val draft = _reorderDraft.value ?: return
        if (from !in draft.indices || to !in draft.indices) return
        _reorderDraft.value = draft.toMutableList().apply { add(to, removeAt(from)) }
    }

    /** 손을 뗐을 때 저장. 모드는 그대로 두어 이어서 다른 줄도 옮길 수 있다. */
    fun commitOrder() {
        val draft = _reorderDraft.value ?: return
        viewModelScope.launch { container.ledgerBooks.reorder(draft.map { it.id }) }
    }

    fun stopReorder() {
        _reorderDraft.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { LedgerBookViewModel(appContainer()) }
        }
    }
}
