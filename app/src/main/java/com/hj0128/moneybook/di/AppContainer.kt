package com.hj0128.moneybook.di

import android.content.Context
import com.hj0128.moneybook.data.backup.BackupManager
import com.hj0128.moneybook.data.book.BookMerger
import com.hj0128.moneybook.data.book.BookSplitter
import com.hj0128.moneybook.data.book.LedgerBook
import com.hj0128.moneybook.data.book.LedgerBookRepository
import com.hj0128.moneybook.data.local.AppDatabase
import com.hj0128.moneybook.data.prefs.AppLockRepository
import com.hj0128.moneybook.data.prefs.SettingsRepository
import com.hj0128.moneybook.data.repository.LedgerRepository
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.time.YearMonth

/**
 * 수동 DI 컨테이너.
 *
 * 화면 몇 개짜리 앱에 Hilt 를 넣으면 빌드 설정만 복잡해진다.
 * 의존성이 늘어나 손이 아프기 시작할 때 Hilt 로 옮기면 된다(생성 지점이 여기 한 곳뿐이라 옮기기 쉽다).
 *
 * 가계부는 모두 한 파일에 있지만 서로 아무것도 같이 쓰지 않는다. 내역·자산·카테고리·예산·고정 지출 모두 가계부 표시로 나눈다.
 * [ledgerRepository] 는 지금 보는 가계부 것이다. 가계부를 바꾸면 화면을 처음부터 다시 띄워,
 * 새 화면이 새 가계부로 ViewModel 을 만든다.
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    val settingsRepository: SettingsRepository = SettingsRepository(context)

    /** 앱 잠금. 가계부와 상관없이 앱 하나에 하나다. */
    val appLock: AppLockRepository = AppLockRepository(appContext)

    val ledgerBooks: LedgerBookRepository = LedgerBookRepository(appContext)

    private val database: AppDatabase = AppDatabase.open(appContext)

    init {
        // 가계부마다 파일이 따로이던 때의 파일이 남아 있으면 이 파일로 합친다. 첫 화면 전에 끝나야 한다.
        // 그다음 예전에 함께 쓰던 자산·카테고리를 가계부마다 나눈다. 나눌 것이 없으면 쿼리 몇 번으로 끝난다.
        runBlocking(Dispatchers.IO) {
            val books = ledgerBooks.books.first()
            BookMerger.mergeAll(appContext, database, books)
            BookSplitter.splitAll(database.openHelper.writableDatabase, books.map { it.id }, ledgerBooks.currentBook().id)
        }
    }

    /**
     * 지금 보는 가계부. 첫 화면을 그리기 전에 알아야 해서 앱을 켤 때 한 번 기다려 읽는다.
     * 몇 줄짜리 설정 파일이라 오래 걸리지 않는다.
     */
    @Volatile
    var currentBookId: Long = runBlocking { ledgerBooks.currentBook().id }
        private set

    private val repositories = mutableMapOf<Long, LedgerRepository>()

    val ledgerRepository: LedgerRepository
        get() = repositoryFor(currentBookId)

    /** [bookId] 가계부의 저장소. 내역 화면에서 다른 가계부에 적거나 옮길 때 쓴다. */
    fun repositoryFor(bookId: Long): LedgerRepository = synchronized(repositories) {
        repositories.getOrPut(bookId) {
            LedgerRepository(
                transactionDao = database.transactionDao(),
                categoryDao = database.categoryDao(),
                accountDao = database.accountDao(),
                recurringDao = database.recurringDao(),
                budgetDao = database.budgetDao(),
                bookId = bookId,
            )
        }
    }

    /** 백업은 앱 전체(모든 가계부), CSV 내보내기는 지금 보는 가계부다. */
    val backupManager: BackupManager
        get() = BackupManager(
            context = appContext,
            database = database,
            transactionDao = database.transactionDao(),
            bookId = currentBookId,
        )

    /** 다음에 만드는 화면부터 [book] 을 본다. 이미 떠 있는 화면은 부르는 쪽이 다시 띄운다. */
    suspend fun switchTo(book: LedgerBook) {
        // 처음 여는 새 가계부라면 보던 가계부의 카테고리를 받고 기본 자산이 생긴다.
        val previous = currentBookId
        withContext(Dispatchers.IO) {
            BookSplitter.splitAll(database.openHelper.writableDatabase, ledgerBooks.books.first().map { it.id }, previous)
        }
        ledgerBooks.setCurrent(book.id)
        currentBookId = book.id
    }

    /** 가계부 고르는 창에 적을 이번 달 지출. */
    suspend fun monthExpense(book: LedgerBook, month: YearMonth): Long =
        database.transactionDao()
            .expenseBetween(book.id, month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())

    suspend fun transactionCount(book: LedgerBook): Int = database.transactionDao().count(book.id)

    /**
     * 가계부를 지운다. 그 가계부의 내역·예산·고정 지출·자산·카테고리가 모두 사라진다.
     * 지금 보는 가계부는 지울 수 없다(화면들이 그 가계부를 보고 있다).
     * 마지막 한 권은 늘 지금 보는 가계부라 저절로 막힌다.
     */
    suspend fun deleteBook(book: LedgerBook) {
        require(book.id != currentBookId) { "지금 보고 있는 가계부는 지울 수 없습니다." }
        synchronized(repositories) { repositories.remove(book.id) }
        database.withTransaction {
            database.transactionDao().deleteBook(book.id)
            database.recurringDao().deleteBook(book.id)
            database.budgetDao().deleteBook(book.id)
            database.accountDao().deleteBook(book.id)
            database.categoryDao().deleteBook(book.id)
        }
        ledgerBooks.remove(book.id)
    }
}
