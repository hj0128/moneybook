package com.hj0128.moneybook.data.model

import androidx.room.ColumnInfo
import androidx.room.Embedded

/**
 * 자산 상세의 내역 한 줄. 이 자산으로 들어온 돈인지([incoming]) 나간 돈인지를 함께 읽는다.
 *
 * 이체는 종류만으로는 방향을 알 수 없다. 월급 통장 → 적금 통장 이체는 월급 통장에서는 나간 돈이고
 * 적금 통장에서는 들어온 돈이다.
 */
data class AccountEntry(
    @Embedded val detail: TransactionDetail,
    @ColumnInfo(name = "incoming") val incoming: Boolean,
)
