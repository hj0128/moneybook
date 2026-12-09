package com.hj0128.moneybook.data.model

import androidx.room.ColumnInfo

/**
 * 카드 자동 할인 규칙 하나. "카페/간식 10% (월 5,000원까지)", "가게 이름에 '스타벅스' 2,000원" 같은 것.
 *
 * 이 카드로 지출을 적을 때 맞는 규칙이 있으면 할인을 빼고 적는다. 내역의 금액은 실제로 청구되는 돈(할인 뒤)이고,
 * 할인 금액은 따로 남긴다. 그래서 잔액·카드값·통계·예산·실적은 손대지 않아도 할인 뒤 금액으로 맞는다.
 */
data class DiscountRule(
    val target: DiscountTarget,
    val kind: DiscountKind,
    /** [DiscountKind.PERCENT] 면 1~100(%), [DiscountKind.WON] 이면 원. */
    val value: Long,
    /** 한 달에 이 규칙으로 받을 수 있는 할인 한도(원). null 이면 없다. */
    val monthlyMax: Long? = null,
    /** 지난 실적을 채웠을 때만 받는 할인. 실적 목표가 없는 카드면 뜻이 없다. */
    val needsPerformance: Boolean = false,
) {
    /** [amount] 를 낼 때 이 규칙으로 깎이는 돈. 한 달 한도는 따로 센다. */
    fun discountOf(amount: Long): Long = when (kind) {
        DiscountKind.PERCENT -> amount * value.coerceIn(0, 100) / 100
        DiscountKind.WON -> value.coerceAtMost(amount)
    }.coerceAtLeast(0)

    /** [categoryPath] 는 내역의 카테고리와 그 위 단계들(자기 자신부터). 카테고리가 없으면 비어 있다. */
    fun matches(categoryPath: List<Long>, merchant: String): Boolean = when (target) {
        // 위 단계에 걸면 그 밑 단계도 다 받는다. 카테고리 집계와 같은 규칙이다.
        is DiscountTarget.Category -> target.id in categoryPath
        is DiscountTarget.Merchant -> target.text.isNotBlank() && merchant.contains(target.text.trim(), ignoreCase = true)
    }

    companion object {
        /**
         * 줄마다 한 규칙: "종류\t값\t한도\t실적\t대상". 대상은 "c:카테고리id" 또는 "m:가게 이름".
         * 가게 이름에서 탭과 줄바꿈은 [encode] 가 뺀다. 읽을 수 없는 줄은 건너뛴다.
         */
        fun decode(text: String?): List<DiscountRule> = text.orEmpty().lines().mapNotNull { line ->
            val parts = line.split('\t', limit = 5)
            if (parts.size != 5) return@mapNotNull null
            val kind = runCatching { DiscountKind.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
            val value = parts[1].toLongOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
            val target = when {
                parts[4].startsWith("c:") -> parts[4].drop(2).toLongOrNull()?.let(DiscountTarget::Category)
                parts[4].startsWith("m:") -> parts[4].drop(2).takeIf { it.isNotBlank() }?.let(DiscountTarget::Merchant)
                else -> null
            } ?: return@mapNotNull null
            DiscountRule(target, kind, value, parts[2].toLongOrNull()?.takeIf { it > 0 }, parts[3] == "1")
        }

        fun encode(rules: List<DiscountRule>): String? = rules.joinToString("\n") { rule ->
            val target = when (val t = rule.target) {
                is DiscountTarget.Category -> "c:${t.id}"
                is DiscountTarget.Merchant -> "m:" + t.text.replace('\t', ' ').replace('\n', ' ').trim()
            }
            listOf(rule.kind.name, rule.value, rule.monthlyMax ?: "", if (rule.needsPerformance) "1" else "0", target)
                .joinToString("\t")
        }.ifEmpty { null }
    }
}

sealed interface DiscountTarget {
    data class Category(val id: Long) : DiscountTarget
    data class Merchant(val text: String) : DiscountTarget
}

enum class DiscountKind { PERCENT, WON }

/** 이번 달 이 카드로 이미 받은 할인 한 건. 규칙별 한 달 한도를 셀 때 쓴다. */
data class GivenDiscount(
    @ColumnInfo(name = "category_id")
    val categoryId: Long?,
    @ColumnInfo(name = "parent_category_id")
    val parentCategoryId: Long?,
    @ColumnInfo(name = "grand_category_id")
    val grandCategoryId: Long? = null,
    val merchant: String,
    val discount: Long,
) {
    val categoryPath: List<Long> get() = listOfNotNull(categoryId, parentCategoryId, grandCategoryId)
}

object CardDiscount {

    /**
     * [amount] 를 낼 때 받을 할인. 맞는 규칙 중 맨 앞의 것 하나만 쓴다(카드 할인은 겹쳐 받지 않는다).
     * 그 규칙의 한 달 한도에서 이번 달 이미 받은 만큼([given] 중 같은 규칙에 걸리는 것)을 뺀 만큼까지만 준다.
     */
    fun compute(
        rules: List<DiscountRule>,
        categoryPath: List<Long>,
        merchant: String,
        amount: Long,
        performanceMet: Boolean,
        given: List<GivenDiscount>,
    ): Long {
        val usable = rules.filter { !it.needsPerformance || performanceMet }
        val rule = usable.firstOrNull { it.matches(categoryPath, merchant) } ?: return 0L
        val full = rule.discountOf(amount)
        val max = rule.monthlyMax ?: return full
        val used = given
            .filter { g -> usable.firstOrNull { it.matches(g.categoryPath, g.merchant) } == rule }
            .sumOf { it.discount }
        return full.coerceAtMost((max - used).coerceAtLeast(0L))
    }
}
