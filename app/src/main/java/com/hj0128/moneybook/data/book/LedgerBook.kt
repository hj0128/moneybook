package com.hj0128.moneybook.data.book

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hj0128.moneybook.data.local.AppDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * 가계부 한 권. "집"과 "내 용돈"처럼 따로 적고 싶은 돈마다 한 권씩 둔다.
 *
 * 모든 가계부가 DB 파일 하나를 같이 쓴다. 자산과 카테고리는 한 벌이고(통장은 하나다),
 * 내역·예산·고정 지출에만 가계부 표시(book_id)가 붙는다. 잔액은 가계부를 가리지 않고 센다.
 *
 * 예전에는 가계부마다 파일이 따로였다. 그 파일들은 [BookMerger] 가 첫 파일로 합친다.
 */
data class LedgerBook(
    val id: Long,
    val name: String,
    val colorArgb: Int,
) {
    val fileName: String get() = fileNameOf(id)

    companion object {
        const val FIRST_ID = 1L
        const val MAX_NAME_LENGTH = 20

        /** 예전에 가계부마다 따로 쓰던 파일 이름. 합칠 때 찾는 데만 쓴다. */
        fun fileNameOf(id: Long): String = if (id == FIRST_ID) AppDatabase.DB_NAME else "ledger-$id.db"
    }
}

private val Context.bookStore: DataStore<Preferences> by preferencesDataStore(name = "ledger_books")

/**
 * 가계부 목록과 지금 보는 가계부.
 *
 * 목록은 가계부 DB 밖에 둔다. 가계부를 고르기 전에 읽어야 하고, 고르는 창에서 다른 가계부 이름을
 * 보여 주려고 그 파일들을 다 열 수는 없다. 몇 줄짜리라 DataStore 한 칸에 줄마다 한 권씩 적는다.
 */
class LedgerBookRepository(context: Context) {

    private val store = context.applicationContext.bookStore

    /** 적은 순서 그대로. 가계부 관리에서 순서를 바꾼다. */
    val books: Flow<List<LedgerBook>> = store.data.map { decode(it[KEY_BOOKS]) }

    /** 앱을 켤 때 한 번. 지운 가계부를 가리키고 있으면 첫 권으로 돌아간다. */
    suspend fun currentBook(): LedgerBook {
        val preferences = store.data.first()
        val books = decode(preferences[KEY_BOOKS])
        val id = preferences[KEY_CURRENT] ?: LedgerBook.FIRST_ID
        return books.firstOrNull { it.id == id } ?: books.first()
    }

    suspend fun setCurrent(id: Long) {
        store.edit { it[KEY_CURRENT] = id }
    }

    /** 새 가계부. id 는 지운 것을 다시 쓰지 않는다. 지운 파일이 남아 있었다면 옛 내역이 새 가계부에 보인다. */
    suspend fun add(name: String, colorArgb: Int): Result<LedgerBook> {
        var created: LedgerBook? = null
        var error: Throwable? = null
        store.edit { preferences ->
            val books = decode(preferences[KEY_BOOKS])
            val trimmed = clean(name)
            error = validate(trimmed, books, exceptId = null)
            if (error != null) return@edit
            val id = maxOf(preferences[KEY_NEXT_ID] ?: 0L, books.maxOf { it.id } + 1)
            val book = LedgerBook(id, trimmed, colorArgb)
            preferences[KEY_BOOKS] = encode(books + book)
            preferences[KEY_NEXT_ID] = id + 1
            created = book
        }
        return error?.let { Result.failure(it) } ?: Result.success(created!!)
    }

    suspend fun update(id: Long, name: String, colorArgb: Int): Result<Unit> {
        var error: Throwable? = null
        store.edit { preferences ->
            val books = decode(preferences[KEY_BOOKS])
            val trimmed = clean(name)
            error = validate(trimmed, books, exceptId = id)
            if (error != null) return@edit
            preferences[KEY_BOOKS] = encode(books.map { if (it.id == id) it.copy(name = trimmed, colorArgb = colorArgb) else it })
        }
        return error?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    /** 목록에서만 뺀다. 파일은 [com.hj0128.moneybook.di.AppContainer.deleteBook] 이 지운다. */
    suspend fun remove(id: Long) {
        store.edit { preferences ->
            val books = decode(preferences[KEY_BOOKS])
            if (books.size > 1) preferences[KEY_BOOKS] = encode(books.filterNot { it.id == id })
        }
    }

    suspend fun reorder(ids: List<Long>) {
        store.edit { preferences ->
            val books = decode(preferences[KEY_BOOKS]).associateBy { it.id }
            val ordered = ids.mapNotNull { books[it] }
            // 순서를 고르는 사이 가계부가 늘거나 줄었으면 빠진 것을 뒤에 붙인다. 목록에서 사라지면 안 된다.
            preferences[KEY_BOOKS] = encode(ordered + books.values.filterNot { it.id in ids })
        }
    }

    private fun clean(name: String): String =
        name.replace('\t', ' ').replace('\n', ' ').trim().take(LedgerBook.MAX_NAME_LENGTH)

    private fun validate(name: String, books: List<LedgerBook>, exceptId: Long?): Throwable? = when {
        name.isEmpty() -> IllegalArgumentException("이름을 입력해 주세요.")
        books.any { it.id != exceptId && it.name == name } -> IllegalArgumentException("같은 이름이 이미 있습니다.")
        else -> null
    }

    private companion object {
        val KEY_BOOKS = stringPreferencesKey("books")
        val KEY_CURRENT = longPreferencesKey("current_book_id")
        val KEY_NEXT_ID = longPreferencesKey("next_book_id")

        /** 여러 권을 쓰기 전부터 쓰던 가계부. 목록이 비어 있으면 이 한 권이다. */
        val DEFAULT_BOOK = LedgerBook(LedgerBook.FIRST_ID, "가계부", 0xFF26A69A.toInt())

        /** 한 줄에 한 권: "id\t색\t이름". 이름에서 탭과 줄바꿈은 [clean] 이 미리 뺀다. */
        fun encode(books: List<LedgerBook>): String =
            books.joinToString("\n") { "${it.id}\t${it.colorArgb}\t${it.name}" }

        fun decode(text: String?): List<LedgerBook> {
            val books = text.orEmpty().lines().mapNotNull { line ->
                val parts = line.split('\t', limit = 3)
                if (parts.size != 3) return@mapNotNull null
                val id = parts[0].toLongOrNull() ?: return@mapNotNull null
                val color = parts[1].toIntOrNull() ?: return@mapNotNull null
                LedgerBook(id, parts[2], color)
            }
            return books.ifEmpty { listOf(DEFAULT_BOOK) }
        }
    }
}
