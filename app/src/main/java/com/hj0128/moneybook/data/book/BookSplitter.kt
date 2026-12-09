package com.hj0128.moneybook.data.book

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hj0128.moneybook.data.local.DefaultData
import com.hj0128.moneybook.data.model.DiscountRule
import com.hj0128.moneybook.data.model.DiscountTarget

/**
 * 가계부끼리 아무것도 같이 쓰지 않게 나눈다. 앱을 켤 때와 가계부를 바꿀 때 부른다.
 *
 * 예전에는 자산과 카테고리를 모든 가계부가 함께 썼다. 그때 적은 내역은 다른 가계부의 자산·카테고리를 가리킨다.
 * - 가계부가 다른 가계부의 카테고리를 쓰고 있으면, 같은 이름·같은 자리(상위)로 자기 가계부에 만들고 그쪽을 가리키게 한다.
 * - 자산도 같다. 같은 이름·종류가 이미 있으면 그것을 쓰고, 없으면 설정째 베껴 만든다. 시작 잔액은 원래 가계부에만 둔다.
 *   그래서 가계부마다 잔액은 그 가계부 내역만으로 맞고, 다 더하면 예전 잔액과 같다.
 * - 카테고리가 하나도 없는 가계부(새로 만들었거나 아직 안 쓴 것)는 [sourceBookId] 의 카테고리를 통째로 받는다.
 * - 자산이 하나도 없는 가계부는 기본 자산을 받는다. 자산 없이는 내역을 적을 수 없다.
 *
 * 나눌 것이 없으면 아무것도 안 바꾼다. 몇 번을 불러도 결과가 같다.
 */
object BookSplitter {

    fun splitAll(db: SupportSQLiteDatabase, bookIds: List<Long>, sourceBookId: Long) {
        if (bookIds.isEmpty()) return
        db.beginTransaction()
        try {
            Session(db).run(bookIds, sourceBookId)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private class Session(private val db: SupportSQLiteDatabase) {

        /** (가계부, 원래 카테고리 id) → 그 가계부의 카테고리 id */
        private val categoryCopies = HashMap<Pair<Long, Long>, Long>()
        private val accountCopies = HashMap<Pair<Long, Long>, Long>()

        fun run(bookIds: List<Long>, sourceBookId: Long) {
            // 지운 가계부나 목록에 없는 가계부 표시(마이그레이션 기본값 1 등)는 첫 가계부 것으로 본다.
            val known = bookIds.joinToString(",")
            val first = bookIds.first()
            db.execSQL("UPDATE categories SET book_id = $first WHERE book_id NOT IN ($known)")
            db.execSQL("UPDATE accounts SET book_id = $first WHERE book_id NOT IN ($known)")

            val source = sourceBookId.takeIf { it in bookIds } ?: first
            bookIds.forEach { book ->
                if (count("SELECT COUNT(*) FROM categories WHERE book_id = $book") == 0) {
                    val from = if (count("SELECT COUNT(*) FROM categories WHERE book_id = $source") > 0) source else first
                    ids("SELECT id FROM categories WHERE book_id = $from").forEach { categoryIn(book, it) }
                }
                splitCategories(book)
                splitAccounts(book)
                if (count("SELECT COUNT(*) FROM accounts WHERE book_id = $book") == 0) {
                    DefaultData.seedAccounts(db, book)
                }
            }
        }

        private fun splitCategories(book: Long) {
            val foreign = "SELECT id FROM categories WHERE book_id != $book"
            listOf("transactions", "recurring", "budgets").forEach { table ->
                ids("SELECT DISTINCT category_id FROM $table WHERE book_id = $book AND category_id IN ($foreign)").forEach { old ->
                    val new = categoryIn(book, old)
                    // 예산은 (가계부, 카테고리, 달)이 열쇠라, 같은 자리에 이미 있으면 덮어쓴다.
                    val verb = if (table == "budgets") "UPDATE OR REPLACE" else "UPDATE"
                    db.execSQL("$verb $table SET category_id = $new WHERE book_id = $book AND category_id = $old")
                }
            }
        }

        private fun splitAccounts(book: Long) {
            val foreign = "SELECT id FROM accounts WHERE book_id != $book"
            listOf("transactions", "recurring").forEach { table ->
                listOf("account_id", "to_account_id").forEach { column ->
                    ids("SELECT DISTINCT $column FROM $table WHERE book_id = $book AND $column IN ($foreign)").forEach { old ->
                        val new = accountIn(book, old)
                        db.execSQL("UPDATE $table SET $column = $new WHERE book_id = $book AND $column = $old")
                    }
                }
            }
            // 이 가계부 자산이 다른 가계부 자산을 상위·연결 계좌·결제 계좌로 가리키거나, 다른 가계부 카테고리에 할인·실적 제외를 걸어 둔 경우.
            ids("SELECT id FROM accounts WHERE book_id = $book").forEach { fixAccountLinks(book, it) }
        }

        /** [book] 에서 [old] 카테고리에 해당하는 것. 없으면 위 단계부터 만든다. */
        fun categoryIn(book: Long, old: Long): Long {
            categoryCopies[book to old]?.let { return it }
            val row = row("SELECT * FROM categories WHERE id = $old") ?: return old
            if (row.getAsLong("book_id") == book) return old
            val parent = row.getAsLong("parent_id")?.let { categoryIn(book, it) }
            val existing = db.query(
                "SELECT id FROM categories WHERE book_id = ? AND type = ? AND name = ? AND " +
                    (if (parent == null) "parent_id IS NULL" else "parent_id = $parent"),
                arrayOf(book, row.getAsString("type"), row.getAsString("name")),
            ).use { if (it.moveToFirst()) it.getLong(0) else null }
            val id = existing ?: run {
                row.remove("id")
                row.put("parent_id", parent)
                row.put("book_id", book)
                db.insert("categories", SQLiteDatabase.CONFLICT_ABORT, row)
            }
            categoryCopies[book to old] = id
            return id
        }

        /** [book] 에서 [old] 자산에 해당하는 것. 같은 이름·종류가 있으면 그것, 없으면 설정째 베낀다. */
        private fun accountIn(book: Long, old: Long): Long {
            accountCopies[book to old]?.let { return it }
            val row = row("SELECT * FROM accounts WHERE id = $old") ?: return old
            if (row.getAsLong("book_id") == book) return old
            val existing = db.query(
                "SELECT id FROM accounts WHERE book_id = ? AND name = ? AND type = ?",
                arrayOf(book, row.getAsString("name"), row.getAsString("type")),
            ).use { if (it.moveToFirst()) it.getLong(0) else null }
            if (existing != null) {
                accountCopies[book to old] = existing
                return existing
            }
            val links = ContentValues(row)
            row.remove("id")
            row.put("book_id", book)
            // 시작 잔액은 원래 가계부에 남긴다. 여기 잔액은 이 가계부 내역만으로 센다.
            row.put("initial_balance", 0L)
            row.putNull("parent_id")
            row.putNull("linked_account_id")
            row.putNull("payment_account_id")
            row.put(
                "sort_order",
                count("SELECT COALESCE(MAX(sort_order) + 1, 0) FROM accounts WHERE book_id = $book AND parent_id IS NULL"),
            )
            val id = db.insert("accounts", SQLiteDatabase.CONFLICT_ABORT, row)
            // 연결을 잇기 전에 적어 둔다. 서로 가리키는 자산이 있어도 끝없이 베끼지 않는다.
            accountCopies[book to old] = id
            val values = ContentValues()
            listOf("parent_id", "linked_account_id", "payment_account_id").forEach { column ->
                links.getAsLong(column)?.let { values.put(column, accountIn(book, it)) }
            }
            if (values.size() > 0) db.update("accounts", SQLiteDatabase.CONFLICT_ABORT, values, "id = ?", arrayOf(id))
            ids("SELECT category_id FROM account_performance_exclusions WHERE account_id = $old").forEach { category ->
                db.execSQL(
                    "INSERT OR IGNORE INTO account_performance_exclusions (account_id, category_id) VALUES ($id, ${categoryIn(book, category)})",
                )
            }
            return id
        }

        private fun fixAccountLinks(book: Long, id: Long) {
            val row = row("SELECT * FROM accounts WHERE id = $id") ?: return
            val values = ContentValues()
            listOf("parent_id", "linked_account_id", "payment_account_id").forEach { column ->
                val target = row.getAsLong(column) ?: return@forEach
                val fixed = accountIn(book, target)
                if (fixed != target) values.put(column, fixed)
            }
            val rules = DiscountRule.decode(row.getAsString("discount_rules"))
            val remapped = rules.map { rule ->
                val target = rule.target
                if (target is DiscountTarget.Category) rule.copy(target = DiscountTarget.Category(categoryIn(book, target.id))) else rule
            }
            if (remapped != rules) values.put("discount_rules", DiscountRule.encode(remapped))
            if (values.size() > 0) db.update("accounts", SQLiteDatabase.CONFLICT_ABORT, values, "id = ?", arrayOf(id))

            val foreign = ids(
                "SELECT e.category_id FROM account_performance_exclusions AS e JOIN categories AS c ON c.id = e.category_id " +
                    "WHERE e.account_id = $id AND c.book_id != $book",
            )
            foreign.forEach { category ->
                db.execSQL(
                    "INSERT OR IGNORE INTO account_performance_exclusions (account_id, category_id) VALUES ($id, ${categoryIn(book, category)})",
                )
                db.execSQL("DELETE FROM account_performance_exclusions WHERE account_id = $id AND category_id = $category")
            }
        }

        private fun count(sql: String): Int = db.query(sql).use { it.moveToFirst(); it.getInt(0) }

        private fun ids(sql: String): List<Long> =
            db.query(sql).use { c -> buildList { while (c.moveToNext()) if (!c.isNull(0)) add(c.getLong(0)) } }

        private fun row(sql: String): ContentValues? = db.query(sql).use { c -> if (c.moveToFirst()) c.toValues() else null }

        private fun Cursor.toValues(): ContentValues = ContentValues().also { values ->
            for (i in 0 until columnCount) {
                val name = getColumnName(i)
                when (getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> values.putNull(name)
                    Cursor.FIELD_TYPE_INTEGER -> values.put(name, getLong(i))
                    Cursor.FIELD_TYPE_FLOAT -> values.put(name, getDouble(i))
                    Cursor.FIELD_TYPE_BLOB -> values.put(name, getBlob(i))
                    else -> values.put(name, getString(i))
                }
            }
        }
    }
}
