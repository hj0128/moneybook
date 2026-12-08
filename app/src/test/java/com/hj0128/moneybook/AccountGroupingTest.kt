package com.hj0128.moneybook

import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountType
import com.hj0128.moneybook.ui.account.groupAccountsForList
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountGroupingTest {

    private fun acc(id: Long, type: AccountType, linked: Long? = null) = AccountBalance(
        id = id, name = "a$id", type = type, colorArgb = 0, balance = 0, linkedAccountId = linked,
    )

    @Test
    fun `종류별로 묶고 체크카드는 연결 계좌 밑에 붙는다`() {
        val list = listOf(
            acc(1, AccountType.CARD),
            acc(2, AccountType.POINT),
            acc(3, AccountType.CHECK_CARD, linked = 5),
            acc(4, AccountType.CASH),
            acc(5, AccountType.BANK),
            acc(6, AccountType.BANK),
            acc(7, AccountType.CHECK_CARD),
        )

        val result = groupAccountsForList(list)

        assertEquals(listOf(4L, 5L, 3L, 6L, 1L, 7L, 2L), result.map { it.account.id })
        assertEquals(listOf(3L), result.filter { it.nested }.map { it.account.id })
    }

    @Test
    fun `연결 계좌가 목록에 없으면 카드 묶음에 남는다`() {
        val result = groupAccountsForList(listOf(acc(3, AccountType.CHECK_CARD, linked = 99), acc(1, AccountType.CARD)))

        assertEquals(listOf(3L, 1L), result.map { it.account.id })
        assertEquals(false, result.any { it.nested })
    }
}
