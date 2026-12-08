package com.hj0128.moneybook

import com.hj0128.moneybook.data.model.BusinessDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BusinessDaysTest {

    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    @Test
    fun `토요일이면 다음 월요일`() {
        assertEquals(d(2026, 12, 7), BusinessDays.onOrAfter(d(2026, 12, 5)))
    }

    @Test
    fun `평일은 그대로`() {
        assertEquals(d(2026, 12, 8), BusinessDays.onOrAfter(d(2026, 12, 8)))
    }

    @Test
    fun `설 연휴를 건너뛴다`() {
        assertEquals(d(2026, 2, 19), BusinessDays.onOrAfter(d(2026, 2, 16)))
    }

    @Test
    fun `대체공휴일을 센다`() {
        val h2025 = BusinessDays.holidaysOf(2025)
        assertTrue(d(2025, 3, 3) in h2025)   // 삼일절 토요일
        assertTrue(d(2025, 5, 6) in h2025)   // 어린이날·부처님오신날 겹침
        assertTrue(d(2025, 10, 8) in h2025)  // 추석 연휴 일요일
        val h2027 = BusinessDays.holidaysOf(2027)
        assertTrue(d(2027, 2, 9) in h2027)
        assertTrue(d(2027, 10, 11) in h2027) // 한글날 토요일
        assertTrue(d(2027, 12, 27) in h2027) // 성탄절 토요일
    }

    @Test
    fun `추석과 개천절이 겹치면 대체공휴일은 하루`() {
        val h = BusinessDays.holidaysOf(2028)
        assertTrue(d(2028, 10, 5) in h)
        assertEquals(d(2028, 10, 6), BusinessDays.onOrAfter(d(2028, 10, 6)))
    }

    @Test
    fun `2029년 추석 대체공휴일과 부처님오신날 대체`() {
        val h = BusinessDays.holidaysOf(2029)
        assertTrue(d(2029, 9, 24) in h)
        assertTrue(d(2029, 5, 21) in h)
    }

    @Test
    fun `2030년 설 대체공휴일`() {
        assertTrue(d(2030, 2, 5) in BusinessDays.holidaysOf(2030))
    }
}
