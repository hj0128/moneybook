package com.hj0128.moneybook.ui.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/*
 * 글자 단계. M3 의 15개 역할을 모두 적어 둔다. 비워 두면 어디서 어떤 크기가 나오는지 코드로 알 수 없다.
 *
 * 한글은 같은 크기에서 영문보다 꽉 차 보여서 자간을 0 으로 둔다(M3 기본값은 영문 기준으로 0.1~0.5sp 를 벌린다).
 * 제목은 SemiBold 로 한 단계 굵게 둔다. 화면마다 fontWeight 를 덮어쓰던 것을 여기서 한 번에 정한다.
 */

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = 0.sp,
)

val Typography = Typography(
    displayLarge = style(57, 64),
    displayMedium = style(45, 52),
    displaySmall = style(36, 44),
    headlineLarge = style(32, 40, FontWeight.SemiBold),
    headlineMedium = style(28, 36, FontWeight.SemiBold),
    headlineSmall = style(24, 32, FontWeight.SemiBold),
    titleLarge = style(22, 28, FontWeight.SemiBold),
    titleMedium = style(16, 24, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 20),
    bodySmall = style(12, 16),
    labelLarge = style(14, 20, FontWeight.Medium),
    labelMedium = style(12, 16, FontWeight.Medium),
    labelSmall = style(11, 16, FontWeight.Medium),
)

/*
 * 금액 전용 글자. 숫자 폭을 고정(tnum)해 금액이 세로로 줄 맞게 한다.
 * 비례 숫자면 "111,000원"과 "888,000원"의 폭이 달라 목록 오른쪽 끝이 들쭉날쭉하다.
 */
private const val TABULAR = "tnum"

/** 입력 화면에서 치고 있는 금액. 화면에서 가장 큰 숫자다. */
val Typography.moneyDisplay: TextStyle
    get() = displaySmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = TABULAR)

/** 요약 카드의 큰 금액. */
val Typography.moneyHero: TextStyle
    get() = headlineMedium.copy(fontFeatureSettings = TABULAR)

/** 요약 카드 안의 보조 금액(수입·지출). */
val Typography.moneyTitle: TextStyle
    get() = titleMedium.copy(fontFeatureSettings = TABULAR)

/** 내역 한 줄의 금액. */
val Typography.moneyRow: TextStyle
    get() = bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR)

/** 머리글·보조 줄의 작은 금액. */
val Typography.moneyCaption: TextStyle
    get() = labelMedium.copy(fontFeatureSettings = TABULAR)
