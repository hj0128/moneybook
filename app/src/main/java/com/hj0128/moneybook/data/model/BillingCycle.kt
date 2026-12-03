package com.hj0128.moneybook.data.model

import java.time.LocalDate
import java.time.YearMonth

/**
 * 신용카드 결제 한 번. [paymentDate] 에 [start] ~ [end](양 끝 포함)에 쓴 돈을 낸다.
 *
 * 이용 기간은 "전월 N일 ~ 이번 달 N-1일" 꼴이다. N 이 1이면 전월 1일 ~ 전월 말일이다.
 * 그렇게 잡은 기간이 결제일보다 늦게 끝나면(결제일 1일에 전월 18일 ~ 이번 달 17일처럼) 한 달 앞 기간을 낸다.
 * 결제일에 끝나는 기간(결제일 14일에 전월 15일 ~ 이번 달 14일)은 그대로 그 결제다. 수정 창이 그렇게 안내한다.
 * 그 달에 그 날이 없으면(31일) 그 달 마지막 날로 친다. 실적 주기와 같은 규칙이다.
 */
data class BillingCycle(val paymentDate: LocalDate, val start: LocalDate, val end: LocalDate) {
    operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)

    companion object {
        /** [today] 나 그 뒤로 가장 가까운 결제. 오늘이 결제일이면 오늘 낼 결제다. */
        fun next(billingDay: Int, statementStartDay: Int?, today: LocalDate): BillingCycle {
            val thisMonth = YearMonth.from(today)
            val thisPayment = dayIn(thisMonth, billingDay)
            val payment = if (today.isAfter(thisPayment)) dayIn(thisMonth.plusMonths(1), billingDay) else thisPayment
            return forPayment(payment, statementStartDay ?: 1)
        }

        /**
         * [month] 에 있는 결제와, 그 결제의 납입으로 셀 날짜([DuePeriod.from] ~ [DuePeriod.to]):
         * 결제일부터 다음 결제일 전날까지. 결제일에 내거나 늦게 내도 그 결제의 납입이다.
         * 결제일 전에 미리 낸 돈은 결제 금액에서 먼저 빠진다([BillingStatement] 참고).
         */
        fun dueIn(billingDay: Int, statementStartDay: Int?, month: YearMonth): DuePeriod {
            val payment = dayIn(month, billingDay)
            return DuePeriod(
                cycle = forPayment(payment, statementStartDay ?: 1),
                from = payment,
                to = dayIn(month.plusMonths(1), billingDay).minusDays(1),
            )
        }

        /** 이미 날짜가 된 가장 최근 결제. 오늘이 결제일이면 오늘 결제다. 결제 알림이 이것을 띄운다. */
        fun due(billingDay: Int, statementStartDay: Int?, today: LocalDate): DuePeriod {
            val thisMonth = YearMonth.from(today)
            val month = if (today.isBefore(dayIn(thisMonth, billingDay))) thisMonth.minusMonths(1) else thisMonth
            return dueIn(billingDay, statementStartDay, month)
        }

        /** 오늘이나 그 뒤로 가장 가까운 결제. 자산 목록의 "12/14 결제"가 이것이다. */
        fun upcoming(billingDay: Int, statementStartDay: Int?, today: LocalDate): DuePeriod {
            val thisMonth = YearMonth.from(today)
            val month = if (today.isAfter(dayIn(thisMonth, billingDay))) thisMonth.plusMonths(1) else thisMonth
            return dueIn(billingDay, statementStartDay, month)
        }

        /** [month] 에 있는 결제. 자산 상세에서 지난 달을 볼 때 그 달에 낸 결제를 보여준다. */
        fun inMonth(billingDay: Int, statementStartDay: Int?, month: YearMonth): BillingCycle =
            forPayment(dayIn(month, billingDay), statementStartDay ?: 1)

        /** [payment] 에 낼 이용 기간. 결제일이나 그 전에 끝나는 가장 늦은 기간이다. */
        fun forPayment(payment: LocalDate, startDay: Int): BillingCycle {
            val payMonth = YearMonth.from(payment)
            for (back in 1L..3L) {
                val startMonth = payMonth.minusMonths(back)
                val start = dayIn(startMonth, startDay)
                val end = dayIn(startMonth.plusMonths(1), startDay).minusDays(1)
                if (!end.isAfter(payment)) return BillingCycle(payment, start, end)
            }
            // 시작일이 1~31 이면 위에서 반드시 찾는다. 여기까지 오면 전월 한 달로 둔다.
            val prev = payMonth.minusMonths(1)
            return BillingCycle(payment, prev.atDay(1), prev.atEndOfMonth())
        }

        private fun dayIn(month: YearMonth, day: Int): LocalDate = month.atDay(minOf(day, month.lengthOfMonth()))
    }
}

/** 결제 하나와, 그 결제의 납입으로 셀 날짜([from] = 결제일 ~ [to] = 다음 결제일 전날). */
data class DuePeriod(val cycle: BillingCycle, val from: LocalDate, val to: LocalDate)
