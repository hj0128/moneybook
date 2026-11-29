package com.hj0128.moneybook

import com.hj0128.moneybook.data.local.entity.BudgetEntity
import com.hj0128.moneybook.data.local.entity.amountsFor
import com.hj0128.moneybook.data.local.entity.budgetsFor
import com.hj0128.moneybook.data.model.Budget
import com.hj0128.moneybook.data.model.BudgetRow
import com.hj0128.moneybook.data.model.BudgetSummary
import com.hj0128.moneybook.data.model.PeriodUnit.MONTH
import com.hj0128.moneybook.data.model.PeriodUnit.YEAR
import com.hj0128.moneybook.data.local.entity.CategoryEntity
import com.hj0128.moneybook.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class BudgetTest {

    private val food = 1L
    private val travel = 2L

    @Test
    fun 그_달에는_마지막으로_정한_금액과_주기가_적용된다() {
        val budgets = listOf(
            BudgetEntity(food, 202601, 450_000),
            BudgetEntity(food, 202607, 550_000),
            BudgetEntity(travel, 202603, 4_000_000, YEAR),
        )
        assertEquals(
            mapOf(food to Budget(550_000, MONTH), travel to Budget(4_000_000, YEAR)),
            budgets.budgetsFor(YearMonth.of(2026, 11)),
        )
        assertEquals(mapOf(food to Budget(450_000, MONTH)), budgets.budgetsFor(YearMonth.of(2026, 2)))
    }

    @Test
    fun 한_달_화면에는_매월_예산만_견준다() {
        val budgets = listOf(
            BudgetEntity(food, 202601, 450_000),
            BudgetEntity(travel, 202601, 4_000_000, YEAR),
        )
        assertEquals(mapOf(food to 450_000L), budgets.amountsFor(YearMonth.of(2026, 5)))
    }

    @Test
    fun 한_해_화면에는_매월_예산을_달마다_더한다() {
        // 1~6월 45만, 7~12월 55만, 그리고 10월부터 없앰 -> 45만×6 + 55만×3
        val budgets = listOf(
            BudgetEntity(food, 202601, 450_000),
            BudgetEntity(food, 202607, 550_000),
            BudgetEntity(food, 202610, null),
        )
        assertEquals(mapOf(food to 450_000L * 6 + 550_000L * 3), budgets.amountsFor(2026))
    }

    @Test
    fun 한_해_화면에는_매년_예산을_그대로_쓴다() {
        val budgets = listOf(BudgetEntity(travel, 202503, 3_000_000, YEAR))
        assertEquals(mapOf(travel to 3_000_000L), budgets.amountsFor(2026))
        assertEquals(emptyMap<Long, Long>(), budgets.amountsFor(2024))
    }

    @Test
    fun 해_중간에_매년으로_바꾸면_매년_금액만_센다() {
        val budgets = listOf(
            BudgetEntity(travel, 202601, 300_000),
            BudgetEntity(travel, 202607, 4_000_000, YEAR),
        )
        assertEquals(mapOf(travel to 4_000_000L), budgets.amountsFor(2026))
        // 다음 해 첫 달에 매월로 돌아가면 그 해는 매월 합계다.
        val back = budgets + BudgetEntity(travel, 202701, 300_000)
        assertEquals(mapOf(travel to 3_600_000L), back.amountsFor(2027))
    }

    @Test
    fun 예산_화면_합계는_매월과_매년을_따로_센다() {
        val summary = BudgetSummary(
            month = YearMonth.of(2026, 11),
            rows = listOf(
                row(food, Budget(500_000, MONTH), monthSpent = 420_000, yearSpent = 4_800_000),
                row(travel, Budget(4_000_000, YEAR), monthSpent = 0, yearSpent = 3_120_000),
                row(3, budget = null, monthSpent = 30_000, yearSpent = 200_000),
            ),
        )
        assertEquals(500_000L, summary.totalBudget)
        assertEquals(450_000L, summary.totalSpent)
        assertTrue(summary.hasYearly)
        assertEquals(4_000_000L, summary.yearBudget)
        assertEquals(3_120_000L, summary.yearSpent)
    }

    @Test
    fun 매년_예산이_없으면_한_해_합계를_그리지_않는다() {
        val summary = BudgetSummary(
            month = YearMonth.of(2026, 11),
            rows = listOf(row(food, Budget(500_000, MONTH), monthSpent = 1, yearSpent = 2)),
        )
        assertFalse(summary.hasYearly)
    }

    @Test
    fun 줄의_쓴_돈은_주기를_따른다() {
        assertEquals(3_120_000L, row(travel, Budget(4_000_000, YEAR), 10, 3_120_000).spent)
        assertEquals(10L, row(food, Budget(500_000, MONTH), 10, 3_120_000).spent)
        assertEquals(10L, row(food, null, 10, 3_120_000).spent)
    }

    private fun row(id: Long, budget: Budget?, monthSpent: Long, yearSpent: Long) = BudgetRow(
        category = CategoryEntity(id = id, name = "c$id", type = TransactionType.EXPENSE, colorArgb = 0, sortOrder = 0),
        budget = budget,
        monthSpent = monthSpent,
        yearSpent = yearSpent,
    )
}
