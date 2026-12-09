package com.hj0128.moneybook.data.model

import com.hj0128.moneybook.data.local.entity.CategoryEntity

/**
 * 맨 위 카테고리 하나와 그 밑 단계들. 카테고리는 3단계까지다(생활비 > 식비 > 마트).
 *
 * 관리 화면과 입력 화면이 같은 묶음을 쓴다. 화면마다 따로 묶으면 한쪽만 고쳐져
 * 같은 카테고리가 화면마다 다르게 보이게 된다.
 */
data class CategoryNode(
    val category: CategoryEntity,
    /** 두 번째 단계. */
    val children: List<CategoryEntity>,
    /** 세 번째 단계. 키는 두 번째 단계 id. */
    val grandchildren: Map<Long, List<CategoryEntity>> = emptyMap(),
) {
    fun childrenOf(childId: Long): List<CategoryEntity> = grandchildren[childId].orEmpty()

    /**
     * 입력할 때 고를 수 있는 것. 맨 아래 단계만 고른다.
     *
     * 밑에 더 나뉘어 있으면 그 밑을 고른다. 위 단계까지 같이 고를 수 있게 두면
     * "언제 식비를 고르고 언제 마트를 고르나"가 애매해지고, 애매한 채로 쌓인
     * 기록은 나중에 아래 단계별로 집계해도 절반이 위에 남아 의미가 없다.
     *
     * 밑 단계가 없으면 자기 자신이 곧 리프다.
     */
    val selectable: List<CategoryEntity>
        get() = if (children.isEmpty()) listOf(category) else children.flatMap { childrenOf(it.id).ifEmpty { listOf(it) } }

    val hasChildren: Boolean get() = children.isNotEmpty()

    /** [leaf] 위 단계 이름들. "생활비 › 식비". 맨 위 자신이면 null. */
    fun pathAbove(leaf: CategoryEntity): String? = when {
        leaf.id == category.id -> null
        leaf.parentId == category.id -> category.name
        else -> children.firstOrNull { it.id == leaf.parentId }?.let { "${category.name} › ${it.name}" }
    }

    /** 밑 단계 전부(두 번째와 세 번째). */
    val descendants: List<CategoryEntity> get() = children + children.flatMap { childrenOf(it.id) }
}

/**
 * 고를 수 있는 카테고리만 평평하게.
 *
 * 카테고리 밑에 단계가 생기면 그 카테고리는 여기서 빠진다. 입력 화면에서 고른 카테고리가
 * 아직 유효한지 볼 때 쓰므로, 밑 단계가 생긴 순간 선택이 풀리는 것이 맞다.
 */
fun List<CategoryNode>.flatten(): List<CategoryEntity> = flatMap { it.selectable }

/**
 * 평평한 목록을 3단계로 묶는다.
 *
 * 부모가 사라진 카테고리(외래키가 SET NULL 되기 전 등)나 너무 깊은 것은 버리지 않고 맨 위로 올린다.
 * 화면에서 사라지면 사용자는 지울 방법조차 없어진다.
 */
fun List<CategoryEntity>.toNodes(): List<CategoryNode> {
    val tops = filter { it.isTopLevel }
    val topIds = tops.map { it.id }.toSet()
    val second = filter { it.parentId in topIds }
    val secondIds = second.map { it.id }.toSet()
    val third = filter { it.parentId in secondIds }
    val placed = topIds + secondIds + third.map { it.id }
    val orphans = filterNot { it.id in placed }

    val secondByParent = second.groupBy { it.parentId }
    val thirdByParent = third.groupBy { requireNotNull(it.parentId) }
    return (tops + orphans).map { top ->
        val children = secondByParent[top.id].orEmpty()
        CategoryNode(
            category = top,
            children = children,
            grandchildren = children.associate { it.id to thirdByParent[it.id].orEmpty() }.filterValues { it.isNotEmpty() },
        )
    }
}
