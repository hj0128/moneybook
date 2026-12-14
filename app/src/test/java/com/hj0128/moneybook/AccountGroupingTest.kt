package com.hj0128.moneybook

import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountType
import com.hj0128.moneybook.ui.account.groupAccountSections
import com.hj0128.moneybook.ui.account.groupAccountsForList
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountGroupingTest {

    private fun acc(id: Long, type: AccountType, linked: Long? = null, balance: Long = 0) = AccountBalance(
        id = id, name = "a$id", type = type, colorArgb = 0, balance = balance, linkedAccountId = linked,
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

    @Test
    fun `묶음마다 이름과 합계가 붙고 빈 묶음은 빠진다`() {
        val sections = groupAccountSections(
            listOf(
                acc(1, AccountType.CARD, balance = -300),
                acc(2, AccountType.BANK, balance = 1_000),
                acc(3, AccountType.CHECK_CARD, linked = 2),
                acc(4, AccountType.BANK, balance = 500),
            ),
        )

        assertEquals(listOf("계좌", "카드"), sections.map { it.label })
        assertEquals(listOf(2L, 3L, 4L), sections[0].items.map { it.account.id })
        assertEquals(1_500L, sections[0].total)
        assertEquals(-300L, sections[1].total)
    }
}
