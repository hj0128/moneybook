package com.hj0128.moneybook.ui.account

import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountType

/** 자산 목록의 한 줄. [nested] 면 바로 위 계좌에 딸린 체크카드라 들여 쓴다. */
data class AccountListItem(val account: AccountBalance, val nested: Boolean = false)

/**
 * 자산 목록의 한 묶음. 머리줄에 [label] 과 [total] 이 온다.
 * 연결 계좌가 있는 체크카드는 잔액이 0이라 더해도 바뀌지 않으니, 묶음 합계를 다 더하면 순자산이 된다.
 */
data class AccountSection(val label: String, val items: List<AccountListItem>) {
    val total: Long get() = items.sumOf { it.account.balance }
}

/**
 * 자산 목록을 종류별로 묶는다: 현금 → 계좌 → 카드 → 포인트. 빈 묶음은 뺀다.
 *
 * 체크카드는 연결 계좌 바로 밑에 붙여 한 세트로 보인다. 연결 계좌가 없거나 목록에 없으면 카드 묶음에 들어간다.
 * 묶음 안에서는 사용자가 정한 순서([accounts] 순서)를 그대로 따른다.
 */
fun groupAccountSections(accounts: List<AccountBalance>): List<AccountSection> {
    val ids = accounts.mapTo(HashSet()) { it.id }
    val banks = accounts.filter { it.type == AccountType.BANK }
    val bankIds = banks.mapTo(HashSet()) { it.id }
    fun attached(card: AccountBalance) =
        card.type == AccountType.CHECK_CARD && card.linkedAccountId?.let { it in bankIds && it in ids } == true
    val checkByBank = accounts.filter(::attached).groupBy { it.linkedAccountId }

    val sections = listOf(
        AccountSection(AccountType.CASH.label, accounts.filter { it.type == AccountType.CASH }.map(::AccountListItem)),
        AccountSection(
            AccountType.BANK.label,
            banks.flatMap { bank ->
                listOf(AccountListItem(bank)) +
                    checkByBank[bank.id].orEmpty().map { AccountListItem(it, nested = true) }
            },
        ),
        AccountSection(CARD_SECTION, accounts.filter { it.type.isCard && !attached(it) }.map(::AccountListItem)),
        AccountSection(AccountType.POINT.label, accounts.filter { it.type == AccountType.POINT }.map(::AccountListItem)),
    )
    // 앞으로 종류가 늘어도 빠지는 줄이 없게, 어디에도 안 든 것은 맨 끝 묶음에 둔다.
    val placed = sections.flatMapTo(HashSet()) { s -> s.items.map { it.account.id } }
    val rest = AccountSection(OTHER_SECTION, accounts.filter { it.id !in placed }.map(::AccountListItem))
    return (sections + rest).filter { it.items.isNotEmpty() }
}

/** 묶음 머리줄 없이 줄만 차례대로. */
fun groupAccountsForList(accounts: List<AccountBalance>): List<AccountListItem> =
    groupAccountSections(accounts).flatMap { it.items }

private const val CARD_SECTION = "카드"
private const val OTHER_SECTION = "기타"
