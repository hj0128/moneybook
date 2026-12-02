package com.hj0128.moneybook.data.model

/**
 * 거래 종류.
 *
 * TRANSFER(계좌 이체)는 처음부터 넣어둔다. 나중에 추가하면 통계/합계 로직을 전부 손봐야 한다.
 * 이체는 수입도 지출도 아니므로 월 합계 계산에서 제외된다.
 */
enum class TransactionType {
    INCOME,
    EXPENSE,
    TRANSFER;

    val label: String
        get() = when (this) {
            INCOME -> "수입"
            EXPENSE -> "지출"
            TRANSFER -> "이체"
        }

    /**
     * 자산 칸을 부르는 이름. 같은 칸이라도 종류에 따라 다르다.
     * 수입에 "결제수단"이라고 써 두면 무엇을 고르라는 건지 알 수 없다.
     */
    val accountLabel: String
        get() = if (this == INCOME) "입금 자산" else "결제수단"
}

/**
 * 자산 종류.
 *
 * CARD 는 신용카드다. 예전에는 카드 한 가지였는데, 결제일에 몰아서 빠져나가는 신용카드와
 * 통장에서 바로 빠지는 체크카드는 챙길 것이 달라 나눴다. 이미 저장된 CARD 는 그대로 신용카드가 된다.
 */
enum class AccountType {
    CASH,
    BANK,
    CARD,
    CHECK_CARD;

    val label: String
        get() = when (this) {
            CASH -> "현금"
            BANK -> "은행"
            CARD -> "신용카드"
            CHECK_CARD -> "체크카드"
        }

    /** 종류 고르는 버튼용 짧은 이름. 네 칸에 "신용카드"를 다 적으면 글자가 잘린다. */
    val shortLabel: String
        get() = when (this) {
            CASH -> "현금"
            BANK -> "은행"
            CARD -> "신용"
            CHECK_CARD -> "체크"
        }

    /** 결제일에 몰아서 내는 카드인지. 결제일·결제 예정액은 이 종류에만 있다. */
    val isCredit: Boolean get() = this == CARD
}
