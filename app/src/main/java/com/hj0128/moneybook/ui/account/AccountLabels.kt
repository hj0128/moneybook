package com.hj0128.moneybook.ui.account

import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.util.formatWon

/**
 * 자산 이름 아래 한 줄. "계좌 · 3,906,600원".
 * 연결 계좌가 있는 체크카드는 자기 잔액이 없어서(0원) 잔액 대신 어디서 빠지는지 적는다. "체크카드 · 월급 통장".
 * 자산 관리와 입력 화면의 결제수단 고르기가 같은 말을 쓴다.
 */
fun AccountBalance.typeAndBalance(): String =
    linkedAccountName?.let { "${type.label} · $it" } ?: "${type.label} · ${balance.formatWon()}"
