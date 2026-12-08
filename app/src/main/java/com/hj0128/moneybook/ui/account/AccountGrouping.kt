package com.hj0128.moneybook.ui.account

import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountType

/** 자산 목록의 한 줄. [nested] 면 바로 위 계좌에 딸린 체크카드라 들여 쓴다. */
data class AccountListItem(val account: AccountBalance, val nested: Boolean = false)

/**
 * 자산 목록을 종류별로 묶는다: 현금 → 계좌 → 카드 → 포인트.
 *
 * 체크카드는 연결 계좌 바로 밑에 붙여 한 세트로 보인다. 연결 계좌가 없거나 목록에 없으면 카드 묶음에 들어간다.
 * 묶음 안에서는 사용자가 정한 순서([accounts] 순서)를 그대로 따른다.
 */
fun groupAccountsForList(accounts: List<AccountBalance>): List<AccountListItem> {
    val ids = accounts.mapTo(HashSet()) { it.id }
    val banks = accounts.filter { it.type == AccountType.BANK }
    val bankIds = banks.mapTo(HashSet()) { it.id }
    fun attached(card: AccountBalance) =
        card.type == AccountType.CHECK_CARD && card.linkedAccountId?.let { it in bankIds && it in ids } == true
    val checkByBank = accounts.filter(::attached).groupBy { it.linkedAccountId }

    return buildList {
        accounts.filter { it.type == AccountType.CASH }.forEach { add(AccountListItem(it)) }
        banks.forEach { bank ->
            add(AccountListItem(bank))
            checkByBank[bank.id].orEmpty().forEach { add(AccountListItem(it, nested = true)) }
        }
        accounts.filter { it.type.isCard && !attached(it) }.forEach { add(AccountListItem(it)) }
        accounts.filter { it.type == AccountType.POINT }.forEach { add(AccountListItem(it)) }
        // 앞으로 종류가 늘어도 빠지는 줄이 없게, 어디에도 안 든 것은 맨 끝에 둔다.
        val placed = mapTo(HashSet()) { it.account.id }
        accounts.filter { it.id !in placed }.forEach { add(AccountListItem(it)) }
    }
}
