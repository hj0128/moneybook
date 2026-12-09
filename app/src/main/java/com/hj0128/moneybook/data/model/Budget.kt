package com.hj0128.moneybook.data.model

import com.hj0128.moneybook.data.local.entity.CategoryEntity
import java.time.YearMonth

/** 예산 금액과 주기. 매월이면 한 달, 매년이면 한 해 금액이다. */
data class Budget(val amount: Long, val period: PeriodUnit)

/**
 * 예산 화면의 한 줄. 지출 카테고리 하나(어느 단계든)와 그 달에 적용되는 예산, 쓴 돈(밑 단계 포함).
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
    /** 0 이 맨 위. */
    val depth: Int = 0,
    /** 직접 정하지 않고 밑 단계 예산을 더한 것인지. 직접 정한 금액이 있으면 그게 우선이다. */
    val derived: Boolean = false,
    /** 직접 정한 예산 중 밑 단계에 나눠 준 합. 밑에 정한 것이 없으면 null. */
    val allocated: Long? = null,
) {
    /** 직접 정한 예산에서 밑에 나눠 주고 남은 돈. 음수면 나눠 준 게 더 많다. */
    val unallocated: Long? get() = allocated?.let { a -> budget?.amount?.minus(a) }?.takeIf { !derived }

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
    // 합계는 맨 위 줄만 더한다. 밑 단계는 이미 위 줄 안에 들어 있다.
    private val topRows: List<BudgetRow> get() = rows.filter { it.depth == 0 }

    private val monthRows: List<BudgetRow> get() = topRows.filter { it.period == PeriodUnit.MONTH }

    private val yearRows: List<BudgetRow> get() = topRows.filter { it.period == PeriodUnit.YEAR }

    /** 한 달 예산 합계. 매년 예산은 한 달과 견줄 수 없어 따로 센다. */
    val totalBudget: Long get() = monthRows.sumOf { it.amount ?: 0L }

    val totalSpent: Long get() = monthRows.sumOf { it.monthSpent }

    /** 매년 예산을 정한 카테고리가 있는지. 없으면 한 해 합계를 그리지 않는다. */
    val hasYearly: Boolean get() = yearRows.isNotEmpty()

    val yearBudget: Long get() = yearRows.sumOf { it.amount ?: 0L }

    val yearSpent: Long get() = yearRows.sumOf { it.yearSpent }
}

/**
 * 카테고리 트리를 예산과 쓴 돈 셈에 쓰기 좋게 펼친 것.
 *
 * 묶는 규칙은 [toNodes] 와 같다(부모가 사라진 것은 맨 위로).
 */
class CategoryTree(categories: List<CategoryEntity>) {
    private val nodes = categories.toNodes()

    /** 트리 순서(위 -> 밑)로 (카테고리, 깊이). 화면에 그리는 순서다. */
    val ordered: List<Pair<CategoryEntity, Int>> = nodes.flatMap { node ->
        listOf(node.category to 0) + node.children.flatMap { child ->
            listOf(child to 1) + node.childrenOf(child.id).map { it to 2 }
        }
    }

    private val kids: Map<Long, List<Long>> = buildMap {
        nodes.forEach { node ->
            put(node.category.id, node.children.map { it.id })
            node.children.forEach { child -> put(child.id, node.childrenOf(child.id).map { it.id }) }
        }
    }

    val rootIds: List<Long> = nodes.map { it.category.id }

    fun childrenOf(id: Long): List<Long> = kids[id].orEmpty()

    /** 자기 것과 밑 단계 것을 모두 더한다(쓴 돈). */
    fun sumUp(raw: Map<Long, Long>): Map<Long, Long> {
        val out = mutableMapOf<Long, Long>()
        fun visit(id: Long): Long {
            val total = (raw[id] ?: 0L) + childrenOf(id).sumOf { visit(it) }
            out[id] = total
            return total
        }
        rootIds.forEach { visit(it) }
        return out
    }

    /**
     * 예산 굴려 올리기. [direct] 에 있는 것(직접 정한 것)은 그 값, [blocked] 에 있으면 밑을 더하지 않는다.
     * 둘 다 아니면 밑 단계 예산의 합이다. 밑에도 하나도 없으면 빠진다.
     *
     * [blocked] 는 다른 주기로 직접 정한 카테고리다. 매월로 정한 생활비 밑에 매년 예산이 있어도
     * 생활비의 매년 몫을 밑에서 끌어올리면 같은 돈에 예산을 두 번 잡는다.
     */
    fun rollUp(direct: Map<Long, Long>, blocked: Set<Long> = direct.keys): Map<Long, Long> {
        val out = mutableMapOf<Long, Long>()
        fun visit(id: Long): Long? {
            val below = childrenOf(id).mapNotNull { visit(it) }
            val value = when {
                id in blocked -> direct[id]
                below.isEmpty() -> null
                else -> below.sum()
            }
            value?.let { out[id] = it }
            return value
        }
        rootIds.forEach { visit(it) }
        return out
    }

    /** 맨 위 줄들의 합. 밑 단계는 이미 위에 들어 있어 더하지 않는다. */
    fun topSum(values: Map<Long, Long>): Long = rootIds.sumOf { values[it] ?: 0L }
}

/**
 * 예산 화면의 줄들.
 *
 * 직접 정한 예산이 있으면 그게 그 카테고리 예산이고, 밑 단계 예산은 그 안에서 나눈 몫이다.
 * 없으면 밑 단계 예산의 합이 그 카테고리 예산이 된다.
 * 밑의 주기가 섞여 있으면(매월 + 매년) 매년 몫을 12로 나눠 매월에 더한다.
 */
fun budgetRows(
    categories: List<CategoryEntity>,
    direct: Map<Long, Budget>,
    monthSpentRaw: Map<Long, Long>,
    yearSpentRaw: Map<Long, Long>,
): List<BudgetRow> {
    val tree = CategoryTree(categories)
    val monthSpent = tree.sumUp(monthSpentRaw)
    val yearSpent = tree.sumUp(yearSpentRaw)
    val monthly = tree.rollUp(direct.filterValues { it.period == PeriodUnit.MONTH }.mapValues { it.value.amount }, direct.keys)
    val yearly = tree.rollUp(direct.filterValues { it.period == PeriodUnit.YEAR }.mapValues { it.value.amount }, direct.keys)
    return tree.ordered.map { (category, depth) ->
        val own = direct[category.id]
        val budget = own ?: run {
            val m = monthly[category.id]
            val y = yearly[category.id]
            when {
                m != null && y != null -> Budget(m + y / 12, PeriodUnit.MONTH)
                m != null -> Budget(m, PeriodUnit.MONTH)
                y != null -> Budget(y, PeriodUnit.YEAR)
                else -> null
            }
        }
        val allocated = own?.let {
            val samePeriod = if (it.period == PeriodUnit.YEAR) yearly else monthly
            tree.childrenOf(category.id).mapNotNull { id -> samePeriod[id] }.takeIf { list -> list.isNotEmpty() }?.sum()
        }
        BudgetRow(
            category = category,
            budget = budget,
            monthSpent = monthSpent[category.id] ?: 0L,
            yearSpent = yearSpent[category.id] ?: 0L,
            depth = depth,
            derived = own == null && budget != null,
            allocated = allocated,
        )
    }
}
