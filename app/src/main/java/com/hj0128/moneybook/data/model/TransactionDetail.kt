package com.hj0128.moneybook.data.model

import androidx.room.ColumnInfo
import com.hj0128.moneybook.util.formatWon
import java.time.LocalDate

/** 리스트 화면에서 쓰는 조회 전용 모델(거래 + 카테고리/자산 이름을 조인한 결과). */
data class TransactionDetail(
    val id: Long,
    val amount: Long,
    val type: TransactionType,
    @ColumnInfo(name = "date_epoch_day")
    val dateEpochDay: Long,
    val merchant: String,
    val memo: String,
    /** 소분류별 추이처럼 이름이 아니라 카테고리 자체로 걸러야 할 때 쓴다. 이름은 부모가 다르면 겹칠 수 있다. */
    @ColumnInfo(name = "category_id")
    val categoryId: Long?,
    @ColumnInfo(name = "category_name")
    val categoryName: String?,
    @ColumnInfo(name = "category_color")
    val categoryColor: Int?,
    /** 결제수단 상세에서 하위 자산별로 걸러 볼 때 쓴다. 이름은 부모가 다르면 겹칠 수 있다. */
    @ColumnInfo(name = "account_id")
    val accountId: Long? = null,
    @ColumnInfo(name = "account_name")
    val accountName: String?,
    @ColumnInfo(name = "to_account_name")
    val toAccountName: String?,
    /** 나눈 결제의 묶음 번호. 나누지 않았으면 null. */
    @ColumnInfo(name = "split_group_id")
    val splitGroupId: Long? = null,
    /** 고정 지출이 자동으로 넣은 내역이면 그 고정 지출 id. */
    @ColumnInfo(name = "recurring_id")
    val recurringId: Long? = null,
    /** 이 내역만 카드 실적에서 뺐는지. */
    @ColumnInfo(name = "excluded_from_performance")
    val excludedFromPerformance: Boolean = false,
    /** 카드 자동 할인으로 깎인 돈. [amount] 는 이미 뺀 금액이다. */
    val discount: Long = 0L,
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(dateEpochDay)

    /**
     * 화면에 보여줄 제목.
     *
     * 사용처가 있으면 그것이 제목이다. "식비 8,000원"보다 "김밥천국 8,000원"이
     * 무슨 지출이었는지 훨씬 빨리 알아보게 한다.
     * 사용처를 안 적었거나 v3 이전에 쌓인 내역은 예전처럼 카테고리 이름을 쓴다.
     * 이체는 카테고리가 없으므로 계좌 흐름을 제목으로 쓴다.
     */
    val title: String
        get() = when {
            // 입금 자산이 없으면 내 자산이 아닌 곳으로 보낸 것이다. 받는 곳을 적었으면 그 이름을 쓴다.
            type == TransactionType.TRANSFER -> "${accountName ?: "?"} → ${toAccountName ?: merchant.ifBlank { "외부" }}"
            merchant.isNotBlank() -> merchant
            else -> categoryName ?: "미분류"
        }

    /**
     * 제목 아래 첫 줄: 카테고리 | 결제수단.
     *
     * 거래처를 안 적어 제목이 카테고리가 된 경우에도 카테고리를 그대로 다시 쓴다.
     * 되풀이처럼 보여도 줄마다 같은 자리에 같은 값이 오는 편이 훑기 쉽다.
     * 조건에 따라 첫 줄이 "카테고리 | 결제수단"이 되었다가 "결제수단"만 되면
     * 두 번째 값이 무엇인지 매번 다시 읽어야 한다.
     *
     * 이체는 카테고리 자리에 "이체"라고 쓴다. 두 자산은 이미 제목("현금 → 은행 계좌")에 있다.
     */
    val subtitle: String
        get() = if (type == TransactionType.TRANSFER) {
            TransactionType.TRANSFER.label
        } else {
            listOfNotNull(categoryName ?: "미분류", accountName).joinToString(" | ") +
                // 실적 막대의 숫자가 왜 합계보다 작은지 목록에서 바로 알 수 있게.
                (if (excludedFromPerformance && type == TransactionType.EXPENSE) " · 실적 제외" else "") +
                // 금액은 할인 뒤 값이다. 얼마 아꼈는지는 여기서 보여 준다.
                (if (discount > 0L) " · ${discount.formatWon()} 할인" else "")
        }
}

/** 월 단위 합계. */
data class MonthlySummary(
    val income: Long = 0L,
    val expense: Long = 0L,
) {
    /** 이체는 자산 간 이동일 뿐이라 수입/지출 어디에도 포함되지 않는다. */
    val net: Long get() = income - expense
}

/** 자산 목록 + 현재 잔액 + 한도 사용액. */
data class AccountBalance(
    val id: Long,
    val name: String,
    val type: AccountType,
    @ColumnInfo(name = "color_argb")
    val colorArgb: Int,
    val balance: Long,
    /** 수정 창에 그대로 채워 넣기 위해 함께 읽는다. 없으면 저장할 때 0으로 덮어쓰게 된다. */
    @ColumnInfo(name = "initial_balance")
    val initialBalance: Long = 0L,
    @ColumnInfo(name = "limit_amount")
    val limitAmount: Long? = null,
    @ColumnInfo(name = "limit_period")
    val limitPeriod: PeriodUnit? = null,
    /** 지금 주기(이번 달 또는 올해)에 이 자산으로 쓴 지출. 한도가 없으면 0. */
    @ColumnInfo(name = "limit_used")
    val limitUsed: Long = 0L,
    /** 상위 자산이면 null, 하위 자산이면 부모 자산 id. */
    @ColumnInfo(name = "parent_id")
    val parentId: Long? = null,
    /** 같은 부모 아래에서의 순서. */
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "performance_target")
    val performanceTarget: Long? = null,
    @ColumnInfo(name = "performance_period")
    val performancePeriod: PeriodUnit? = null,
    /** 1단계 위의 실적 단계. "700000,1000000". 단계를 안 쓰면 null. */
    @ColumnInfo(name = "performance_steps")
    val performanceSteps: String? = null,
    /**
     * 지금 주기에 실적으로 친 금액. 뺄 카테고리와 환불은 빼고 센다. 실적 목표가 없으면 0.
     * 쿼리는 0을 주고 저장소가 주기별로 더해 채운다(카드마다 주기 시작일이 달라서).
     */
    @ColumnInfo(name = "performance_used")
    val performanceUsed: Long = 0L,
    /** 바로 전 주기(지난달 또는 작년)의 실적. 카드 혜택은 보통 지난달 실적으로 정해진다. */
    @ColumnInfo(name = "performance_prev")
    val performancePrev: Long = 0L,
    /** 매월 실적을 세기 시작하는 날(1~31). null 이면 1일(달력 기준). */
    @ColumnInfo(name = "performance_start_day")
    val performanceStartDay: Int? = null,
    /** 단계마다 받는 혜택, 단계 순서대로 한 줄씩. 적지 않았으면 null. */
    @ColumnInfo(name = "performance_benefits")
    val performanceBenefits: String? = null,
    /** 신용카드 결제일(1~31). 없으면 결제 예정액을 셈하지 않는다. */
    @ColumnInfo(name = "billing_day")
    val billingDay: Int? = null,
    /** 이용 기간 시작일. null 이면 1일(전월 1일 ~ 말일). */
    @ColumnInfo(name = "statement_start_day")
    val statementStartDay: Int? = null,
    /** 다음 결제일(epoch day). 쿼리는 비워 두고 저장소가 채운다. */
    @ColumnInfo(name = "billing_payment_day")
    val billingPaymentDay: Long? = null,
    /** 다음 결제일에 낼 금액. 그 이용 기간의 지출에서 환불을 뺀 값이다. 쿼리는 0을 주고 저장소가 채운다. */
    @ColumnInfo(name = "billing_amount")
    val billingAmount: Long = 0L,
    /** 체크카드의 연결 계좌. 있으면 이 카드 잔액은 0이고 쓴 돈은 그 계좌에서 빠진다. */
    @ColumnInfo(name = "linked_account_id")
    val linkedAccountId: Long? = null,
    @ColumnInfo(name = "linked_account_name")
    val linkedAccountName: String? = null,
    /** 이번 달에 이 자산으로 쓴 돈(환불 뺀 값). */
    @ColumnInfo(name = "month_spend")
    val monthSpend: Long = 0L,
    /** 신용카드 결제 계좌. 결제 창에 미리 채운다. */
    @ColumnInfo(name = "payment_account_id")
    val paymentAccountId: Long? = null,
    /** 실적 기간을 결제 이용 기간과 따로 세는지. */
    @ColumnInfo(name = "performance_own_start")
    val performanceOwnStart: Boolean = false,
    @ColumnInfo(name = "discount_rules")
    val discountRules: String? = null,
) {
    val discounts: List<DiscountRule> get() = DiscountRule.decode(discountRules)

    /**
     * 실제로 매월 실적을 세기 시작하는 날. 결제일 있는 신용카드는 따로 정하지 않았으면 결제 이용 기간 시작일을 따른다.
     * 실적 셈과 화면의 실적 기간은 모두 이 값을 쓴다.
     */
    val performanceCycleStartDay: Int?
        get() = if (type.isCredit && billingDay != null && !performanceOwnStart && performancePeriod == PeriodUnit.MONTH) {
            statementStartDay ?: 1
        } else {
            performanceStartDay
        }

    /** 결제일을 적은 신용카드인지. */
    val hasBilling: Boolean get() = type.isCredit && billingDay != null

    /** 다음 결제일. 결제일을 안 적었으면 null. */
    val billingPaymentDate: LocalDate? get() = billingPaymentDay?.let(LocalDate::ofEpochDay)

    /** 1일이 아닌 날에 시작하는 매월 실적이면 그 날. "15일 기준"처럼 막대 아래에 적는다. */
    val performanceCustomStartDay: Int?
        get() = performanceCycleStartDay?.takeIf { it != 1 && performancePeriod == PeriodUnit.MONTH }

    val hasLimit: Boolean get() = limitAmount != null && limitPeriod != null

    val hasPerformance: Boolean get() = performanceTarget != null && performancePeriod != null

    /** 실적 단계. 작은 것부터. 단계를 안 쓰면 목표 하나뿐이다. */
    val performanceTiers: List<Long>
        get() {
            val first = performanceTarget ?: return emptyList()
            val steps = performanceSteps.orEmpty().split(',').mapNotNull { it.trim().toLongOrNull() }
            return (listOf(first) + steps.filter { it > first }).distinct().sorted()
        }

    val isTiered: Boolean get() = performanceTiers.size > 1

    /** 단계마다 받는 혜택. [performanceTiers] 와 같은 순서이고 길이도 같다. 적지 않은 단계는 빈 문자열. */
    val performanceTierBenefits: List<String>
        get() {
            val lines = performanceBenefits.orEmpty().split('\n')
            return performanceTiers.indices.map { lines.getOrElse(it) { "" }.trim() }
        }

    /** 혜택을 하나라도 적었는지. 안 적었으면 막대 아래에 혜택 줄을 내지 않는다. */
    val hasBenefits: Boolean get() = hasPerformance && performanceTierBenefits.any { it.isNotEmpty() }

    /** [tier] 단계(1부터)의 혜택. 0 단계(못 채움)거나 적지 않았으면 null. */
    fun benefitOf(tier: Int): String? = performanceTierBenefits.getOrNull(tier - 1)?.takeIf { it.isNotEmpty() }

    /** 지금 받는 혜택. 혜택은 지난 주기 실적으로 정해진다. */
    val currentBenefit: String? get() = benefitOf(tiersReached(performancePrev))

    /** 이번 주기에 채운 만큼 다음 주기에 받을 혜택. */
    val nextCycleBenefit: String? get() = benefitOf(tiersReached(performanceUsed))

    /** 다음 단계를 채우면 다음 주기에 받을 혜택. 다 채웠거나 적지 않았으면 null. */
    val nextTierBenefit: String? get() = benefitOf(tiersReached(performanceUsed) + 1)

    /** [amount] 로 채운 단계 수. 0 이면 1단계도 못 채웠다. */
    fun tiersReached(amount: Long): Int = performanceTiers.count { amount >= it }

    /** 다음에 채울 단계 금액. 모든 단계를 채웠으면 null. */
    val performanceNextTarget: Long? get() = performanceTiers.firstOrNull { performanceUsed < it }

    /** 다음 단계까지 더 써야 하는 금액. 다 채웠으면 0. */
    val performanceRemaining: Long get() = performanceNextTarget?.let { it - performanceUsed } ?: 0L

    /** 모든 단계를 채웠는지. 단계가 하나면 그 목표를 채웠는지와 같다. */
    val performanceAchieved: Boolean get() = hasPerformance && performanceNextTarget == null

    /** 지난 주기에 1단계라도 채웠는지. 그러면 이번 주기에 혜택을 받는다. */
    val performancePrevAchieved: Boolean
        get() = hasPerformance && performancePrev >= (performanceTiers.firstOrNull() ?: 0L)

    val performancePeriodLabel: String
        get() = when (performancePeriod) {
            PeriodUnit.YEAR -> "올해"
            PeriodUnit.MONTH, null -> "이번 달"
        }

    val performancePrevLabel: String
        get() = when (performancePeriod) {
            PeriodUnit.YEAR -> "작년"
            PeriodUnit.MONTH, null -> "지난달"
        }

    val performanceNextLabel: String
        get() = when (performancePeriod) {
            PeriodUnit.YEAR -> "내년"
            PeriodUnit.MONTH, null -> "다음 달"
        }

    val isTopLevel: Boolean get() = parentId == null

    /** 음수면 초과한 금액이다. */
    val limitRemaining: Long get() = (limitAmount ?: 0L) - limitUsed

    val limitRatio: Float
        get() = limitAmount?.takeIf { it > 0 }?.let { (limitUsed.toDouble() / it).toFloat() } ?: 0f

    /** "올해" / "이번 달". 막대 옆에 무엇의 사용액인지 늘 같이 적는다. */
    val limitPeriodLabel: String
        get() = when (limitPeriod) {
            PeriodUnit.YEAR -> "올해"
            PeriodUnit.MONTH, null -> "이번 달"
        }
}

/** 실적 자산 하나의 하루 실적. 주기별로 묶기 전 단계다. */
data class PerformanceDay(
    @ColumnInfo(name = "account_id")
    val accountId: Long,
    @ColumnInfo(name = "date_epoch_day")
    val epochDay: Long,
    val amount: Long,
)
