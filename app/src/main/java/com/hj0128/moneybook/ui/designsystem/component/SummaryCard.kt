package com.hj0128.moneybook.ui.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.hj0128.moneybook.ui.designsystem.preview.PreviewSurface
import com.hj0128.moneybook.ui.designsystem.preview.ThemePreviews
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.ui.designsystem.theme.moneyHero
import com.hj0128.moneybook.ui.designsystem.theme.moneyTitle
import com.hj0128.moneybook.util.formatSignedWon
import com.hj0128.moneybook.util.formatWon

/**
 * 기간 요약 카드. 위에 합계를 크게, 아래에 수입·지출을 나란히 둔다.
 *
 * 세 값을 같은 크기로 늘어놓으면 눈이 어디부터 읽을지 모른다. "이번 달 얼마 남았나"가 가장 먼저 궁금한 값이라
 * 합계를 가장 크게 둔다. 금융 앱 첫 화면이 대개 이 모양이라 처음 보는 사람도 바로 읽는다.
 */
@Composable
fun SummaryCard(
    income: Long,
    expense: Long,
    net: Long,
    modifier: Modifier = Modifier,
    netLabel: String = "합계",
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen, vertical = Spacing.s)
            .semantics(mergeDescendants = true) {
                contentDescription = "$netLabel ${net.formatSignedWon()}, 수입 ${income.formatWon()}, 지출 ${expense.formatWon()}"
            },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.l)) {
            Text(
                text = netLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = net.formatSignedWon(),
                style = MaterialTheme.typography.moneyHero,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Spacer(Modifier.height(Spacing.m))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                SummaryPart("수입", income, MoneyTone.INCOME, Modifier.weight(1f))
                SummaryPart("지출", expense, MoneyTone.EXPENSE, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SummaryPart(label: String, amount: Long, tone: MoneyTone, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MoneyText(amount = amount, tone = tone, signed = false, style = MaterialTheme.typography.moneyTitle)
    }
}

@ThemePreviews
@Composable
private fun SummaryCardPreview() {
    PreviewSurface {
        SummaryCard(income = 3_200_000, expense = 1_845_300, net = 1_354_700)
    }
}
