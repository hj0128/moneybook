package com.hj0128.moneybook.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.hj0128.moneybook.data.model.Budget
import com.hj0128.moneybook.data.model.PeriodUnit
import java.time.YearMonth

/**
 * 카테고리 예산. 대분류 지출 카테고리에만 둔다.
 *
 * 달마다 한 줄씩 미리 만들지 않고 "이 달부터 이 금액"만 적는다. 정하지 않은 달은 그 전에 정한 금액을
 * 이어받는다. 매달 같은 금액을 다시 넣게 하면 아무도 안 쓰고, 그렇다고 금액을 하나만 두면
 * 명절이 낀 달처럼 그 달만 다르게 정할 수가 없다.
 *
 * 주기는 카테고리마다 고른다. 식비처럼 달마다 비슷한 것은 매월, 여행·경조사처럼 몇 달에 한 번
 * 크게 나가는 것은 매년이 맞다. 매년 예산도 "이 달부터"로 적어, 주기를 바꾼 달 앞쪽 기록은 그대로 남는다.
 *
 * 예산은 가계부마다 따로 둔다. 카테고리는 같이 써도 "집" 식비와 "내 용돈" 식비는 다른 돈이다.
 *
 * 소분류 지출은 대분류 예산에 함께 센다. 카테고리별 탭이 소분류를 대분류로 합쳐 보여주니
 * 예산도 같은 덩어리여야 "식비 42만 / 50만"이 탭의 식비 금액과 맞는다.
 */
@Entity(
    tableName = "budgets",
    primaryKeys = ["book_id", "category_id", "year_month"],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            // 카테고리가 없어지면 예산도 뜻이 없다.
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("category_id")],
)
data class BudgetEntity(
    @ColumnInfo(name = "category_id")
    val categoryId: Long,
    /** 이 금액이 시작되는 달. 2026년 11월이면 202611. 정수라 크기 비교가 곧 달 순서다. */
    @ColumnInfo(name = "year_month")
    val yearMonth: Int,
    /** 예산(원). [period] 가 매월이면 한 달, 매년이면 한 해 금액이다. null 이면 이 달부터 예산을 없앤 것이다. */
    val amount: Long?,
    @ColumnInfo(name = "period", defaultValue = "'MONTH'")
    val period: PeriodUnit = PeriodUnit.MONTH,
    @ColumnInfo(name = "book_id", defaultValue = "1")
    val bookId: Long = 1L,
)

fun YearMonth.toKey(): Int = year * 100 + monthValue

/**
 * [month] 에 적용되는 카테고리별 예산. 그 달이나 그 전에 마지막으로 정한 금액과 주기다.
 * 예산을 없앤 카테고리(마지막 값이 null)는 결과에 없다.
 */
fun List<BudgetEntity>.budgetsFor(month: YearMonth): Map<Long, Budget> {
    val key = month.toKey()
    return filter { it.yearMonth <= key }
        .groupBy { it.categoryId }
        .mapNotNull { (categoryId, entries) ->
            val last = entries.maxBy { it.yearMonth }
            last.amount?.let { categoryId to Budget(it, last.period) }
        }
        .toMap()
}

/** 그 달 한 달과 견줄 예산. 매년 예산은 한 달 지출과 견줄 수 없어 뺀다. */
fun List<BudgetEntity>.amountsFor(month: YearMonth): Map<Long, Long> =
    budgetsFor(month).filterValues { it.period == PeriodUnit.MONTH }.mapValues { it.value.amount }

/**
 * 그 해 한 해와 견줄 예산.
 *
 * 12월에 매년 예산이면 그 금액이다. 아니면 매월 예산이 걸린 달들의 금액을 더한다(한 해 내내 50만원이면 600만원).
 * 해 중간에 매월에서 매년으로 바꿨다면 매년 금액만 센다. 둘을 더하면 같은 지출에 예산을 두 번 잡는다.
 */
fun List<BudgetEntity>.amountsFor(year: Int): Map<Long, Long> {
    val monthly = (1..12)
        .flatMap { amountsFor(YearMonth.of(year, it)).entries }
        .groupBy({ it.key }, { it.value })
        .mapValues { it.value.sum() }
    val yearly = budgetsFor(YearMonth.of(year, 12))
        .filterValues { it.period == PeriodUnit.YEAR }
        .mapValues { it.value.amount }
    return monthly + yearly
}
