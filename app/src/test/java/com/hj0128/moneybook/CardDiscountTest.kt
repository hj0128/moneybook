package com.hj0128.moneybook

import com.hj0128.moneybook.data.model.CardDiscount
import com.hj0128.moneybook.data.model.DiscountKind
import com.hj0128.moneybook.data.model.DiscountRule
import com.hj0128.moneybook.data.model.DiscountTarget
import com.hj0128.moneybook.data.model.GivenDiscount
import org.junit.Assert.assertEquals
import org.junit.Test

class CardDiscountTest {

    private val cafe = 5L
    private val food = 1L
    private val eatOut = 11L // 식비 밑 소분류

    private fun compute(
        rules: List<DiscountRule>,
        categoryId: Long? = null,
        parent: Long? = null,
        merchant: String = "",
        amount: Long = 10_000,
        performanceMet: Boolean = true,
        given: List<GivenDiscount> = emptyList(),
    ) = CardDiscount.compute(rules, listOfNotNull(categoryId, parent), merchant, amount, performanceMet, given)

    @Test
    fun `퍼센트 할인은 원 단위 아래를 버린다`() {
        val rules = listOf(DiscountRule(DiscountTarget.Category(cafe), DiscountKind.PERCENT, 10))
        assertEquals(455L, compute(rules, categoryId = cafe, amount = 4_550))
    }

    @Test
    fun `대분류에 건 할인은 소분류에도 들어간다`() {
        val rules = listOf(DiscountRule(DiscountTarget.Category(food), DiscountKind.WON, 1_000))
        assertEquals(1_000L, compute(rules, categoryId = eatOut, parent = food))
        assertEquals(0L, compute(rules, categoryId = cafe))
        // 세 단계: 생활비 > 식비 > 마트. 생활비에 건 할인은 마트에도 들어간다.
        val living = 100L
        val mart = 12L
        val onLiving = listOf(DiscountRule(DiscountTarget.Category(living), DiscountKind.WON, 500))
        assertEquals(500L, CardDiscount.compute(onLiving, listOf(mart, food, living), "", 10_000, true, emptyList()))
    }

    @Test
    fun `가게 이름은 대소문자 없이 들어 있으면 맞다`() {
        val rules = listOf(DiscountRule(DiscountTarget.Merchant("starbucks"), DiscountKind.WON, 2_000))
        assertEquals(2_000L, compute(rules, merchant = "Starbucks 강남점"))
        assertEquals(1_500L, compute(rules, merchant = "STARBUCKS", amount = 1_500))
    }

    @Test
    fun `한 달 한도는 같은 규칙으로 받은 것만 센다`() {
        val coffee = DiscountRule(DiscountTarget.Category(cafe), DiscountKind.PERCENT, 50, monthlyMax = 5_000)
        val taxi = DiscountRule(DiscountTarget.Merchant("택시"), DiscountKind.WON, 1_000)
        val given = listOf(
            GivenDiscount(cafe, null, merchant = "", discount = 3_000),
            GivenDiscount(null, null, merchant = "카카오택시", discount = 1_000),
        )
        assertEquals(2_000L, compute(listOf(coffee, taxi), categoryId = cafe, given = given))
        assertEquals(0L, compute(listOf(coffee, taxi), categoryId = cafe, given = given + GivenDiscount(cafe, null, merchant = "", discount = 2_000)))
    }

    @Test
    fun `실적 조건이 있으면 지난 실적을 못 채웠을 때 할인이 없다`() {
        val rules = listOf(DiscountRule(DiscountTarget.Category(cafe), DiscountKind.PERCENT, 10, needsPerformance = true))
        assertEquals(0L, compute(rules, categoryId = cafe, performanceMet = false))
        assertEquals(1_000L, compute(rules, categoryId = cafe, performanceMet = true))
    }

    @Test
    fun `저장했다 읽으면 그대로다`() {
        val rules = listOf(
            DiscountRule(DiscountTarget.Category(cafe), DiscountKind.PERCENT, 10, 5_000, needsPerformance = true),
            DiscountRule(DiscountTarget.Merchant("스타\t벅스"), DiscountKind.WON, 2_000),
        )
        val back = DiscountRule.decode(DiscountRule.encode(rules))
        assertEquals(rules[0], back[0])
        assertEquals(DiscountTarget.Merchant("스타 벅스"), back[1].target)
        assertEquals(emptyList<DiscountRule>(), DiscountRule.decode(null))
    }
}
