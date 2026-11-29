package com.hj0128.moneybook.ui.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.twotone.Redeem
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.ui.designsystem.theme.LocalLedgerColors
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.util.formatWon

/**
 * 한도 사용 막대. "올해 한도 620,000 / 1,000,000원 · 380,000원 남음".
 *
 * 한도·실적·예산은 모두 "[기간] [무엇] 쓴 돈 / 기준 · 남음|초과|달성" 한 가지 틀로 적는다.
 * 셋이 화면마다 "남은 X", "X 더", "X 모자람"처럼 다르게 쓰이면 같은 뜻인지 매번 다시 읽어야 한다.
 *
 * 자산 관리, 결제수단별 목록, 결제수단 상세가 같은 모양을 쓴다. 어디서 보든 같은 숫자가
 * 같은 자리에 있어야 "아까 본 그 막대"로 알아본다.
 *
 * 막대 색은 자산 색이고, 넘기면 지출 색(빨강)으로 바뀐다. 넘긴 걸 색으로 먼저 알아채야 한다.
 */
@Composable
fun LimitGauge(
    account: AccountBalance,
    modifier: Modifier = Modifier,
    showName: Boolean = false,
) {
    val limit = account.limitAmount ?: return
    UsageGauge(
        periodLabel = "${account.limitPeriodLabel} 한도",
        used = account.limitUsed,
        limit = limit,
        color = Color(account.colorArgb),
        name = account.name.takeIf { showName },
        accessibilityName = account.name,
        limitWord = "한도",
        modifier = modifier,
    )
}

/**
 * 정해 둔 금액 대비 사용 막대. 결제수단 한도와 카테고리 예산이 같은 모양을 쓴다.
 * 둘 다 "얼마 중 얼마 썼고 얼마 남았나"라서 다르게 생기면 같은 것을 두 번 읽는 법을 익혀야 한다.
 */
@Composable
fun UsageGauge(
    periodLabel: String,
    used: Long,
    limit: Long,
    color: Color,
    modifier: Modifier = Modifier,
    name: String? = null,
    accessibilityName: String = name.orEmpty(),
    limitWord: String = "예산",
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val remaining = limit - used
    val over = remaining < 0
    val ledgerColors = LocalLedgerColors.current
    val barColor = if (over) ledgerColors.expense else color
    val remainingText = remainingWord(remaining)

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$accessibilityName $periodLabel " +
                "${used.formatWon()} 사용, $limitWord ${limit.formatWon()}, $remainingText"
        },
    ) {
        // 폭이 모자라면 "X원 남음"을 아랫줄로 내린다. 왼쪽을 줄이면 예산 금액이 "…"로 잘리고,
        // 오른쪽을 두 줄로 깨면 숫자가 반으로 갈려 읽을 수 없다.
        WrapTrailing(gap = 8.dp) {
            Row(verticalAlignment = Alignment.Bottom) {
                if (name != null) {
                    Text(
                        text = "$name ",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
                // 기간이 화면 위에 이미 적혀 있는 곳은 빈 값을 넘긴다.
                if (periodLabel.isNotEmpty()) {
                    Text(
                        text = "$periodLabel ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = used.formatWon(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = " / ${limit.formatWon()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = remainingText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (over) ledgerColors.expense else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        if (over) {
            OverLimitBar(used = used, limit = limit, overColor = barColor, word = limitWord)
        } else {
            Box(
                modifier = Modifier
                    .padding(vertical = 3.dp)
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(trackColor),
            ) {
                val fraction = if (limit > 0L) (used.toDouble() / limit).toFloat().coerceIn(0f, 1f) else 0f
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedFraction(fraction))
                            .height(8.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(barColor),
                    )
                }
            }
        }
    }
}

/**
 * 넘긴 막대. 막대 전체가 쓴 돈이고, 그 안에서 예산(한도)이 어디까지였는지 보여준다.
 *
 * 넘겨도 막대를 꽉 찬 빨강 하나로 그리면 10% 넘긴 것과 세 배 쓴 것이 똑같이 보인다.
 * 그래서 한 색(지출 빨강) 안에서 예산까지는 옅게, 넘긴 만큼은 진하게 칠하고 둘 사이를 얇은 틈으로 가른다.
 * 색을 둘(카테고리 색 + 빨강)로 나누면 서로 부딪혀 눈이 아프고, 굵은 눈금은 손잡이처럼 보여 끌어야 할 것 같다.
 * 틈 바로 아래 "예산 37%"를 적어 쓴 돈 중 예산이 어디까지였는지 숫자로도 읽게 한다.
 */
@Composable
private fun OverLimitBar(used: Long, limit: Long, overColor: Color, word: String) {
    // 예산 0원이면 쓴 돈 전부가 넘긴 돈이다.
    val target = if (used > 0L) (limit.toDouble() / used).toFloat() else 0f
    val limitFraction = animatedFraction(target)
    val percent = (target * 100).toInt()
    Column {
        Row(
            modifier = Modifier
                .padding(vertical = 3.dp)
                .fillMaxWidth()
                .height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (limitFraction > 0.01f) {
                Box(
                    modifier = Modifier
                        .weight(limitFraction)
                        .fillMaxHeight()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(overColor.copy(alpha = 0.3f)),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f - limitFraction.coerceAtMost(0.99f))
                    .fillMaxHeight()
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(overColor),
            )
        }
        if (target > 0f) {
            AtFraction(fraction = limitFraction) {
                Text(
                    text = "$word $percent%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** [content] 의 가운데를 폭의 [fraction] 자리에 둔다. 양 끝을 넘으면 안쪽으로 밀어 잘리지 않게 한다. */
@Composable
private fun AtFraction(fraction: Float, content: @Composable () -> Unit) {
    Layout(content = content, modifier = Modifier.fillMaxWidth()) { measurables, constraints ->
        val child = measurables.single().measure(constraints.copy(minWidth = 0))
        val width = constraints.maxWidth
        val x = (width * fraction - child.width / 2f).toInt().coerceIn(0, (width - child.width).coerceAtLeast(0))
        layout(width, child.height) { child.placeRelative(x, 0) }
    }
}

/**
 * 실적 막대. "이번 달 실적 180,000 / 300,000원 · 120,000원 남음" 한 줄과 막대.
 *
 * 한도 막대와 같은 자리에 같은 순서로 숫자를 놓는다. 다만 한도는 남은 금액이 줄어드는 게
 * 좋은 소식이 아니고 실적은 막대가 차는 게 좋은 소식이라, 넘겨도 빨갛게 바꾸지 않고 "달성"으로 적는다.
 *
 * 혜택은 막대 아래에 적지 않는다. 한 번 등록하면 바뀌지 않는 내용이라 목록마다 되풀이하면 줄만 늘어난다.
 * 카드에 들어가면 맨 위 [BenefitCard] 에 단계별로 모아 보여준다.
 */
@Composable
fun PerformanceGauge(
    account: AccountBalance,
    modifier: Modifier = Modifier,
    // 목록에서는 "1단계 달성 · 129,400원 남음"을 빼고 막대만 둔다. 카드에 들어가면 함께 보여준다.
    showProgress: Boolean = true,
) {
    if (!account.hasPerformance) return
    val tiers = account.performanceTiers
    val used = account.performanceUsed
    val achieved = account.performanceAchieved
    // 분모는 다음에 채울 단계다. 다 채웠으면 맨 위 단계. 막대 길이는 맨 위 단계에 맞춘다.
    val target = account.performanceNextTarget ?: tiers.last()
    val top = tiers.last()
    val doneColor = MaterialTheme.colorScheme.primary
    val rightText = performanceProgressWord(account)
    // 1일이 아닌 날부터 세면 "이번 달"이 달력의 이번 달과 다르다. 어느 날부터인지 붙인다.
    val periodLabel = account.performancePeriodLabel +
        account.performanceCustomStartDay?.let { "(${it}일~)" }.orEmpty()

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "${account.name} $periodLabel 실적 " +
                "${used.formatWon()}, 목표 ${target.formatWon()}, $rightText"
        },
    ) {
        val heading: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "$periodLabel 실적 ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = used.formatWon(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = " / ${target.formatWon()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showProgress) {
            // 한 줄에 다 들어가지 않으면 오른쪽 말을 아랫줄로 내린다. 목표 금액을 "700,00…"처럼 자르면 안 된다.
            WrapTrailing(gap = 8.dp) {
                heading()
                Text(
                    text = rightText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (achieved) doneColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        } else {
            heading()
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            val fraction = (used.toDouble() / top).toFloat().coerceIn(0f, 1f)
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction(fraction))
                        .height(8.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(if (achieved) doneColor else Color(account.colorArgb)),
                )
            }
            // 중간 단계 자리에 눈금. 막대가 어디까지 차면 다음 혜택인지 보인다.
            tiers.dropLast(1).forEach { tier ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth((tier.toDouble() / top).toFloat())
                        .height(8.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(8.dp)
                            .background(MaterialTheme.colorScheme.surface),
                    )
                }
            }
        }
    }
}

/** 혜택 상자의 한 줄. [reached] 는 이번 실적으로 이 단계를 채웠는지. */
data class BenefitLine(val tier: Int, val amount: Long, val benefit: String, val reached: Boolean)

/** 혜택을 적은 단계만 순서대로. 혜택을 하나도 안 적었으면 비어 있다. */
fun benefitLines(account: AccountBalance): List<BenefitLine> {
    if (!account.hasBenefits) return emptyList()
    val reached = account.tiersReached(account.performanceUsed)
    return account.performanceTiers.mapIndexedNotNull { index, amount ->
        account.performanceTierBenefits[index].takeIf { it.isNotEmpty() }?.let {
            BenefitLine(tier = index + 1, amount = amount, benefit = it, reached = index < reached)
        }
    }
}

/**
 * 카드 혜택 상자. 카드에 들어가면 맨 위에 둔다.
 *
 * "300,000원 이상 · 통신비 1만원 할인"처럼 단계마다 한 줄. 이번 실적으로 채운 단계는 체크로 표시한다.
 * 이번 달·다음 달 혜택을 나눠 적지 않는다. 등록한 혜택은 그대로이고, 얼마나 채웠는지는 체크로 충분하다.
 */
@Composable
fun BenefitCard(
    account: AccountBalance,
    modifier: Modifier = Modifier,
) {
    val lines = benefitLines(account)
    if (lines.isEmpty()) return
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(Spacing.l)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.TwoTone.Redeem, BadgeColors.orange, size = 32.dp)
                Spacer(Modifier.width(Spacing.s))
                Text(text = "혜택", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(Spacing.s))
            lines.forEach { line ->
                Row(
                    modifier = Modifier
                        .padding(vertical = Spacing.xs)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${line.amount.formatWon()} 이상 ${line.benefit}" +
                                if (line.reached) ", 채움" else ""
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (line.reached) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (line.reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(Spacing.s))
                    Text(
                        text = "${line.amount.formatWon()} 이상",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(Spacing.s))
                    Text(
                        text = line.benefit,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (line.reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * 두 칸을 한 줄에 놓되, 둘 다 들어가지 않으면 두 번째 칸을 아랫줄 왼쪽으로 내린다.
 * 한 줄일 때는 첫 칸은 왼쪽, 두 번째 칸은 오른쪽 끝에 붙이고 아래쪽을 맞춘다.
 */
@Composable
private fun WrapTrailing(
    gap: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        require(measurables.size == 2)
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val lead = measurables[0].measure(loose)
        val trail = measurables[1].measure(loose)
        val width = constraints.maxWidth
        val gapPx = gap.roundToPx()
        if (lead.width + gapPx + trail.width <= width) {
            val height = maxOf(lead.height, trail.height)
            layout(width, height) {
                lead.placeRelative(0, height - lead.height)
                trail.placeRelative(width - trail.width, height - trail.height)
            }
        } else {
            layout(width, lead.height + trail.height) {
                lead.placeRelative(0, 0)
                trail.placeRelative(0, lead.height)
            }
        }
    }
}

/**
 * 지난 실적 한 마디. "달성" / "1단계 달성" / "미달"([withShortfall] 이면 "90,000원 미달").
 * 단계가 있으면 몇 단계인지가 곧 이번 혜택이라 "달성" 대신 단계를 적는다.
 */
fun performancePrevWord(account: AccountBalance, withShortfall: Boolean = false): String {
    val reached = account.tiersReached(account.performancePrev)
    return when {
        reached > 0 && account.isTiered -> "${reached}단계 달성"
        reached > 0 -> "달성"
        withShortfall -> "${((account.performanceTiers.firstOrNull() ?: 0L) - account.performancePrev).formatWon()} 미달"
        else -> "미달"
    }
}

/**
 * 이번 실적 한 마디. "120,000원 남음" / "달성".
 * 단계가 있으면 채운 단계를 앞에 붙인다: "1단계 달성 · 180,000원 남음"(다음 단계까지) / "2단계 달성".
 */
fun performanceProgressWord(account: AccountBalance): String {
    val reached = account.tiersReached(account.performanceUsed)
    return when {
        account.performanceAchieved -> if (account.isTiered) "${reached}단계 달성" else "달성"
        reached > 0 -> "${reached}단계 달성 · ${remainingWord(account.performanceRemaining)}"
        else -> remainingWord(account.performanceRemaining)
    }
}

/** 남은 금액 한 마디. 0보다 작으면 넘긴 것이다. 한도·실적·예산이 모두 이 말을 쓴다. */
fun remainingWord(remaining: Long): String =
    if (remaining < 0) "${(-remaining).formatWon()} 초과" else "${remaining.formatWon()} 남음"

/** 한 줄 요약. "올해 한도 380,000원 남음" / "올해 한도 120,000원 초과". */
fun limitSummary(account: AccountBalance): String =
    "${account.limitPeriodLabel} 한도 ${remainingWord(account.limitRemaining)}"

/** 한 줄 요약. "이번 달 실적 30,000원 남음" / "이번 달 실적 달성" / "이번 달 실적 1단계 달성 · 180,000원 남음". */
fun performanceSummary(account: AccountBalance): String =
    "${account.performancePeriodLabel} 실적 ${performanceProgressWord(account)}"
