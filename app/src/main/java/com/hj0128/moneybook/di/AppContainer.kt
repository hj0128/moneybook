package com.hj0128.moneybook.di

import android.content.Context
import com.hj0128.moneybook.data.backup.BackupManager
import com.hj0128.moneybook.data.book.LedgerBook
import com.hj0128.moneybook.data.book.LedgerBookRepository
import com.hj0128.moneybook.data.local.AppDatabase
import com.hj0128.moneybook.data.prefs.SettingsRepository
import com.hj0128.moneybook.data.repository.LedgerRepository
import kotlinx.coroutines.runBlocking
import java.time.YearMonth

/**
 * 수동 DI 컨테이너.
 *
 * 화면 몇 개짜리 앱에 Hilt 를 넣으면 빌드 설정만 복잡해진다.
 * 의존성이 늘어나 손이 아프기 시작할 때 Hilt 로 옮기면 된다(생성 지점이 여기 한 곳뿐이라 옮기기 쉽다).
 *
 * 가계부 데이터([ledgerRepository], [backupManager])는 지금 보는 가계부의 것이다.
 * 가계부를 바꾸면 화면을 처음부터 다시 띄워, 새 화면이 새 가계부로 ViewModel 을 만든다.
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    val settingsRepository: SettingsRepository = SettingsRepository(context)

    val ledgerBooks: LedgerBookRepository = LedgerBookRepository(appContext)

    /**
     * 지금 보는 가계부. 첫 화면을 그리기 전에 알아야 해서 앱을 켤 때 한 번 기다려 읽는다.
     * 몇 줄짜리 설정 파일이라 오래 걸리지 않는다.
     */
    @Volatile
    var currentBookId: Long = runBlocking { ledgerBooks.currentBook().id }
        private set

    private val repositories = mutableMapOf<Long, LedgerRepository>()

    private val database: AppDatabase get() = databaseOf(currentBookId)

    val ledgerRepository: LedgerRepository
        get() = synchronized(repositories) {
            repositories.getOrPut(currentBookId) {
                val db = database
                LedgerRepository(
                    transactionDao = db.transactionDao(),
                    categoryDao = db.categoryDao(),
                    accountDao = db.accountDao(),
                    recurringDao = db.recurringDao(),
                    budgetDao = db.budgetDao(),
                )
            }
        }

    val backupManager: BackupManager
        get() = database.let {
            BackupManager(
                context = appContext,
                database = it,
                transactionDao = it.transactionDao(),
                fileName = LedgerBook.fileNameOf(currentBookId),
            )
        }

    /** 다음에 만드는 화면부터 [book] 을 본다. 이미 떠 있는 화면은 부르는 쪽이 다시 띄운다. */
    suspend fun switchTo(book: LedgerBook) {
        ledgerBooks.setCurrent(book.id)
        currentBookId = book.id
    }

    /** 가계부 고르는 창에 적을 이번 달 지출. 아직 한 번도 안 연 가계부면 여기서 파일이 만들어진다. */
    suspend fun monthExpense(book: LedgerBook, month: YearMonth): Long =
        databaseOf(book.id).transactionDao()
            .expenseBetween(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())

    suspend fun transactionCount(book: LedgerBook): Int = databaseOf(book.id).transactionDao().count()

    /**
     * 가계부를 파일째 지운다. 지금 보는 가계부는 지울 수 없다(화면들이 그 파일을 읽고 있다).
     * 마지막 한 권은 늘 지금 보는 가계부라 저절로 막힌다.
     */
    suspend fun deleteBook(book: LedgerBook) {
        require(book.id != currentBookId) { "지금 보고 있는 가계부는 지울 수 없습니다." }
        synchronized(repositories) { repositories.remove(book.id) }
        AppDatabase.close(book.fileName)
        appContext.deleteDatabase(book.fileName)
        ledgerBooks.remove(book.id)
        settingsRepository.clearLastBackupAt(book.id)
    }

    private fun databaseOf(bookId: Long): AppDatabase = AppDatabase.open(appContext, LedgerBook.fileNameOf(bookId))
}
