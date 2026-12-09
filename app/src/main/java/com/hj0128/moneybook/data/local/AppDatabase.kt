package com.hj0128.moneybook.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hj0128.moneybook.data.local.dao.AccountDao
import com.hj0128.moneybook.data.local.dao.BudgetDao
import com.hj0128.moneybook.data.local.dao.CategoryDao
import com.hj0128.moneybook.data.local.dao.RecurringDao
import com.hj0128.moneybook.data.local.dao.TransactionDao
import com.hj0128.moneybook.data.local.entity.AccountEntity
import com.hj0128.moneybook.data.local.entity.BudgetEntity
import com.hj0128.moneybook.data.local.entity.CategoryEntity
import com.hj0128.moneybook.data.local.entity.PerformanceExclusionEntity
import com.hj0128.moneybook.data.local.entity.RecurringEntity
import com.hj0128.moneybook.data.local.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        AccountEntity::class,
        RecurringEntity::class,
        BudgetEntity::class,
        PerformanceExclusionEntity::class,
    ],
    version = AppDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun accountDao(): AccountDao
    abstract fun recurringDao(): RecurringDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        const val DB_NAME = "household.db"

        /** 백업을 복원할 때 이보다 새 버전에서 만든 파일은 받지 않는다(내려가는 마이그레이션이 없다). */
        const val VERSION = 25

        /** 가계부 파일마다 하나. 한 파일을 두 번 열면 서로 바뀐 것을 모른다. */
        private val instances = mutableMapOf<String, AppDatabase>()

        /**
         * 가계부 파일 [fileName] 을 연다. 처음 여는 파일이면 기본 카테고리·자산을 넣어 만든다.
         *
         * 가계부를 바꿔도 앞의 것을 닫지 않는다. 화면이 넘어가는 동안 앞 화면이 아직 읽고 있을 수 있다.
         * 파일 몇 개가 열려 있어도 메모리는 얼마 안 든다.
         */
        fun open(context: Context, fileName: String = DB_NAME): AppDatabase = synchronized(instances) {
            instances.getOrPut(fileName) { build(context.applicationContext, fileName) }
        }

        /** 가계부를 지우기 전에 닫는다. 열린 채로 파일을 지우면 남은 연결이 지운 파일에 쓴다. */
        fun close(fileName: String) = synchronized(instances) {
            instances.remove(fileName)?.close()
        }

        private fun build(context: Context, fileName: String): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, fileName)
                .addMigrations(*ALL_MIGRATIONS)
                // 외래키 제약을 실제로 켜준다(Room 은 기본으로 켜지 않는다).
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        DefaultData.seed(db)
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        db.execSQL("PRAGMA foreign_keys = ON")
                    }
                })
                .build()
    }
}

/**
 * v2: 카테고리에 2뎁스(대분류 > 소분류)를 연다.
 *
 * 기존 카테고리는 parent_id 가 null 이라 전부 대분류로 남는다.
 * 쪼갤 카테고리만 나중에 소분류를 붙이면 되므로 데이터를 손댈 필요가 없다.
 *
 * 테이블을 다시 만들지 않고 컬럼만 더한다. categories 를 DROP 하면
 * transactions 가 걸어둔 외래키까지 흔들린다.
 */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE categories ADD COLUMN parent_id INTEGER " +
                "REFERENCES categories(id) ON DELETE SET NULL"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_categories_parent_id ON categories(parent_id)")
    }
}

/**
 * v3: 사용처를 따로 받는다.
 *
 * 지금까지는 "어디서 썼는지"를 메모에 적을 수밖에 없었다. 메모는 자유 서술이라
 * 목록에서 무엇이었는지 알아보기 어렵고, 나중에 사용처로 묶어 보는 것도 못 한다.
 *
 * 기존 내역은 빈 문자열이 된다. 그때는 예전처럼 카테고리 이름이 제목으로 쓰인다.
 */
internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE transactions ADD COLUMN merchant TEXT NOT NULL DEFAULT ''")
    }
}

/**
 * v4: 자산에도 색을 준다.
 *
 * 기본값을 그대로 두면 이미 있던 자산이 전부 같은 색이 되어 선택 화면에서 구분이 안 된다.
 * 종류별로 한 번 칠해 두고, 이후에는 자산마다 따로 고칠 수 있게 한다.
 */
internal val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE accounts ADD COLUMN color_argb INTEGER NOT NULL DEFAULT " +
                DefaultData.ACCOUNT_COLOR_CASH
        )
        db.execSQL(
            "UPDATE accounts SET color_argb = ${DefaultData.ACCOUNT_COLOR_BANK} WHERE type = 'BANK'"
        )
        db.execSQL(
            "UPDATE accounts SET color_argb = ${DefaultData.ACCOUNT_COLOR_CARD} WHERE type = 'CARD'"
        )
    }
}

/**
 * v5: 결제수단에 사용 한도를 둔다(복지포인트 연 100만원 같은 것).
 *
 * 둘 다 null 을 허용하는 컬럼이라 기존 자산은 한도 없음으로 남는다. 데이터를 손댈 필요가 없다.
 */
internal val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE accounts ADD COLUMN limit_amount INTEGER")
        db.execSQL("ALTER TABLE accounts ADD COLUMN limit_period TEXT")
    }
}

/**
 * v6: 한 결제를 여러 줄로 나눠 저장한다(다이소 7,500원 = 생필품 1,500원 + 식비 6,000원).
 *
 * 기존 내역은 null 이라 나누지 않은 결제로 남는다. 인덱스 이름은 Room 이 엔티티에서 만드는 이름과
 * 같아야 스키마 검증을 통과한다.
 */
internal val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE transactions ADD COLUMN split_group_id INTEGER")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_transactions_split_group_id ON transactions(split_group_id)"
        )
    }
}

/**
 * v7: 고정 지출. 매주·매월·매년 정한 날에 내역을 자동으로 넣는다.
 *
 * 새 표 하나와, 자동으로 들어간 내역이 어느 고정 지출에서 왔는지 적을 칸을 더한다.
 * 기존 내역은 null 이라 손으로 넣은 내역으로 남는다. 표 만드는 SQL 은 Room 이 내보낸 스키마와 같아야 한다.
 */
internal val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `recurring` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` INTEGER NOT NULL, " +
                "`type` TEXT NOT NULL, `category_id` INTEGER, `account_id` INTEGER NOT NULL, " +
                "`to_account_id` INTEGER, `merchant` TEXT NOT NULL, `memo` TEXT NOT NULL, " +
                "`repeat_unit` TEXT NOT NULL, `anchor_epoch_day` INTEGER NOT NULL, `next_epoch_day` INTEGER NOT NULL, " +
                "`created_at` INTEGER NOT NULL, " +
                "FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , " +
                "FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`to_account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_category_id` ON `recurring` (`category_id`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_account_id` ON `recurring` (`account_id`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_to_account_id` ON `recurring` (`to_account_id`)")
        db.execSQL(
            "ALTER TABLE transactions ADD COLUMN recurring_id INTEGER " +
                "REFERENCES recurring(id) ON DELETE SET NULL"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_transactions_recurring_id ON transactions(recurring_id)"
        )
    }
}

/**
 * v8: 카테고리 예산. "이 카테고리는 이 달부터 얼마"를 적는 표를 더한다.
 *
 * 새 표라 기존 데이터는 손댈 것이 없다. 표 만드는 SQL 은 Room 이 내보낸 스키마와 같아야 한다.
 */
internal val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(BUDGETS_CREATE_SQL)
    }
}

internal const val BUDGETS_CREATE_SQL = "CREATE TABLE IF NOT EXISTS `budgets` (" +
    "`category_id` INTEGER NOT NULL, `year_month` INTEGER NOT NULL, `amount` INTEGER, " +
    "PRIMARY KEY(`category_id`, `year_month`), " +
    "FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"

/**
 * v9: 자산에 상위/하위(체크카드 > A카드/B카드). 카테고리의 parent_id 와 같은 구조다.
 *
 * null 을 허용하는 칸이라 기존 자산은 모두 상위로 남고, 순서 번호도 그대로 상위 순서가 된다.
 */
internal val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `accounts` ADD COLUMN `parent_id` INTEGER " +
                "REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_parent_id` ON `accounts` (`parent_id`)")
    }
}

/**
 * v10: 카드 실적. 자산에 실적 목표 칸 둘, 실적에서 뺄 카테고리를 적는 표,
 * 내역 하나(와 고정 지출이 넣을 내역)를 실적에서 빼는 칸을 더한다.
 *
 * null 을 허용하는 칸과 새 표라 기존 자산은 실적 없음으로 남는다. 표 만드는 SQL 은 Room 이 내보낸 스키마와 같아야 한다.
 */
internal val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `performance_target` INTEGER")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `performance_period` TEXT")
        db.execSQL(
            "ALTER TABLE `transactions` ADD COLUMN `excluded_from_performance` INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
            "ALTER TABLE `recurring` ADD COLUMN `excluded_from_performance` INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `account_performance_exclusions` (" +
                "`account_id` INTEGER NOT NULL, `category_id` INTEGER NOT NULL, " +
                "PRIMARY KEY(`account_id`, `category_id`), " +
                "FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_account_performance_exclusions_category_id` " +
                "ON `account_performance_exclusions` (`category_id`)"
        )
    }
}

/**
 * v11: 수입 카테고리에 "환불"을 더한다. 표 구조는 그대로다.
 *
 * 처음 깔 때 들어가는 기본 카테고리에 더했지만, 이미 쓰던 사람은 그 목록을 다시 받지 않는다.
 * 같은 이름이 이미 있으면 넣지 않는다(직접 만들어 쓰던 사람). "기타"가 있으면 그 바로 앞에 둔다.
 * "기타"는 늘 맨 끝이어야 고를 때 찾기 쉽다.
 */
internal val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val exists = db.query(
            "SELECT 1 FROM categories WHERE type = 'INCOME' AND name = ?",
            arrayOf<Any>(DefaultData.REFUND_CATEGORY),
        ).use { it.moveToFirst() }
        if (exists) return
        val etcOrder = db.query(
            "SELECT sort_order FROM categories WHERE type = 'INCOME' AND parent_id IS NULL AND name = '기타' LIMIT 1"
        ).use { if (it.moveToFirst()) it.getInt(0) else null }
        val order = if (etcOrder != null) {
            db.execSQL(
                "UPDATE categories SET sort_order = sort_order + 1 " +
                    "WHERE type = 'INCOME' AND parent_id IS NULL AND sort_order >= ?",
                arrayOf<Any>(etcOrder),
            )
            etcOrder
        } else {
            db.query(
                "SELECT IFNULL(MAX(sort_order), -1) + 1 FROM categories WHERE type = 'INCOME' AND parent_id IS NULL"
            ).use { it.moveToFirst(); it.getInt(0) }
        }
        db.execSQL(
            "INSERT INTO categories (name, type, color_argb, sort_order) VALUES (?, 'INCOME', ?, ?)",
            arrayOf<Any>(DefaultData.REFUND_CATEGORY, DefaultData.REFUND_COLOR.toInt(), order),
        )
    }
}

/** v12: 실적 단계. 1단계 위의 단계를 적는 칸 하나를 더한다. 비어 있으면 예전처럼 목표 하나다. */
internal val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `performance_steps` TEXT")
    }
}

/** v13: 카드마다 매월 실적을 세기 시작하는 날. 비어 있으면 예전처럼 1일이다. */
internal val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `performance_start_day` INTEGER")
    }
}

/** v14: 실적 단계마다 받는 혜택. 비어 있으면 혜택을 적지 않은 것이다. */
internal val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `performance_benefits` TEXT")
    }
}

/** 예산마다 매월/매년을 고른다. 지금까지 정한 예산은 모두 한 달 예산이었다. */
internal val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `budgets` ADD COLUMN `period` TEXT NOT NULL DEFAULT 'MONTH'")
    }
}

/** v16: 신용카드 결제일과 이용 기간 시작일. 비어 있으면 결제 예정액을 셈하지 않는다. */
internal val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `billing_day` INTEGER")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `statement_start_day` INTEGER")
    }
}

/** v17: 체크카드의 연결 계좌. 비어 있으면 예전처럼 카드 자체 잔액을 센다. */
internal val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `linked_account_id` INTEGER")
    }
}

/**
 * v18: 자산의 상위/하위 단계를 없앤다. 하위 자산은 상위로 올리고, 순서는 지금 목록 맨 뒤에 붙인다.
 * 칸은 그대로 두고 비우기만 한다. 거래와 잔액은 자산마다 따로라 바뀌지 않는다.
 */
internal val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            UPDATE accounts
            SET sort_order = sort_order + (SELECT COALESCE(MAX(sort_order), -1) + 1 FROM accounts WHERE parent_id IS NULL)
            WHERE parent_id IS NOT NULL
            """
        )
        db.execSQL("UPDATE accounts SET parent_id = NULL WHERE parent_id IS NOT NULL")
    }
}

/** v19: 신용카드 결제 계좌. 비어 있으면 결제할 때 계좌를 고른다. */
internal val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `payment_account_id` INTEGER")
    }
}

/** v20: 실적 기간을 결제 이용 기간과 따로 셀지. 기본은 따른다(0). */
internal val MIGRATION_19_20 = object : Migration(19, 20) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `performance_own_start` INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * v21: 고정 지출 영업일 기준. 그리고 쓰지 않게 된 값을 비운다.
 * 한도는 없앴다(시작 잔액이 곧 쓸 수 있는 돈). 실적은 카드·포인트에만 둔다. 칸은 지우지 않고 비우기만 한다.
 */
internal val MIGRATION_20_21 = object : Migration(20, 21) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `recurring` ADD COLUMN `business_day` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE `accounts` SET `limit_amount` = NULL, `limit_period` = NULL")
        db.execSQL(
            "UPDATE `accounts` SET `performance_target` = NULL, `performance_period` = NULL, `performance_steps` = NULL, " +
                "`performance_benefits` = NULL WHERE `type` IN ('CASH', 'BANK')"
        )
    }
}

/**
 * v22: 가계부를 파일 하나로. 내역·고정 지출·예산에 가계부 칸을 붙인다. 이 파일에 있던 것은 첫 가계부(1) 것이다.
 * 다른 가계부 파일은 앱이 켜질 때 [com.hj0128.moneybook.data.book.BookMerger] 가 이 파일로 옮긴다.
 * 예산은 가계부마다 따로라 키에 가계부가 들어가야 해서 표를 새로 만든다.
 */
internal val MIGRATION_21_22 = object : Migration(21, 22) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `book_id` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_book_id` ON `transactions` (`book_id`)")
        db.execSQL("ALTER TABLE `recurring` ADD COLUMN `book_id` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_book_id` ON `recurring` (`book_id`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `budgets_new` (`category_id` INTEGER NOT NULL, `year_month` INTEGER NOT NULL, " +
                "`amount` INTEGER, `period` TEXT NOT NULL DEFAULT 'MONTH', `book_id` INTEGER NOT NULL DEFAULT 1, " +
                "PRIMARY KEY(`book_id`, `category_id`, `year_month`), FOREIGN KEY(`category_id`) REFERENCES " +
                "`categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "INSERT INTO `budgets_new` (`category_id`, `year_month`, `amount`, `period`, `book_id`) " +
                "SELECT `category_id`, `year_month`, `amount`, `period`, 1 FROM `budgets`"
        )
        db.execSQL("DROP TABLE `budgets`")
        db.execSQL("ALTER TABLE `budgets_new` RENAME TO `budgets`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_category_id` ON `budgets` (`category_id`)")
    }
}

/** v23: 카드 자동 할인. 자산에 할인 규칙, 내역에 깎인 금액. */
internal val MIGRATION_22_23 = object : Migration(22, 23) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `discount_rules` TEXT")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `discount` INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * 23 → 24: 자산마다 만든 가계부를 둔다. 지금까지 있던 자산은 누가 만들었는지 모르니 첫 가계부 것으로 본다.
 * 어느 가계부에서 쓴 자산은 이 값과 상관없이 그 가계부에 보인다.
 */
internal val MIGRATION_23_24 = object : Migration(23, 24) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `book_id` INTEGER NOT NULL DEFAULT 1")
    }
}

/**
 * 24 → 25: 가계부끼리 아무것도 같이 쓰지 않는다. 카테고리에도 가계부 표시를 붙인다.
 * 지금까지의 카테고리는 첫 가계부 것으로 두고, 다른 가계부에 나눠 주는 일은 [com.hj0128.moneybook.data.book.BookSplitter] 가 한다.
 * (가계부 목록은 DB 밖에 있어 여기서는 알 수 없다.)
 */
internal val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `categories` ADD COLUMN `book_id` INTEGER NOT NULL DEFAULT 1")
    }
}

/**
 * 모든 마이그레이션. 앱과 마이그레이션 테스트가 같은 목록을 쓴다.
 * 위의 MIGRATION_* 보다 아래에 두어야 한다. 위에 두면 초기화 순서 때문에 null 이 담긴다.
 */
internal val ALL_MIGRATIONS: Array<Migration> = arrayOf(
    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8,
    MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14,
    MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20,
    MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25,
)
