package com.hj0128.moneybook.ui.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.ui.designsystem.preview.PreviewSurface
import com.hj0128.moneybook.ui.designsystem.preview.ThemePreviews
import com.hj0128.moneybook.ui.designsystem.theme.LocalLedgerColors
import com.hj0128.moneybook.ui.designsystem.theme.moneyRow
import com.hj0128.moneybook.util.formatWon

/** 금액이 어떤 돈인지. 색과 부호가 이것으로 정해진다. */
enum class MoneyTone { INCOME, EXPENSE, TRANSFER, NEUTRAL }

val TransactionType.tone: MoneyTone
    get() = when (this) {
        TransactionType.INCOME -> MoneyTone.INCOME
        TransactionType.EXPENSE -> MoneyTone.EXPENSE
        TransactionType.TRANSFER -> MoneyTone.TRANSFER
    }

@Composable
fun MoneyTone.color(): Color {
    val ledgerColors = LocalLedgerColors.current
    return when (this) {
        MoneyTone.INCOME -> ledgerColors.income
        MoneyTone.EXPENSE -> ledgerColors.expense
        MoneyTone.TRANSFER -> ledgerColors.transfer
        MoneyTone.NEUTRAL -> MaterialTheme.colorScheme.onSurface
    }
}

/**
 * 금액 한 칸. 부호와 색을 함께 붙인다.
 *
 * 색만으로 수입·지출을 가르면 색을 구별하기 어려운 사람은 알 수 없다. 그래서 [signed] 면 +/- 도 붙인다.
 * 이체는 늘지도 줄지도 않은 돈이라 부호가 없다.
 * 글자는 숫자 폭이 고정된 금액 글자를 쓴다. 목록에서 금액의 오른쪽 끝이 줄 맞는다.
 */
@Composable
fun MoneyText(
    amount: Long,
    tone: MoneyTone,
    modifier: Modifier = Modifier,
    signed: Boolean = true,
    style: TextStyle = MaterialTheme.typography.moneyRow,
    textAlign: TextAlign? = null,
) {
    val sign = when {
        !signed -> ""
        tone == MoneyTone.INCOME -> "+"
        tone == MoneyTone.EXPENSE -> "-"
        else -> ""
    }
    Text(
        text = "$sign${amount.formatWon()}",
        style = style,
        color = tone.color(),
        maxLines = 1,
        textAlign = textAlign,
        modifier = modifier,
    )
}

@ThemePreviews
@Composable
private fun MoneyTextPreview() {
    PreviewSurface {
        Column {
            MoneyText(3_200_000, MoneyTone.INCOME)
            MoneyText(12_000, MoneyTone.EXPENSE)
            MoneyText(500_000, MoneyTone.TRANSFER)
        }
    }
}
