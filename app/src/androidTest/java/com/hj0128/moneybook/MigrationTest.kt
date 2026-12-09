package com.hj0128.moneybook

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hj0128.moneybook.data.book.BookSplitter
import com.hj0128.moneybook.data.local.ALL_MIGRATIONS
import com.hj0128.moneybook.data.local.AppDatabase
import com.hj0128.moneybook.data.local.DefaultData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 예전 버전 DB 가 지금 버전으로 올라오는지 본다.
 *
 * 앱을 업데이트한 사람만이 아니라, 예전 백업을 복원하는 사람도 이 마이그레이션을 거친다.
 * 스키마가 엔티티와 하나라도 다르면 Room 이 DB 를 열지 못하고, 데이터를 고치는 단계가 틀리면
 * 조용히 잘못된 값이 남는다. 둘 다 내보낸 스키마(app/schemas)로 확인한다.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun 마이그레이션이_버전마다_빠짐없이_있다() {
        val steps = ALL_MIGRATIONS.map { it.startVersion to it.endVersion }
        assertEquals((1 until AppDatabase.VERSION).map { it to it + 1 }, steps)
    }

    @Test
    fun 한_단계씩_올린_스키마가_그_버전의_스키마와_같다() {
        ALL_MIGRATIONS.forEach { migration ->
            val name = "step-${migration.startVersion}.db"
            helper.createDatabase(name, migration.startVersion).close()
            helper.runMigrationsAndValidate(name, migration.endVersion, true, migration).close()
        }
    }

    @Test
    fun v1_데이터가_최신_버전까지_남는다() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL("INSERT INTO categories (id, name, type, color_argb, sort_order) VALUES (1, '식비', 'EXPENSE', 0, 0)")
            db.execSQL("INSERT INTO categories (id, name, type, color_argb, sort_order) VALUES (2, '급여', 'INCOME', 0, 0)")
            db.execSQL("INSERT INTO categories (id, name, type, color_argb, sort_order) VALUES (3, '기타', 'INCOME', 0, 1)")
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, sort_order) VALUES (1, '지갑', 'CASH', 10000, 0)")
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, sort_order) VALUES (2, '통장', 'BANK', 0, 1)")
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, sort_order) VALUES (3, '카드', 'CARD', 0, 2)")
            db.execSQL(
                "INSERT INTO transactions (id, amount, type, category_id, account_id, to_account_id, date_epoch_day, memo, created_at) " +
                    "VALUES (1, 8000, 'EXPENSE', 1, 3, NULL, 20000, '점심', 1)"
            )
        }

        helper.runMigrationsAndValidate(DB, AppDatabase.VERSION, true, *ALL_MIGRATIONS).use { db ->
            // 내역: 예전 칸은 그대로, 새 칸은 기본값.
            db.query(
                "SELECT amount, category_id, account_id, memo, merchant, split_group_id, recurring_id, " +
                    "excluded_from_performance FROM transactions WHERE id = 1"
            ).use {
                assertTrue(it.moveToFirst())
                assertEquals(8000L, it.getLong(0))
                assertEquals(1L, it.getLong(1))
                assertEquals(3L, it.getLong(2))
                assertEquals("점심", it.getString(3))
                assertEquals("", it.getString(4))
                assertTrue(it.isNull(5))
                assertTrue(it.isNull(6))
                assertEquals(0, it.getInt(7))
            }

            // v4: 이미 있던 자산은 종류별 색을 받는다.
            assertEquals(DefaultData.ACCOUNT_COLOR_CASH, db.longOf("SELECT color_argb FROM accounts WHERE id = 1").toInt())
            assertEquals(DefaultData.ACCOUNT_COLOR_BANK, db.longOf("SELECT color_argb FROM accounts WHERE id = 2").toInt())
            assertEquals(DefaultData.ACCOUNT_COLOR_CARD, db.longOf("SELECT color_argb FROM accounts WHERE id = 3").toInt())

            // 한도·상위·실적 칸은 모두 비어 있다(예전처럼 없음).
            db.query(
                "SELECT limit_amount, parent_id, performance_target, performance_steps, " +
                    "performance_start_day, performance_benefits FROM accounts WHERE id = 3"
            ).use {
                assertTrue(it.moveToFirst())
                (0 until it.columnCount).forEach { i -> assertTrue("${it.getColumnName(i)} 이 비어 있지 않다", it.isNull(i)) }
            }

            // v11: "환불"이 "기타" 바로 앞에 들어가고 "기타"는 맨 끝에 남는다.
            assertEquals(
                listOf("급여", DefaultData.REFUND_CATEGORY, "기타"),
                db.strings("SELECT name FROM categories WHERE type = 'INCOME' ORDER BY sort_order"),
            )
        }
    }

    @Test
    fun 환불_카테고리가_이미_있으면_더_넣지_않는다() {
        helper.createDatabase(DB, 10).use { db ->
            db.execSQL(
                "INSERT INTO categories (name, type, color_argb, sort_order) VALUES ('${DefaultData.REFUND_CATEGORY}', 'INCOME', 0, 0)"
            )
        }

        helper.runMigrationsAndValidate(DB, 11, true, *ALL_MIGRATIONS).use { db ->
            assertEquals(
                1L,
                db.longOf("SELECT COUNT(*) FROM categories WHERE name = '${DefaultData.REFUND_CATEGORY}'"),
            )
        }
    }

    @Test
    fun 예전_예산은_매월_예산으로_남는다() {
        helper.createDatabase(DB, 14).use { db ->
            db.execSQL("INSERT INTO categories (id, name, type, color_argb, sort_order) VALUES (1, '식비', 'EXPENSE', 0, 0)")
            db.execSQL("INSERT INTO budgets (category_id, year_month, amount) VALUES (1, 202611, 500000)")
        }

        helper.runMigrationsAndValidate(DB, 15, true, *ALL_MIGRATIONS).use { db ->
            db.query("SELECT amount, period FROM budgets WHERE category_id = 1").use {
                assertTrue(it.moveToFirst())
                assertEquals(500000L, it.getLong(0))
                assertEquals("MONTH", it.getString(1))
            }
        }
    }

    @Test
    fun 예전_카드는_결제일_없이_신용카드로_남는다() {
        helper.createDatabase(DB, 15).use { db ->
            db.execSQL(
                "INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order) " +
                    "VALUES (1, '생활 카드', 'CARD', 0, 0, 0)"
            )
        }

        helper.runMigrationsAndValidate(DB, 16, true, *ALL_MIGRATIONS).use { db ->
            db.query("SELECT type, billing_day, statement_start_day FROM accounts WHERE id = 1").use {
                assertTrue(it.moveToFirst())
                assertEquals("CARD", it.getString(0))
                assertTrue(it.isNull(1))
                assertTrue(it.isNull(2))
            }
        }
    }

    @Test
    fun 예전_자산은_연결_계좌_없이_남는다() {
        helper.createDatabase(DB, 16).use { db ->
            db.execSQL(
                "INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order) " +
                    "VALUES (1, '체크', 'CARD', 0, 0, 0)"
            )
        }

        helper.runMigrationsAndValidate(DB, 17, true, *ALL_MIGRATIONS).use { db ->
            db.query("SELECT linked_account_id FROM accounts WHERE id = 1").use {
                assertTrue(it.moveToFirst())
                assertTrue(it.isNull(0))
            }
        }
    }

    @Test
    fun 하위_자산은_상위로_올라와_목록_뒤에_붙는다() {
        helper.createDatabase(DB, 17).use { db ->
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order) VALUES (1, '통장', 'BANK', 0, 0, 0)")
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order) VALUES (2, '현금', 'CASH', 0, 0, 1)")
            db.execSQL(
                "INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order, parent_id) " +
                    "VALUES (3, '비상금', 'BANK', 0, 0, 0, 1)"
            )
        }

        helper.runMigrationsAndValidate(DB, 18, true, *ALL_MIGRATIONS).use { db ->
            assertEquals(0L, db.longOf("SELECT COUNT(*) FROM accounts WHERE parent_id IS NOT NULL"))
            assertEquals(listOf("통장", "현금", "비상금"), db.strings("SELECT name FROM accounts ORDER BY sort_order, id"))
        }
    }

    @Test
    fun 예전_카드는_결제_계좌_없이_남는다() {
        helper.createDatabase(DB, 18).use { db ->
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order) VALUES (1, '카드', 'CARD', 0, 0, 0)")
        }

        helper.runMigrationsAndValidate(DB, 19, true, *ALL_MIGRATIONS).use { db ->
            db.query("SELECT payment_account_id FROM accounts WHERE id = 1").use {
                assertTrue(it.moveToFirst())
                assertTrue(it.isNull(0))
            }
        }
    }

    @Test
    fun 예전_카드는_실적을_결제_기간에_맞춘다() {
        helper.createDatabase(DB, 19).use { db ->
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order) VALUES (1, '카드', 'CARD', 0, 0, 0)")
        }

        helper.runMigrationsAndValidate(DB, 20, true, *ALL_MIGRATIONS).use { db ->
            assertEquals(0L, db.longOf("SELECT performance_own_start FROM accounts WHERE id = 1"))
        }
    }

    @Test
    fun 한도는_비우고_계좌의_실적도_비우고_카드_실적은_남긴다() {
        helper.createDatabase(DB, 20).use { db ->
            db.execSQL(
                "INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order, limit_amount, limit_period, " +
                    "performance_target, performance_period) VALUES (1, '통장', 'BANK', 0, 0, 0, 100, 'MONTH', 300000, 'MONTH')"
            )
            db.execSQL(
                "INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order, limit_amount, limit_period, " +
                    "performance_target, performance_period) VALUES (2, '카드', 'CARD', 0, 0, 1, 100, 'MONTH', 300000, 'MONTH')"
            )
            db.execSQL(
                "INSERT INTO recurring (id, amount, type, account_id, repeat_unit, anchor_epoch_day, next_epoch_day, created_at) " +
                    "VALUES (1, 1000, 'EXPENSE', 1, 'MONTH', 0, 0, 0)"
            )
        }

        helper.runMigrationsAndValidate(DB, 21, true, *ALL_MIGRATIONS).use { db ->
            assertEquals(0L, db.longOf("SELECT COUNT(*) FROM accounts WHERE limit_amount IS NOT NULL"))
            assertEquals(0L, db.longOf("SELECT COUNT(*) FROM accounts WHERE id = 1 AND performance_target IS NOT NULL"))
            assertEquals(300000L, db.longOf("SELECT performance_target FROM accounts WHERE id = 2"))
            assertEquals(0L, db.longOf("SELECT business_day FROM recurring WHERE id = 1"))
        }
    }

    @Test
    fun 기존_내역과_예산은_첫_가계부_것이_된다() {
        helper.createDatabase(DB, 21).use { db ->
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order) VALUES (1, '현금', 'CASH', 0, 0, 0)")
            db.execSQL("INSERT INTO categories (id, name, type, color_argb, sort_order) VALUES (1, '식비', 'EXPENSE', 0, 0)")
            db.execSQL(
                "INSERT INTO transactions (id, amount, type, category_id, account_id, date_epoch_day, merchant, memo, created_at) " +
                    "VALUES (1, 1000, 'EXPENSE', 1, 1, 0, '', '', 0)"
            )
            db.execSQL(
                "INSERT INTO recurring (id, amount, type, account_id, repeat_unit, anchor_epoch_day, next_epoch_day, created_at) " +
                    "VALUES (1, 1000, 'EXPENSE', 1, 'MONTH', 0, 0, 0)"
            )
            db.execSQL("INSERT INTO budgets (category_id, year_month, amount, period) VALUES (1, 202601, 500000, 'MONTH')")
        }

        helper.runMigrationsAndValidate(DB, 22, true, *ALL_MIGRATIONS).use { db ->
            assertEquals(1L, db.longOf("SELECT book_id FROM transactions WHERE id = 1"))
            assertEquals(1L, db.longOf("SELECT book_id FROM recurring WHERE id = 1"))
            assertEquals(500000L, db.longOf("SELECT amount FROM budgets WHERE book_id = 1 AND category_id = 1"))
        }
    }

    @Test
    fun 예전_내역은_할인이_없다() {
        helper.createDatabase(DB, 22).use { db ->
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order) VALUES (1, '카드', 'CARD', 0, 0, 0)")
            db.execSQL(
                "INSERT INTO transactions (id, amount, type, account_id, date_epoch_day, merchant, memo, created_at) " +
                    "VALUES (1, 1000, 'EXPENSE', 1, 0, '', '', 0)"
            )
        }

        helper.runMigrationsAndValidate(DB, 23, true, *ALL_MIGRATIONS).use { db ->
            assertEquals(0L, db.longOf("SELECT discount FROM transactions WHERE id = 1"))
            assertEquals(1L, db.longOf("SELECT COUNT(*) FROM accounts WHERE discount_rules IS NULL"))
        }
    }

    @Test
    fun 예전_자산은_첫_가계부에서_만든_것이다() {
        helper.createDatabase(DB, 23).use { db ->
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order) VALUES (1, '현금', 'CASH', 0, 0, 0)")
        }

        helper.runMigrationsAndValidate(DB, 24, true, *ALL_MIGRATIONS).use { db ->
            assertEquals(1L, db.longOf("SELECT book_id FROM accounts WHERE id = 1"))
        }
    }

    @Test
    fun 예전_카테고리는_첫_가계부_것이다() {
        helper.createDatabase(DB, 24).use { db ->
            db.execSQL("INSERT INTO categories (id, name, type, color_argb, sort_order) VALUES (1, '식비', 'EXPENSE', 0, 0)")
        }

        helper.runMigrationsAndValidate(DB, 25, true, *ALL_MIGRATIONS).use { db ->
            assertEquals(1L, db.longOf("SELECT book_id FROM categories WHERE id = 1"))
        }
    }

    @Test
    fun 함께_쓰던_자산과_카테고리를_가계부마다_나눈다() {
        helper.createDatabase(DB, 25).use { db ->
            // 첫 가계부의 식비 > 마트, 월급 통장(시작 10만 원), 통장에 연결된 체크카드(마트 10% 할인, 식비 실적 제외)
            db.execSQL("INSERT INTO categories (id, name, type, color_argb, sort_order, book_id) VALUES (1, '식비', 'EXPENSE', 0, 0, 1)")
            db.execSQL("INSERT INTO categories (id, name, type, color_argb, sort_order, parent_id, book_id) VALUES (2, '마트', 'EXPENSE', 0, 0, 1, 1)")
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order, book_id) VALUES (1, '월급 통장', 'BANK', 100000, 0, 0, 1)")
            db.execSQL(
                "INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order, linked_account_id, discount_rules, book_id) " +
                    "VALUES (2, '체크', 'CHECK_CARD', 0, 0, 1, 1, 'PERCENT	10		0	c:2', 1)"
            )
            db.execSQL("INSERT INTO account_performance_exclusions (account_id, category_id) VALUES (2, 1)")
            // 첫 가계부 내역 하나, 둘째 가계부 내역 하나가 모두 같은 체크카드·마트를 썼다.
            listOf(1L to 1L, 2L to 2L).forEach { (id, book) ->
                db.execSQL(
                    "INSERT INTO transactions (id, amount, type, category_id, account_id, date_epoch_day, merchant, memo, created_at, book_id) " +
                        "VALUES ($id, 1000, 'EXPENSE', 2, 2, 0, '', '', 0, $book)"
                )
            }
            db.execSQL("INSERT INTO budgets (category_id, year_month, amount, period, book_id) VALUES (1, 202601, 500000, 'MONTH', 2)")

            BookSplitter.splitAll(db, bookIds = listOf(1L, 2L), sourceBookId = 1L)

            // 첫 가계부는 그대로다.
            assertEquals(2L, db.longOf("SELECT account_id FROM transactions WHERE id = 1"))
            assertEquals(2L, db.longOf("SELECT category_id FROM transactions WHERE id = 1"))
            // 둘째 가계부는 자기 체크카드·마트를 가리킨다. 카드는 자기 통장에 연결되고, 할인·실적 제외도 자기 카테고리를 본다.
            val card = db.longOf("SELECT account_id FROM transactions WHERE id = 2")
            val mart = db.longOf("SELECT category_id FROM transactions WHERE id = 2")
            assertEquals(2L, db.longOf("SELECT book_id FROM accounts WHERE id = $card"))
            assertEquals(2L, db.longOf("SELECT book_id FROM categories WHERE id = $mart"))
            val bank = db.longOf("SELECT linked_account_id FROM accounts WHERE id = $card")
            assertEquals(listOf("월급 통장"), db.strings("SELECT name FROM accounts WHERE id = $bank AND book_id = 2"))
            assertEquals(0L, db.longOf("SELECT initial_balance FROM accounts WHERE id = $bank"))
            assertTrue(db.strings("SELECT discount_rules FROM accounts WHERE id = $card").single().endsWith("c:$mart"))
            val food = db.longOf("SELECT parent_id FROM categories WHERE id = $mart")
            assertEquals(food, db.longOf("SELECT category_id FROM account_performance_exclusions WHERE account_id = $card"))
            assertEquals(food, db.longOf("SELECT category_id FROM budgets WHERE book_id = 2"))

            // 두 번 돌려도 더 만들지 않는다.
            val before = db.longOf("SELECT COUNT(*) FROM accounts") to db.longOf("SELECT COUNT(*) FROM categories")
            BookSplitter.splitAll(db, bookIds = listOf(1L, 2L), sourceBookId = 1L)
            assertEquals(before, db.longOf("SELECT COUNT(*) FROM accounts") to db.longOf("SELECT COUNT(*) FROM categories"))
        }
    }

    @Test
    fun 빈_가계부는_보던_가계부_카테고리와_기본_자산을_받는다() {
        helper.createDatabase(DB, 25).use { db ->
            db.execSQL("INSERT INTO categories (id, name, type, color_argb, sort_order, book_id) VALUES (1, '식비', 'EXPENSE', 0, 0, 1)")
            db.execSQL("INSERT INTO accounts (id, name, type, initial_balance, color_argb, sort_order, book_id) VALUES (1, '현금', 'CASH', 0, 0, 0, 1)")

            BookSplitter.splitAll(db, bookIds = listOf(1L, 3L), sourceBookId = 1L)

            assertEquals(listOf("식비"), db.strings("SELECT name FROM categories WHERE book_id = 3"))
            assertEquals(3L, db.longOf("SELECT COUNT(*) FROM accounts WHERE book_id = 3"))
        }
    }

    private fun SupportSQLiteDatabase.longOf(sql: String): Long =
        query(sql).use { it.moveToFirst(); it.getLong(0) }

    private fun SupportSQLiteDatabase.strings(sql: String): List<String> =
        query(sql).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }

    private companion object {
        const val DB = "migration-test.db"
    }
}
