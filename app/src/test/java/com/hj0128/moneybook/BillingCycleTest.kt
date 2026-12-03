package com.hj0128.moneybook

import com.hj0128.moneybook.data.model.BillingCycle
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BillingCycleTest {

    private fun d(text: String) = LocalDate.parse(text)

    @Test
    fun `시작일이 1이면 전월 한 달을 낸다`() {
        val cycle = BillingCycle.next(billingDay = 14, statementStartDay = null, today = d("2026-12-02"))

        assertEquals(d("2026-12-14"), cycle.paymentDate)
        assertEquals(d("2026-11-01"), cycle.start)
        assertEquals(d("2026-11-30"), cycle.end)
    }

    @Test
    fun `결제일이 지나면 다음 달 결제다`() {
        val cycle = BillingCycle.next(billingDay = 14, statementStartDay = 1, today = d("2026-12-15"))

        assertEquals(d("2027-01-14"), cycle.paymentDate)
        assertEquals(d("2026-12-01"), cycle.start)
        assertEquals(d("2026-12-31"), cycle.end)
    }

    @Test
    fun `오늘이 결제일이면 오늘 낼 결제다`() {
        val cycle = BillingCycle.next(billingDay = 14, statementStartDay = 1, today = d("2026-12-14"))

        assertEquals(d("2026-12-14"), cycle.paymentDate)
    }

    @Test
    fun `전월 N일부터 이번 달 N-1일까지`() {
        val cycle = BillingCycle.next(billingDay = 25, statementStartDay = 12, today = d("2026-12-02"))

        assertEquals(d("2026-12-25"), cycle.paymentDate)
        assertEquals(d("2026-11-12"), cycle.start)
        assertEquals(d("2026-12-11"), cycle.end)
    }

    @Test
    fun `결제일에 끝나는 기간은 그 결제다`() {
        val cycle = BillingCycle.next(billingDay = 14, statementStartDay = 15, today = d("2026-12-02"))

        assertEquals(d("2026-12-14"), cycle.paymentDate)
        assertEquals(d("2026-11-15"), cycle.start)
        assertEquals(d("2026-12-14"), cycle.end)
    }

    @Test
    fun `기간이 결제일보다 늦게 끝나면 한 달 앞 기간`() {
        // 결제일 1일, 18일부터: 12/1 결제는 10/18 ~ 11/17 쓴 돈이다.
        val cycle = BillingCycle.next(billingDay = 1, statementStartDay = 18, today = d("2026-11-20"))

        assertEquals(d("2026-12-01"), cycle.paymentDate)
        assertEquals(d("2026-10-18"), cycle.start)
        assertEquals(d("2026-11-17"), cycle.end)
    }

    @Test
    fun `그 달에 없는 날은 마지막 날로 친다`() {
        val cycle = BillingCycle.next(billingDay = 31, statementStartDay = 1, today = d("2027-02-10"))

        assertEquals(d("2027-02-28"), cycle.paymentDate)
        assertEquals(d("2027-01-01"), cycle.start)
        assertEquals(d("2027-01-31"), cycle.end)
    }

    @Test
    fun `그 달에 있는 결제`() {
        val cycle = BillingCycle.inMonth(billingDay = 14, statementStartDay = 15, month = java.time.YearMonth.of(2026, 9))

        assertEquals(d("2026-09-14"), cycle.paymentDate)
        assertEquals(d("2026-08-15"), cycle.start)
        assertEquals(d("2026-09-14"), cycle.end)
    }

    @Test
    fun `결제일 전이면 알림은 지난 달 결제다`() {
        val due = BillingCycle.due(billingDay = 14, statementStartDay = 15, today = d("2026-12-03"))

        assertEquals(d("2026-11-14"), due.cycle.paymentDate)
        assertEquals(d("2026-10-15"), due.from)
        assertEquals(d("2026-12-13"), due.to)
    }

    @Test
    fun `결제일이 되면 알림은 이번 달 결제다`() {
        val due = BillingCycle.due(billingDay = 14, statementStartDay = 15, today = d("2026-12-14"))

        assertEquals(d("2026-12-14"), due.cycle.paymentDate)
        assertEquals(d("2026-11-15"), due.cycle.start)
        // 결제일 전에 미리 갚은 이체도 이 결제로 센다. 지난 결제일 다음 날부터.
        assertEquals(d("2026-11-15"), due.from)
        assertEquals(d("2027-01-13"), due.to)
    }
}
