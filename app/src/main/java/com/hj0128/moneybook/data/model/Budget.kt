package com.hj0128.moneybook.data.model

import com.hj0128.moneybook.data.local.entity.CategoryEntity
import java.time.YearMonth

/** 예산 금액과 주기. 매월이면 한 달, 매년이면 한 해 금액이다. */
data class Budget(val amount: Long, val period: PeriodUnit)

/**
 * 예산 화면의 한 줄. 대분류 지출 카테고리 하나와 그 달에 적용되는 예산, 쓴 돈(소분류 포함).
 *
 * 쓴 돈은 그 달 것과 그 해 1월부터 그 달 말까지 것을 함께 둔다. 예산을 고치는 창에서
 * 주기를 바꿔 보면 바로 그 주기로 쓴 돈을 보여 줘야 해서다.
 */
data class BudgetRow(
    val category: CategoryEntity,
    /** 그 달에 적용되는 예산. 정하지 않았으면 null. */
    val budget: Budget?,
    val monthSpent: Long,
    val yearSpent: Long,
) {
    /** 예산이 없으면 매월로 본다. 예산 없는 줄은 그 달 화면에 0원 예산으로 그린다. */
    val period: PeriodUnit get() = budget?.period ?: PeriodUnit.MONTH

    val amount: Long? get() = budget?.amount

    fun spentIn(period: PeriodUnit): Long = if (period == PeriodUnit.YEAR) yearSpent else monthSpent

    val spent: Long get() = spentIn(period)
}

/**
 * 한 달 예산 전체. 예산이 없는 카테고리는 예산 0원으로 친다.
 *
 * 줄마다 0원 예산으로 보여주니 합계도 같은 셈이어야 줄을 더한 값과 맞는다.
 * 예산 없는 곳에 쓴 돈은 그만큼 초과로 잡힌다.
 */
data class BudgetSummary(
    val month: YearMonth,
    val rows: List<BudgetRow>,
) {
    private val monthRows: List<BudgetRow> get() = rows.filter { it.period == PeriodUnit.MONTH }

    private val yearRows: List<BudgetRow> get() = rows.filter { it.period == PeriodUnit.YEAR }

    /** 한 달 예산 합계. 매년 예산은 한 달과 견줄 수 없어 따로 센다. */
    val totalBudget: Long get() = monthRows.sumOf { it.amount ?: 0L }

    val totalSpent: Long get() = monthRows.sumOf { it.monthSpent }

    /** 매년 예산을 정한 카테고리가 있는지. 없으면 한 해 합계를 그리지 않는다. */
    val hasYearly: Boolean get() = yearRows.isNotEmpty()

    val yearBudget: Long get() = yearRows.sumOf { it.amount ?: 0L }

    val yearSpent: Long get() = yearRows.sumOf { it.yearSpent }
}
