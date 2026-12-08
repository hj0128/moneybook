package com.hj0128.moneybook.data.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay

/**
 * 영업일 셈. 토·일요일과 공휴일(대체공휴일 포함)이 아닌 날이 영업일이다.
 *
 * 은행 자동이체나 월급처럼 "5일인데 5일이 토요일이면 7일(월)"로 밀리는 고정 지출에 쓴다.
 *
 * 양력 공휴일과 대체공휴일 규칙은 여기서 센다. 설날·추석·부처님오신날은 음력이라 해마다 날짜표가 필요하다.
 * 표에 없는 해는 음력 공휴일을 모르는 채로 주말과 양력 공휴일만 건너뛴다.
 * 선거일 같은 임시 공휴일은 미리 알 수 없어 넣지 않는다.
 */
object BusinessDays {

    /** [date] 가 영업일이면 그대로, 아니면 그다음 첫 영업일. */
    fun onOrAfter(date: LocalDate): LocalDate {
        var day = date
        while (!isBusinessDay(day)) day = day.plusDays(1)
        return day
    }

    fun isBusinessDay(date: LocalDate): Boolean = !isWeekend(date) && date !in holidaysOf(date.year)

    private fun isWeekend(date: LocalDate) = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY

    private val cache = HashMap<Int, Set<LocalDate>>()

    /** 그해 공휴일 전부(대체공휴일 포함). 주말과 겹친 공휴일도 들어 있다. */
    fun holidaysOf(year: Int): Set<LocalDate> = synchronized(cache) { cache.getOrPut(year) { compute(year) } }

    private fun compute(year: Int): Set<LocalDate> {
        fun at(md: MonthDay) = md.atYear(year)
        val lunar = LunarHolidays[year]
        val newYear = at(MonthDay.of(1, 1))
        val memorial = at(MonthDay.of(6, 6))
        // 대체공휴일이 붙는 하루짜리 공휴일. 신정과 현충일은 대체공휴일이 없다.
        val singles = listOfNotNull(
            at(MonthDay.of(3, 1)),
            at(MonthDay.of(5, 5)),
            lunar?.buddha,
            at(MonthDay.of(8, 15)),
            at(MonthDay.of(10, 3)),
            at(MonthDay.of(10, 9)),
            at(MonthDay.of(12, 25)),
        )
        val blocks = listOfNotNull(lunar?.seollal, lunar?.chuseok).map { center -> (-1L..1L).map { center.plusDays(it) } }

        val days = HashSet<LocalDate>()
        days += newYear
        days += memorial
        days += singles
        blocks.forEach { days += it }

        // 대체공휴일. 설·추석 연휴는 일요일이나 다른 공휴일과 겹칠 때, 나머지는 토·일요일이나 다른 공휴일과 겹칠 때
        // 그 뒤 첫 비공휴일(평일)을 쉰다. 연휴와 겹친 하루짜리 공휴일은 연휴 쪽에서 한 번만 센다.
        fun addSubstitute(after: LocalDate) {
            var day = after.plusDays(1)
            while (isWeekend(day) || day in days) day = day.plusDays(1)
            days += day
        }
        val others = singles + newYear + memorial
        blocks.forEach { block ->
            val hits = block.count { it.dayOfWeek == DayOfWeek.SUNDAY || it in others }
            repeat(hits) { addSubstitute(block.last()) }
        }
        val inBlocks = blocks.flatten().toSet()
        singles.distinct().filter { it !in inBlocks }.forEach { day ->
            if (isWeekend(day) || singles.count { it == day } > 1) addSubstitute(day)
        }
        return days
    }

    /** 음력 공휴일. 설날·추석은 당일(앞뒤 하루씩 연휴), 부처님오신날은 그날. */
    private class Lunar(val seollal: LocalDate, val buddha: LocalDate, val chuseok: LocalDate)

    /** 한국천문연구원 월력요항 기준. 해가 바뀌면 다음 해를 더한다. */
    private val LunarHolidays: Map<Int, Lunar> = mapOf(
        2024 to Lunar(LocalDate.of(2024, 2, 10), LocalDate.of(2024, 5, 15), LocalDate.of(2024, 9, 17)),
        2025 to Lunar(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 5, 5), LocalDate.of(2025, 10, 6)),
        2026 to Lunar(LocalDate.of(2026, 2, 17), LocalDate.of(2026, 5, 24), LocalDate.of(2026, 9, 25)),
        2027 to Lunar(LocalDate.of(2027, 2, 7), LocalDate.of(2027, 5, 13), LocalDate.of(2027, 9, 15)),
        2028 to Lunar(LocalDate.of(2028, 1, 27), LocalDate.of(2028, 5, 2), LocalDate.of(2028, 10, 3)),
        2029 to Lunar(LocalDate.of(2029, 2, 13), LocalDate.of(2029, 5, 20), LocalDate.of(2029, 9, 22)),
        2030 to Lunar(LocalDate.of(2030, 2, 3), LocalDate.of(2030, 5, 9), LocalDate.of(2030, 9, 12)),
    )
}
