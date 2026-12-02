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
import com.hj0128.moneybook.data.model.BillingCycle
import java.time.LocalDate
import com.hj0128.moneybook.data.model.PeriodUnit
import com.hj0128.moneybook.data.model.PerformanceCycle
import com.hj0128.moneybook.ui.designsystem.theme.LocalLedgerColors
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.ui.designsystem.theme.moneyTitle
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

    // "올해 한도"처럼 기간이 붙은 이름은 그대로, "사용"처럼 다른 말이면 기본 이름(예산·한도)을 쓴다.
    val limitLabel = if (periodLabel.endsWith(limitWord)) periodLabel else limitWord
    // 넘기면 막대가 뜻이 없다. 예산 | 사용 두 칸으로.
    if (over) {
        Column(
            modifier = modifier.semantics(mergeDescendants = true) {
                contentDescription = "$accessibilityName $periodLabel " +
                    "${used.formatWon()} 사용, $limitWord ${limit.formatWon()}, $remainingText"
            },
        ) {
            if (name != null) {
                Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1)
            }
            LimitColumns(used = used, limit = limit, word = limitLabel, overColor = ledgerColors.expense)
        }
        return
    }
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
        UsageBar(used = used, limit = limit, color = barColor, trackColor = trackColor)
    }
}

/** 예산 안에서 쓴 만큼 차오르는 막대. */
@Composable
private fun UsageBar(used: Long, limit: Long, color: Color, trackColor: Color) {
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
                    .background(color),
            )
        }
    }
}

/**
 * 예산(한도) | 사용 두 칸. 합계 카드와 같은 모양이다. 사용 아래에 남은 금액이나 넘긴 금액을 작게 적는다.
 * 넘겼으면 사용 금액과 아래 글씨가 빨강이다.
 */
@Composable
private fun LimitColumns(used: Long, limit: Long, word: String, overColor: Color) {
    val remaining = limit - used
    val over = remaining < 0
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(word, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(limit.formatWon(), style = MaterialTheme.typography.moneyTitle)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("사용", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = used.formatWon(),
                style = MaterialTheme.typography.moneyTitle,
                color = if (over) overColor else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = remainingWord(remaining),
                style = MaterialTheme.typography.labelSmall,
                color = if (over) overColor else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 실적 막대.
 *
 * 목록([showProgress] = false)에서는 한 줄: "11.15 ~ 12.14 실적 570,600원 / 700,000원"과 막대.
 * 카드에 들어가면 줄을 나눠 읽기 쉽게 한다:
 *   실적 · 11월 15일 ~ 12월 14일
 *   570,600원 / 700,000원
 *   ▓▓▓▓▓▓▓▓▓▓░░░
 *   1단계 달성 · 2단계까지 129,400원
 *
 * 기간은 "이번 달(15일~)" 대신 실제 날짜로 적는다. 15일부터 세는 카드는 "이번 달"이 달력의 이번 달과 달라서
 * 말로 풀면 오히려 헷갈린다. 1일부터 세면 "12월", 매년이면 "2026년"이다.
 *
 * 한도와 달리 실적은 막대가 차는 게 좋은 소식이라 넘겨도 빨갛게 바꾸지 않고 "달성"으로 적는다.
 * 혜택은 여기 적지 않는다. 카드에 들어가면 맨 위 [BenefitCard] 에 단계별로 모아 보여준다.
 */
@Composable
fun PerformanceGauge(
    account: AccountBalance,
    modifier: Modifier = Modifier,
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
    val status = performanceStatusText(account)

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "${account.name} ${performanceCycleLabel(account, short = false)} 실적 " +
                "${used.formatWon()}, 목표 ${target.formatWon()}, $status"
        },
    ) {
        if (showProgress) {
            // 결제 줄의 이용 기간과 같으면 날짜를 되풀이하지 않는다. 다르면 두 숫자가 왜 다른지 보이게 남긴다.
            val cycle = account.performancePeriod?.let {
                PerformanceCycle.current(it, account.performanceStartDay, LocalDate.now())
            }
            val billing = billingCycleOf(account)
            val sameAsBilling = cycle != null && billing != null && cycle.start == billing.start && cycle.end == billing.end
            Text(
                text = if (sameAsBilling) "실적" else "실적 · ${performanceCycleLabel(account, short = false)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(text = used.formatWon(), style = MaterialTheme.typography.moneyTitle, maxLines = 1)
                Text(
                    text = " / ${target.formatWon()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${performanceCycleLabel(account, short = true)} 실적 ",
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
        Spacer(Modifier.height(Spacing.s))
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
        if (showProgress) {
            Spacer(Modifier.height(Spacing.s))
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = if (achieved) doneColor else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * 지금 실적 주기를 날짜로. 1일부터 세는 매월은 "12월", 다른 날부터 세면 "11월 15일 ~ 12월 14일"
 * ([short] 면 "11.15 ~ 12.14"), 매년은 "2026년".
 */
fun performanceCycleLabel(account: AccountBalance, short: Boolean, today: LocalDate = LocalDate.now()): String {
    val period = account.performancePeriod ?: return ""
    val cycle = PerformanceCycle.current(period, account.performanceStartDay, today)
    return when {
        period == PeriodUnit.YEAR -> "${cycle.start.year}년"
        cycle.start.dayOfMonth == 1 && cycle.end == cycle.start.withDayOfMonth(cycle.start.lengthOfMonth()) ->
            "${cycle.start.monthValue}월"
        short -> "${cycle.start.monthValue}.${cycle.start.dayOfMonth} ~ ${cycle.end.monthValue}.${cycle.end.dayOfMonth}"
        else -> "${cycle.start.monthValue}월 ${cycle.start.dayOfMonth}일 ~ ${cycle.end.monthValue}월 ${cycle.end.dayOfMonth}일"
    }
}

/**
 * 실적이 어디까지 왔는지 한 문장.
 * - 단계 없음: "목표까지 120,000원" / "목표 달성"
 * - 단계 있음: "1단계까지 120,000원" / "1단계 달성 · 2단계까지 129,400원" / "모든 단계 달성"
 */
fun performanceStatusText(account: AccountBalance): String {
    val reached = account.tiersReached(account.performanceUsed)
    val remaining = account.performanceRemaining.formatWon()
    return when {
        account.performanceAchieved -> if (account.isTiered) "모든 단계 달성" else "목표 달성"
        !account.isTiered -> "목표까지 $remaining"
        reached == 0 -> "1단계까지 $remaining"
        else -> "${reached}단계 달성 · ${reached + 1}단계까지 $remaining"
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
    // 지금 실적으로 채운 단계에 체크한다. 지난 달을 볼 때는 지금 실적이 그 달과 상관없어 체크를 뺀다.
    showProgress: Boolean = true,
) {
    val lines = benefitLines(account).map { if (showProgress) it else it.copy(reached = false) }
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

/**
 * 신용카드 결제 한 줄. "12월 14일 결제 예정 (11월 15일 ~ 12월 14일) · 764,100원".
 * 어느 기간에 쓴 돈인지 붙여야 실적·잔액과 숫자가 왜 다른지 알 수 있다. 지난 결제는 "예정"을 뺀다.
 */
@Composable
fun BillingLine(cycle: BillingCycle, amount: Long, today: LocalDate = LocalDate.now()) {
    val date = cycle.paymentDate
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${date.monthValue}월 ${date.dayOfMonth}일 결제" + (if (date.isBefore(today)) "" else " 예정") +
                " (${cycle.start.monthValue}월 ${cycle.start.dayOfMonth}일 ~ ${cycle.end.monthValue}월 ${cycle.end.dayOfMonth}일)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(amount.formatWon(), style = MaterialTheme.typography.moneyTitle)
    }
}

/** 결제일을 적은 신용카드의 다음 결제 한 번(결제일과 이용 기간). 아니면 null. */
fun billingCycleOf(account: AccountBalance): BillingCycle? {
    val date = account.billingPaymentDate?.takeIf { account.hasBilling } ?: return null
    return BillingCycle.forPayment(date, account.statementStartDay ?: 1)
}
