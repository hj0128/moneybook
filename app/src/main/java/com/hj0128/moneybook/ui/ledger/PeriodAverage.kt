package com.hj0128.moneybook.ui.ledger

import com.hj0128.moneybook.data.model.LedgerPeriod
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/*
 * 기간 평균. 통계 요약 카드와 카테고리 상세가 같은 셈을 쓴다. 두 화면이 다른 평균을 말하면 어느 쪽이 맞는지 알 수 없다.
 *
 * 한 달을 보면 하루 평균, 한 해를 보면 월 평균이다.
 *
 * 거래가 있었던 날(달)이 아니라 달력 전체로 나눈다. "쓴 날만" 기준으로 하면 이틀에
 * 10만원씩 두 번 쓴 달이 하루 평균 10만원으로 나와 실제 씀씀이보다 과장돼 보인다.
 * 달력 기준이어야 다른 기간과 비교가 된다.
 *
 * 한 해에 하루 평균을 쓰지 않는 이유: 365로 나눈 몇천 원은 감이 안 온다.
 * 한 해를 볼 때 궁금한 건 "한 달에 얼마꼴"이다.
 *
 * 올해는 이번 달까지의 달 수로 나눈다. 아직 오지 않은 11·12월까지 12로 나누면
 * 실제 씀씀이보다 낮게 나온다. 이번 달은 합계에 이미 들어 있으니 분모에도 넣는다.
 *
 * 직접 고른 기간은 길이와 상관없이 하루 평균이다. 기간이 달로 끊기지 않아 "월 평균"의 분모가 애매하다.
 */

val LedgerPeriod.averageLabel: String
    get() = when (this) {
        is LedgerPeriod.Month, is LedgerPeriod.Range -> "하루 평균"
        is LedgerPeriod.Year -> "월 평균"
    }

fun LedgerPeriod.averageOf(total: Long, today: LocalDate = LocalDate.now()): Long = when (this) {
    is LedgerPeriod.Month -> total / elapsedDays(yearMonth, today)
    is LedgerPeriod.Year -> total / elapsedMonths(year, today)
    is LedgerPeriod.Range -> total / elapsedDays(this, today)
}

/** 기간 안에서 오늘까지의 날 수. 아직 시작하지 않은 기간은 합계가 0 이라 길이 전체로 나눠도 된다. */
private fun elapsedDays(range: LedgerPeriod.Range, today: LocalDate): Long = when {
    today.isBefore(range.start) || today.isAfter(range.end) -> range.days
    else -> ChronoUnit.DAYS.between(range.start, today) + 1
}

/** 이번 달은 오늘까지의 일수. 월 평균과 같은 이유로 아직 오지 않은 날은 분모에서 뺀다. */
private fun elapsedDays(month: YearMonth, today: LocalDate): Int = when {
    month == YearMonth.from(today) -> today.dayOfMonth
    else -> month.lengthOfMonth()
}

private fun elapsedMonths(year: Int, today: LocalDate): Int = when {
    year < today.year -> 12
    year == today.year -> today.monthValue
    // 미래 연도는 합계가 0 이라 무엇으로 나눠도 0 이다. 0 으로 나누지만 않으면 된다.
    else -> 12
}
