package com.hj0128.moneybook.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.hj0128.moneybook.data.model.AccountType
import com.hj0128.moneybook.data.model.PeriodUnit

/**
 * 자산(현금, 국민은행, 신한카드 ...).
 *
 * 카테고리처럼 상위 아래에 하위를 둘 수 있다(체크카드 > A카드/B카드). 2뎁스까지만 쓴다.
 * 카드마다 실적·한도가 따로라 카드를 한 장씩 자산으로 만들어야 하는데, 그러면 "체크카드로 얼마 썼지"를
 * 손으로 더해야 한다. 상위 아래에 모으면 합계로 보인다.
 */
@Entity(
    tableName = "accounts",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["parent_id"],
            // 상위가 사라지면 하위는 상위로 올라온다. 지워지는 것보다 낫다(카테고리와 같다).
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("parent_id")],
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val type: AccountType,
    /** 앱 사용 시작 시점의 잔액(원). 현재 잔액은 거래를 누적해 계산한다. */
    @ColumnInfo(name = "initial_balance")
    val initialBalance: Long = 0L,
    /**
     * 선택 화면에서 쓰는 색상 (ARGB).
     *
     * 종류(현금/은행/카드)가 아니라 자산 하나하나에 붙는다. 종류로 색을 정하면
     * 은행 계좌를 둘 만들었을 때 둘이 같은 색이 되어 구분이 안 된다.
     */
    @ColumnInfo(name = "color_argb")
    val colorArgb: Int,
    /** 같은 부모 아래에서의 순서. 상위끼리, 같은 상위의 하위끼리 따로 매긴다(카테고리와 같다). */
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    /**
     * 사용 한도(원). 복지포인트처럼 주기마다 쓸 수 있는 금액이 정해진 결제수단에만 둔다.
     *
     * 잔액으로 대신하지 않는 이유: 잔액은 해가 바뀌어도 저절로 채워지지 않아 매년 손으로
     * 맞춰야 한다. 한도는 주기만 정해 두면 사용액이 달력 기준으로 알아서 0부터 다시 센다.
     */
    @ColumnInfo(name = "limit_amount")
    val limitAmount: Long? = null,
    /** 한도가 다시 차는 주기. 달력 기준(매월 1일 / 매년 1월 1일)이다. [limitAmount] 와 함께 있거나 함께 없다. */
    @ColumnInfo(name = "limit_period")
    val limitPeriod: PeriodUnit? = null,
    /** 상위 자산이면 null, 하위 자산이면 부모 자산 id. */
    @ColumnInfo(name = "parent_id")
    val parentId: Long? = null,
    /**
     * 실적 목표(원). 카드 혜택을 받으려고 주기마다 채워야 하는 사용액이다.
     *
     * 한도와 방향이 반대라(넘기지 말 것 / 채울 것) 칸을 따로 둔다. 한 카드에 둘 다 있을 수 있다.
     */
    @ColumnInfo(name = "performance_target")
    val performanceTarget: Long? = null,
    /** 실적을 세는 주기. 달력 기준이다. [performanceTarget] 와 함께 있거나 함께 없다. */
    @ColumnInfo(name = "performance_period")
    val performancePeriod: PeriodUnit? = null,
    /**
     * 1단계([performanceTarget]) 위의 실적 단계. "700000,1000000"처럼 작은 것부터 쉼표로 잇는다. 없으면 null.
     *
     * 카드 혜택은 "30만원 이상 5%, 70만원 이상 10%"처럼 단계로 나뉘는 일이 많다.
     * 1단계는 원래 칸에 그대로 두어, 단계를 안 쓰는 카드와 실적 셈 쿼리는 바뀌지 않는다.
     * 목록 변환기를 두지 않은 이유: Room 은 List<Long> 변환기가 있으면 `IN (:ids)` 인자까지 그걸로 바꾼다.
     */
    @ColumnInfo(name = "performance_steps")
    val performanceSteps: String? = null,
    /**
     * 매월 실적을 세기 시작하는 날(1~31). null 이면 1일, 곧 달력 기준이다.
     * "매월 15일 ~ 다음 달 14일"처럼 세는 카드용. 그 달에 그 날이 없으면 그 달 마지막 날부터 센다.
     */
    @ColumnInfo(name = "performance_start_day")
    val performanceStartDay: Int? = null,
    /**
     * 실적 단계마다 받는 혜택. 단계 순서대로 한 줄씩("통신비 1만원 할인\n10% 청구 할인").
     * 혜택을 적지 않은 단계는 빈 줄이다. 아무것도 안 적었으면 null.
     */
    @ColumnInfo(name = "performance_benefits")
    val performanceBenefits: String? = null,
    /** 신용카드 결제일(1~31). 그 달에 그 날이 없으면 마지막 날이다. 적지 않았으면 null. */
    @ColumnInfo(name = "billing_day")
    val billingDay: Int? = null,
    /**
     * 이용 기간이 시작하는 날(1~31). "전월 N일 ~ 이번 달 N-1일" 쓴 돈을 결제일에 낸다.
     * 1(또는 null)이면 전월 1일 ~ 전월 말일이다. 그 기간이 결제일보다 늦게 끝나면 한 달 앞 기간을 낸다.
     */
    @ColumnInfo(name = "statement_start_day")
    val statementStartDay: Int? = null,
    /**
     * 체크카드가 돈을 빼 가는 계좌. 이 카드로 쓴 돈은 그 계좌 잔액에서 빠지고, 카드 자체 잔액은 0이다.
     * 외래키를 두지 않는다(SQLite 는 있는 표에 외래키를 더할 수 없다). 계좌를 지우면 저장소가 비운다.
     */
    @ColumnInfo(name = "linked_account_id")
    val linkedAccountId: Long? = null,
    /**
     * 신용카드 결제 계좌. 결제일에 "결제 완료"를 누르면 이 계좌가 미리 채워진다(바꾸거나 나눌 수 있다).
     * 연결 계좌처럼 외래키는 두지 않고, 계좌를 지우면 저장소가 비운다.
     */
    @ColumnInfo(name = "payment_account_id")
    val paymentAccountId: Long? = null,
    /**
     * 결제일 있는 신용카드의 매월 실적을 결제 이용 기간과 따로 셀지. 기본은 꺼짐(이용 기간을 그대로 따른다).
     * 켰을 때만 [performanceStartDay] 를 쓴다. 대부분 카드는 실적과 결제 기간이 같아 두 번 적게 하지 않는다.
     */
    @ColumnInfo(name = "performance_own_start", defaultValue = "0")
    val performanceOwnStart: Boolean = false,
    /** 자동 할인 규칙. [com.hj0128.moneybook.data.model.DiscountRule.encode] 형식. 없으면 null. */
    @ColumnInfo(name = "discount_rules")
    val discountRules: String? = null,
    /**
     * 이 자산을 만든 가계부. 자산은 모든 가계부가 함께 쓰지만, 자산 탭을 가계부별로 볼 때
     * 아직 아무 가계부에서도 안 쓴 자산은 만든 가계부에만 보인다.
     */
    @ColumnInfo(name = "book_id", defaultValue = "1")
    val bookId: Long = 1L,
) {
    val isTopLevel: Boolean get() = parentId == null
}
