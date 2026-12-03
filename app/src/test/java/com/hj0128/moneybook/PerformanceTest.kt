package com.hj0128.moneybook

import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountType
import com.hj0128.moneybook.data.model.PerformanceDay
import com.hj0128.moneybook.data.model.PeriodUnit
import com.hj0128.moneybook.data.repository.AccountPerformance
import com.hj0128.moneybook.data.repository.withPerformance
import com.hj0128.moneybook.ui.designsystem.component.benefitLines
import com.hj0128.moneybook.ui.designsystem.component.performanceCycleLabel
import com.hj0128.moneybook.ui.designsystem.component.performanceStatusText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PerformanceTest {

    private val today = LocalDate.of(2026, 11, 9)

    private fun card(
        target: Long? = 300_000,
        period: PeriodUnit? = PeriodUnit.MONTH,
        steps: String? = null,
        startDay: Int? = null,
        benefits: String? = null,
        used: Long = 0,
        prev: Long = 0,
    ) = AccountBalance(
        id = 1,
        name = "국민",
        type = AccountType.values().first(),
        colorArgb = 0,
        balance = 0,
        performanceTarget = target,
        performancePeriod = period,
        performanceSteps = steps,
        performanceStartDay = startDay,
        performanceBenefits = benefits,
        performanceUsed = used,
        performancePrev = prev,
    )

    private fun day(month: Int, day: Int, amount: Long) =
        PerformanceDay(accountId = 1, epochDay = LocalDate.of(2026, month, day).toEpochDay(), amount = amount)

    // ---- 주기별로 묶기 ----

    @Test
    fun `이번 달과 지난달을 따로 더한다`() {
        val result = card().withPerformance(
            listOf(day(11, 1, 20_000), day(11, 8, 3_000), day(10, 31, 50_000), day(9, 30, 99_000)),
            today,
        )

        assertEquals(23_000L, result.performanceUsed)
        assertEquals(50_000L, result.performancePrev)
    }

    @Test
    fun `시작일을 정하면 그 주기로 묶는다`() {
        // 5일 시작: 이번 주기 11.5 ~ 12.4, 지난 주기 10.5 ~ 11.4.
        val result = card(startDay = 5).withPerformance(
            listOf(day(11, 1, 20_000), day(11, 5, 3_000), day(10, 4, 50_000)),
            today,
        )

        assertEquals(3_000L, result.performanceUsed)
        assertEquals(20_000L, result.performancePrev)
    }

    @Test
    fun `환불이 더 많아도 0 아래로 내려가지 않는다`() {
        val result = card().withPerformance(listOf(day(11, 2, 10_000), day(11, 3, -40_000)), today)

        assertEquals(0L, result.performanceUsed)
    }

    @Test
    fun `실적 목표가 없으면 건드리지 않는다`() {
        val plain = card(target = null, period = null)

        assertEquals(plain, plain.withPerformance(listOf(day(11, 2, 10_000)), today))
    }

    // ---- 단계 ----

    @Test
    fun `단계는 목표보다 큰 것만 작은 순으로`() {
        val tiered = card(steps = "1000000, 700000,abc,200000")

        assertEquals(listOf(300_000L, 700_000L, 1_000_000L), tiered.performanceTiers)
        assertTrue(tiered.isTiered)
        assertFalse(card().isTiered)
    }

    @Test
    fun `다음 단계까지 남은 금액`() {
        val halfway = card(steps = "700000", used = 450_000)

        assertEquals(1, halfway.tiersReached(halfway.performanceUsed))
        assertEquals(700_000L, halfway.performanceNextTarget)
        assertEquals(250_000L, halfway.performanceRemaining)
        assertFalse(halfway.performanceAchieved)
    }

    @Test
    fun `모든 단계를 채우면 달성`() {
        val done = card(steps = "700000", used = 700_000)

        assertNull(done.performanceNextTarget)
        assertEquals(0L, done.performanceRemaining)
        assertTrue(done.performanceAchieved)
    }

    @Test
    fun `지난달은 1단계만 채워도 혜택을 받는다`() {
        assertTrue(card(steps = "700000", prev = 300_000).performancePrevAchieved)
        assertFalse(card(steps = "700000", prev = 299_999).performancePrevAchieved)
    }

    @Test
    fun `시작일 표시는 매월이고 1일이 아닐 때만`() {
        assertEquals(15, card(startDay = 15).performanceCustomStartDay)
        assertNull(card(startDay = 1).performanceCustomStartDay)
        assertNull(card(startDay = 15, period = PeriodUnit.YEAR).performanceCustomStartDay)
    }

    // ---- 저장할 값 ----

    @Test
    fun `적은 순서와 상관없이 작은 금액이 1단계`() {
        val performance = AccountPerformance.of(listOf(700_000, 300_000), PeriodUnit.MONTH, emptySet())

        assertEquals(300_000L, performance.target)
        assertEquals(listOf(700_000L), performance.steps)
        assertEquals("700000", performance.stepsText)
        assertNull(performance.validate())
    }

    @Test
    fun `같은 금액 단계와 범위 밖 시작일은 막는다`() {
        assertNotNull(AccountPerformance.of(listOf(300_000, 300_000), PeriodUnit.MONTH, emptySet()).validate())
        assertNotNull(AccountPerformance(target = 300_000, period = PeriodUnit.MONTH, startDay = 0).validate())
        assertNotNull(AccountPerformance(target = 300_000, period = PeriodUnit.MONTH, startDay = 32).validate())
        assertNotNull(AccountPerformance(target = 0, period = PeriodUnit.MONTH).validate())
    }

    @Test
    fun `1일이나 매년이면 시작일을 저장하지 않는다`() {
        assertNull(AccountPerformance(target = 1, period = PeriodUnit.MONTH, startDay = 1).storedStartDay)
        assertNull(AccountPerformance(target = 1, period = PeriodUnit.YEAR, startDay = 15).storedStartDay)
        assertEquals(15, AccountPerformance(target = 1, period = PeriodUnit.MONTH, startDay = 15).storedStartDay)
    }

    // ---- 결제 기간 따르기 ----

    @Test
    fun `결제일 있는 신용카드는 실적도 결제 이용 기간으로 센다`() {
        val credit = card(startDay = 15).copy(type = AccountType.CARD, billingDay = 14, statementStartDay = 5)

        assertEquals(5, credit.performanceCycleStartDay)
        assertEquals("11월 5일 ~ 12월 4일", performanceCycleLabel(credit, short = false, today = LocalDate.of(2026, 12, 3)))
    }

    @Test
    fun `실적 기간을 따로 정했거나 결제일이 없으면 실적 시작일 그대로`() {
        val own = card(startDay = 15).copy(type = AccountType.CARD, billingDay = 14, statementStartDay = 5, performanceOwnStart = true)
        val noBilling = card(startDay = 15).copy(type = AccountType.CARD)

        assertEquals(15, own.performanceCycleStartDay)
        assertEquals(15, noBilling.performanceCycleStartDay)
    }

    // ---- 화면 문구 ----

    @Test
    fun `실적 기간은 날짜로 적는다`() {
        assertEquals("11월", performanceCycleLabel(card(), short = false, today = today))
        assertEquals("10월 15일 ~ 11월 14일", performanceCycleLabel(card(startDay = 15), short = false, today = today))
        assertEquals("10.15 ~ 11.14", performanceCycleLabel(card(startDay = 15), short = true, today = today))
        assertEquals("2026년", performanceCycleLabel(card(period = PeriodUnit.YEAR), short = false, today = today))
    }

    @Test
    fun `실적 상태는 다음 단계까지 남은 금액으로 말한다`() {
        assertEquals("목표까지 100,000원", performanceStatusText(card(used = 200_000)))
        assertEquals("목표 달성", performanceStatusText(card(used = 300_000)))
        assertEquals("1단계까지 100,000원", performanceStatusText(card(steps = "700000", used = 200_000)))
        assertEquals("1단계 달성 · 2단계까지 129,400원", performanceStatusText(card(steps = "700000", used = 570_600)))
        assertEquals("모든 단계 달성", performanceStatusText(card(steps = "700000", used = 800_000)))
    }

    // ---- 혜택 ----

    private val twoTiers = "통신비 1만원 할인" + NL + "10% 청구 할인"

    @Test
    fun `혜택은 지난달 채운 단계를 따른다`() {
        val card = card(steps = "700000", benefits = twoTiers, prev = 720_000, used = 100_000)

        assertEquals("10% 청구 할인", card.currentBenefit)
    }

    @Test
    fun `지난달 못 채웠으면 혜택 없음`() {
        val card = card(steps = "700000", benefits = twoTiers, prev = 100_000)

        assertNull(card.currentBenefit)
    }

    @Test
    fun `혜택 상자는 단계마다 한 줄이고 이번 실적으로 채운 단계를 표시한다`() {
        val card = card(steps = "700000", benefits = twoTiers, used = 450_000)

        val lines = benefitLines(card)
        assertEquals(listOf("통신비 1만원 할인", "10% 청구 할인"), lines.map { it.benefit })
        assertEquals(listOf(300_000L, 700_000L), lines.map { it.amount })
        assertEquals(listOf(true, false), lines.map { it.reached })
    }

    @Test
    fun `혜택을 비워 둔 단계는 상자에 넣지 않는다`() {
        val card = card(steps = "700000", benefits = NL + "10% 청구 할인", used = 800_000)

        val lines = benefitLines(card)
        assertEquals(listOf(2), lines.map { it.tier })
        assertTrue(lines.single().reached)
    }

    @Test
    fun `혜택을 안 적었으면 혜택 상자가 없다`() {
        val card = card(steps = "700000", prev = 800_000)

        assertFalse(card.hasBenefits)
        assertTrue(benefitLines(card).isEmpty())
    }

    @Test
    fun `혜택은 금액과 함께 정렬되고 끝쪽 빈 칸은 저장하지 않는다`() {
        val performance = AccountPerformance.of(
            listOf(700_000, 300_000, 1_000_000),
            PeriodUnit.MONTH,
            emptySet(),
            benefits = listOf("10% 할인", "5% 할인", " "),
        )

        assertEquals(listOf("5% 할인", "10% 할인", " "), performance.benefits)
        assertEquals("5% 할인" + NL + "10% 할인", performance.benefitsText)
        assertNull(AccountPerformance.of(listOf(300_000), PeriodUnit.MONTH, emptySet(), benefits = listOf("")).benefitsText)
    }

    private companion object {
        val NL = Char(10).toString()
    }
}
