package com.hj0128.moneybook

import com.hj0128.moneybook.data.local.entity.CategoryEntity
import com.hj0128.moneybook.data.model.Budget
import com.hj0128.moneybook.data.model.CategoryTree
import com.hj0128.moneybook.data.model.PeriodUnit.MONTH
import com.hj0128.moneybook.data.model.PeriodUnit.YEAR
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.data.model.budgetRows
import com.hj0128.moneybook.data.model.toNodes
import com.hj0128.moneybook.ui.category.CategoryManagerViewModel
import com.hj0128.moneybook.ui.entry.findSelected
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 생활비 > 식비 > 마트/밥, 생활비 > 교통비, 경조사비. */
class CategoryLevelsTest {

    private fun c(id: Long, name: String, parentId: Long? = null) = CategoryEntity(
        id = id, name = name, type = TransactionType.EXPENSE, colorArgb = 0, sortOrder = id.toInt(), parentId = parentId,
    )

    private val living = 1L
    private val gift = 2L
    private val food = 10L
    private val transport = 11L
    private val mart = 100L
    private val meal = 101L

    private val all = listOf(
        c(living, "생활비"), c(gift, "경조사비"),
        c(food, "식비", living), c(transport, "교통비", living),
        c(mart, "마트", food), c(meal, "밥", food),
    )

    @Test
    fun `세 단계로 묶이고 맨 아래만 고른다`() {
        val nodes = all.toNodes()
        assertEquals(listOf("생활비", "경조사비"), nodes.map { it.category.name })
        assertEquals(listOf("마트", "밥"), nodes[0].childrenOf(food).map { it.name })
        assertEquals(listOf("마트", "밥", "교통비"), nodes[0].selectable.map { it.name })
        assertEquals(listOf("경조사비"), nodes[1].selectable.map { it.name })
        assertEquals("생활비 › 식비", nodes[0].pathAbove(all.first { it.id == mart }))
    }

    @Test
    fun `세 번째 단계를 고르면 바로 위 이름을 같이 쓴다`() {
        val selected = all.toNodes().findSelected(mart)!!
        assertEquals("마트", selected.category.name)
        assertEquals("식비", selected.parentName)
    }

    @Test
    fun `쓴 돈은 밑 단계까지 더한다`() {
        val spent = CategoryTree(all).sumUp(mapOf(mart to 100L, meal to 50L, transport to 30L, food to 5L))
        assertEquals(155L, spent[food])
        assertEquals(185L, spent[living])
        assertEquals(0L, spent[gift])
    }

    @Test
    fun `위에 직접 안 정하면 밑 예산의 합이다`() {
        val rows = budgetRows(
            all,
            mapOf(mart to Budget(300, MONTH), meal to Budget(200, MONTH), transport to Budget(100, MONTH)),
            emptyMap(), emptyMap(),
        ).associateBy { it.category.id }
        assertEquals(500L, rows[food]!!.amount)
        assertTrue(rows[food]!!.derived)
        assertEquals(600L, rows[living]!!.amount)
        assertNull(rows[gift]!!.budget)
    }

    @Test
    fun `위에 직접 정하면 그게 예산이고 밑은 나눈 몫이다`() {
        val rows = budgetRows(
            all,
            mapOf(living to Budget(1_000, MONTH), food to Budget(500, MONTH), transport to Budget(200, MONTH), mart to Budget(600, MONTH)),
            emptyMap(), emptyMap(),
        ).associateBy { it.category.id }
        assertEquals(1_000L, rows[living]!!.amount)
        assertFalse(rows[living]!!.derived)
        assertEquals(300L, rows[living]!!.unallocated)
        // 식비 500 인데 마트에 600 을 나눠 줬다.
        assertEquals(-100L, rows[food]!!.unallocated)
    }

    @Test
    fun `예산 합계는 맨 위 줄만 더한다`() {
        val rows = budgetRows(
            all,
            mapOf(living to Budget(1_000, MONTH), food to Budget(500, MONTH), gift to Budget(1_200, YEAR)),
            mapOf(mart to 40L), mapOf(mart to 400L),
        )
        val summary = com.hj0128.moneybook.data.model.BudgetSummary(java.time.YearMonth.of(2026, 12), rows)
        assertEquals(1_000L, summary.totalBudget)
        assertEquals(40L, summary.totalSpent)
        assertEquals(1_200L, summary.yearBudget)
    }

    @Test
    fun `다른 주기로 직접 정한 곳은 밑에서 끌어올리지 않는다`() {
        val tree = CategoryTree(all)
        val yearly = tree.rollUp(mapOf(mart to 1_200L), blocked = setOf(mart, living))
        assertEquals(1_200L, yearly[food])
        assertNull(yearly[living])
    }

    @Test
    fun `삭제할 때 옮길 곳은 붙여도 세 단계를 넘지 않는 곳만`() {
        val nodes = all.toNodes()
        // 식비(밑에 한 단계)를 지우면 마트·밥이 옮길 곳 밑으로 붙는다. 세 번째 단계 밑은 안 된다.
        val forFood = CategoryManagerViewModel.deleteCandidates(nodes, food).map { it.category.id }
        assertEquals(listOf(living, transport, gift), forFood)
        // 생활비(밑에 두 단계)는 맨 위로만.
        assertEquals(listOf(gift), CategoryManagerViewModel.deleteCandidates(nodes, living).map { it.category.id })
        // 마트(밑 없음)는 자기만 빼고 어디든.
        assertEquals(5, CategoryManagerViewModel.deleteCandidates(nodes, mart).size)
    }

    @Test
    fun `관리 화면은 두 단계까지 들어간다`() {
        val nodes = all.toNodes()
        val top = CategoryManagerViewModel.resolve(nodes, listOf(living))!!
        assertTrue(top.canOpenChildren)
        assertEquals(2, top.childCounts[food])
        val second = CategoryManagerViewModel.resolve(nodes, listOf(living, food))!!
        assertFalse(second.canOpenChildren)
        assertEquals(listOf("마트", "밥"), second.children.map { it.name })
    }
}
