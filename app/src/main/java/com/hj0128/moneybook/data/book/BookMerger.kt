package com.hj0128.moneybook.data.book

import com.hj0128.moneybook.data.local.entity.CategoryEntity
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hj0128.moneybook.data.local.AppDatabase
import java.io.File

/**
 * 가계부마다 파일이 따로이던 때의 다른 가계부 파일(ledger-N.db)을 첫 파일로 옮긴다. 앱이 켜질 때 한 번.
 *
 * 자산과 카테고리는 이제 모든 가계부가 한 벌을 같이 쓴다. 그래서 옮길 때
 * - 카테고리는 종류·이름·상위가 같으면 같은 것으로 합친다.
 * - 자산은 이름이 같고 종류도 같으면 같은 것으로 합친다. 설정(시작 잔액 등)은 첫 가계부 것을 그대로 둔다.
 *   이름만 같고 종류가 다르면 "이름(가계부)"로 따로 만든다.
 * - 처음 만들 때 저절로 들어간 기본 자산·카테고리처럼 한 번도 안 쓴 것은 옮기지 않는다.
 * 내역·고정 지출·예산은 그 가계부 표시를 붙여 그대로 옮긴다.
 *
 * 옮긴 파일은 지우지 않고 앱 안쪽 보관 폴더로 옮겨 둔다. 잘못 합쳐졌을 때 되살릴 길이다.
 */
object BookMerger {

    fun mergeAll(context: Context, main: AppDatabase, books: List<LedgerBook>) {
        books.filter { it.id != LedgerBook.FIRST_ID }.forEach { book ->
            val file = context.getDatabasePath(book.fileName)
            if (!file.exists()) return@forEach
            // Room 으로 한 번 열어 최신 버전으로 올린 뒤 읽는다. 오래 안 연 가계부는 옛 버전 그대로다.
            val source = AppDatabase.open(context, book.fileName)
            try {
                source.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
                val target = main.openHelper.writableDatabase
                target.beginTransaction()
                try {
                    if (!alreadyMerged(target, book.id)) copy(source.openHelper.readableDatabase, target, book)
                    target.setTransactionSuccessful()
                } finally {
                    target.endTransaction()
                }
            } finally {
                AppDatabase.close(book.fileName)
            }
            archive(context, file)
        }
    }

    /** 옮기던 중에 앱이 죽어 파일이 남았으면, 다음에 켤 때 두 번 옮기지 않는다. */
    private fun alreadyMerged(db: SupportSQLiteDatabase, bookId: Long): Boolean =
        db.query(
            "SELECT 1 FROM transactions WHERE book_id = ? UNION SELECT 1 FROM recurring WHERE book_id = ? " +
                "UNION SELECT 1 FROM budgets WHERE book_id = ? LIMIT 1",
            arrayOf(bookId, bookId, bookId),
        ).use { it.moveToFirst() }

    private fun copy(src: SupportSQLiteDatabase, dst: SupportSQLiteDatabase, book: LedgerBook) {
        val categoryIds = copyCategories(src, dst)
        val accountIds = copyAccounts(src, dst, book)
        val recurringIds = HashMap<Long, Long>()

        rows(src, "SELECT * FROM recurring ORDER BY id").forEach { row ->
            val oldId = row.getAsLong("id")
            row.remove("id")
            row.remap("category_id", categoryIds)
            row.remap("account_id", accountIds)
            row.remap("to_account_id", accountIds)
            row.put("book_id", book.id)
            recurringIds[oldId] = dst.insert("recurring", SQLiteDatabase.CONFLICT_ABORT, row)
        }

        // 나눈 결제의 묶음 번호는 묶음 첫 줄의 id 다. id 순서로 넣으면 첫 줄이 먼저 들어가 새 번호를 알 수 있다.
        val transactionIds = HashMap<Long, Long>()
        rows(src, "SELECT * FROM transactions ORDER BY id").forEach { row ->
            val oldId = row.getAsLong("id")
            // 묶음 첫 줄은 자기 id 를 묶음 번호로 가진다. 새 id 는 넣은 뒤에야 안다.
            val leadsGroup = row.getAsLong("split_group_id") == oldId
            row.remove("id")
            row.remap("category_id", categoryIds)
            row.remap("account_id", accountIds)
            row.remap("to_account_id", accountIds)
            row.remap("recurring_id", recurringIds)
            if (leadsGroup) row.putNull("split_group_id") else row.remap("split_group_id", transactionIds)
            row.put("book_id", book.id)
            val newId = dst.insert("transactions", SQLiteDatabase.CONFLICT_ABORT, row)
            if (leadsGroup) {
                dst.update(
                    "transactions", SQLiteDatabase.CONFLICT_ABORT,
                    ContentValues().apply { put("split_group_id", newId) }, "id = ?", arrayOf(newId),
                )
            }
            transactionIds[oldId] = newId
        }

        rows(src, "SELECT * FROM budgets").forEach { row ->
            row.remap("category_id", categoryIds)
            row.put("book_id", book.id)
            dst.insert("budgets", SQLiteDatabase.CONFLICT_REPLACE, row)
        }
    }

    /** 옛 id → 새 id. 상위를 먼저 넣어야 하위의 parent_id 를 바꿀 수 있다. */
    private fun copyCategories(src: SupportSQLiteDatabase, dst: SupportSQLiteDatabase): Map<Long, Long> {
        val used = ids(
            src,
            "SELECT category_id FROM transactions UNION SELECT category_id FROM recurring " +
                "UNION SELECT category_id FROM budgets UNION SELECT category_id FROM account_performance_exclusions",
        )
        val raw = rows(src, "SELECT * FROM categories ORDER BY sort_order, id")
        val parentOf = raw.associate { it.getAsLong("id") to it.getAsLong("parent_id") }
        fun depth(id: Long): Int = generateSequence(parentOf[id]) { parentOf[it] }.take(CategoryEntity.MAX_DEPTH).count()
        // 위 단계부터 넣는다. 세 단계라 parent_id 유무만으로는 순서가 안 맞는다.
        val all = raw.sortedBy { depth(it.getAsLong("id")) }
        // 밑 단계를 썼으면 그 위 단계들도 쓴 것이다.
        val usedAncestors = used.flatMap { id -> generateSequence(parentOf[id]) { parentOf[it] }.take(CategoryEntity.MAX_DEPTH).toList() }
        val keep = used + usedAncestors

        val map = HashMap<Long, Long>()
        all.forEach { row ->
            val oldId = row.getAsLong("id")
            val parent = row.getAsLong("parent_id")?.let { map[it] ?: return@forEach }
            val existing = dst.query(
                "SELECT id FROM categories WHERE type = ? AND name = ? AND " +
                    (if (parent == null) "parent_id IS NULL" else "parent_id = $parent"),
                arrayOf(row.getAsString("type"), row.getAsString("name")),
            ).use { if (it.moveToFirst()) it.getLong(0) else null }
            when {
                existing != null -> map[oldId] = existing
                oldId in keep -> {
                    row.remove("id")
                    row.put("parent_id", parent)
                    row.put("sort_order", nextSortOrder(dst, "categories", parent))
                    map[oldId] = dst.insert("categories", SQLiteDatabase.CONFLICT_ABORT, row)
                }
            }
        }
        return map
    }

    private fun copyAccounts(src: SupportSQLiteDatabase, dst: SupportSQLiteDatabase, book: LedgerBook): Map<Long, Long> {
        val used = ids(
            src,
            "SELECT account_id FROM transactions UNION SELECT to_account_id FROM transactions " +
                "UNION SELECT account_id FROM recurring UNION SELECT to_account_id FROM recurring " +
                "UNION SELECT linked_account_id FROM accounts UNION SELECT payment_account_id FROM accounts " +
                "UNION SELECT id FROM accounts WHERE initial_balance != 0",
        )
        val all = rows(src, "SELECT * FROM accounts ORDER BY parent_id IS NOT NULL, sort_order, id")
        val usedParents = all.filter { it.getAsLong("id") in used }.mapNotNull { it.getAsLong("parent_id") }
        val keep = used + usedParents

        val map = HashMap<Long, Long>()
        val inserted = ArrayList<Pair<Long, ContentValues>>()
        all.forEach { row ->
            val oldId = row.getAsLong("id")
            val name = row.getAsString("name")
            val type = row.getAsString("type")
            val existing = dst.query("SELECT id, type FROM accounts WHERE name = ?", arrayOf(name))
                .use { if (it.moveToFirst()) it.getLong(0) to it.getString(1) else null }
            if (existing != null && existing.second == type) {
                map[oldId] = existing.first
                return@forEach
            }
            if (oldId !in keep) return@forEach
            val parent = row.getAsLong("parent_id")?.let { map[it] ?: return@forEach }
            val links = ContentValues(row)
            row.remove("id")
            row.put("parent_id", parent)
            row.putNull("linked_account_id")
            row.putNull("payment_account_id")
            row.put("sort_order", nextSortOrder(dst, "accounts", parent))
            row.put("book_id", book.id)
            if (existing != null) row.put("name", uniqueName(dst, name, book.name))
            val newId = dst.insert("accounts", SQLiteDatabase.CONFLICT_ABORT, row)
            map[oldId] = newId
            inserted += newId to links
        }
        // 연결 계좌·결제 계좌는 가리키는 자산이 다 들어간 뒤에 잇는다.
        inserted.forEach { (newId, old) ->
            val values = ContentValues()
            old.getAsLong("linked_account_id")?.let { map[it] }?.let { values.put("linked_account_id", it) }
            old.getAsLong("payment_account_id")?.let { map[it] }?.let { values.put("payment_account_id", it) }
            if (values.size() > 0) dst.update("accounts", SQLiteDatabase.CONFLICT_ABORT, values, "id = ?", arrayOf(newId))
        }
        rows(src, "SELECT * FROM account_performance_exclusions").forEach { row ->
            val account = map[row.getAsLong("account_id")] ?: return@forEach
            if (inserted.none { it.first == account }) return@forEach
            val category = row.getAsLong("category_id")?.let { categoryIdIn(dst, src, it) } ?: return@forEach
            row.put("account_id", account)
            row.put("category_id", category)
            dst.insert("account_performance_exclusions", SQLiteDatabase.CONFLICT_IGNORE, row)
        }
        return map
    }

    /** 실적 제외 카테고리는 카테고리를 옮긴 뒤라 이름으로 다시 찾는다. */
    private fun categoryIdIn(dst: SupportSQLiteDatabase, src: SupportSQLiteDatabase, oldId: Long): Long? {
        val (type, name, parentName) = src.query(
            "SELECT c.type, c.name, p.name FROM categories AS c LEFT JOIN categories AS p ON p.id = c.parent_id WHERE c.id = ?",
            arrayOf(oldId),
        ).use { if (it.moveToFirst()) Triple(it.getString(0), it.getString(1), it.getStringOrNull(2)) else return null }
        return dst.query(
            "SELECT c.id FROM categories AS c LEFT JOIN categories AS p ON p.id = c.parent_id " +
                "WHERE c.type = ? AND c.name = ? AND " + (if (parentName == null) "p.id IS NULL" else "p.name = ?"),
            listOfNotNull(type, name, parentName).toTypedArray(),
        ).use { if (it.moveToFirst()) it.getLong(0) else null }
    }

    private fun uniqueName(db: SupportSQLiteDatabase, name: String, bookName: String): String {
        var candidate = "$name($bookName)"
        var n = 2
        while (db.query("SELECT 1 FROM accounts WHERE name = ?", arrayOf(candidate)).use { it.moveToFirst() }) {
            candidate = "$name($bookName $n)"
            n++
        }
        return candidate
    }

    private fun nextSortOrder(db: SupportSQLiteDatabase, table: String, parent: Long?): Int =
        db.query(
            "SELECT COALESCE(MAX(sort_order) + 1, 0) FROM $table WHERE " +
                if (parent == null) "parent_id IS NULL" else "parent_id = $parent",
        ).use { it.moveToFirst(); it.getInt(0) }

    private fun ids(db: SupportSQLiteDatabase, sql: String): Set<Long> =
        db.query(sql).use { c -> buildSet { while (c.moveToNext()) if (!c.isNull(0)) add(c.getLong(0)) } }

    private fun rows(db: SupportSQLiteDatabase, sql: String): List<ContentValues> =
        db.query(sql).use { c -> buildList { while (c.moveToNext()) add(c.toValues()) } }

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

    private fun Cursor.getStringOrNull(i: Int): String? = if (isNull(i)) null else getString(i)

    /** 가리키던 옛 id 를 새 id 로. 짝이 없으면(옮기지 않은 것) 비운다. */
    private fun ContentValues.remap(column: String, map: Map<Long, Long>) {
        val old = getAsLong(column) ?: return
        val new = map[old]
        if (new == null) putNull(column) else put(column, new)
    }

    private fun archive(context: Context, file: File) {
        val dir = File(context.noBackupFilesDir, "merged-books").apply { mkdirs() }
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            val part = File(file.path + suffix)
            // 옮기지 못하면 그대로 둔다. 다음에 켤 때 다시 옮기려 하지만 이미 옮긴 가계부라 내용은 건너뛴다.
            if (part.exists()) part.renameTo(File(dir, part.name))
        }
    }
}
