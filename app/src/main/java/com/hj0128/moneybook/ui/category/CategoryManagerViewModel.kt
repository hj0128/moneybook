package com.hj0128.moneybook.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hj0128.moneybook.appContainer
import com.hj0128.moneybook.data.local.entity.CategoryEntity
import com.hj0128.moneybook.data.model.CategoryNode
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.data.repository.CategoryUsage
import com.hj0128.moneybook.data.repository.LedgerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 편집/추가 다이얼로그가 열려 있을 때의 대상. */
sealed interface CategoryEditTarget {
    /** 맨 위에 새 카테고리. */
    data object NewTopLevel : CategoryEditTarget

    /** [parent] 밑에 새 카테고리. */
    data class NewChild(val parent: CategoryEntity) : CategoryEditTarget

    /** 기존 카테고리 수정. */
    data class Edit(val category: CategoryEntity) : CategoryEditTarget
}

/** 삭제 다이얼로그 상태. 무엇을 지우는지와, 옮길 곳 후보. */
data class DeleteTarget(
    val category: CategoryEntity,
    val usage: CategoryUsage,
    /** 이전 대상 후보. 옮길 것이 없으면 비어 있다. */
    val candidates: List<DeleteCandidate>,
)

/** 옮길 곳 하나. [path] 는 위 단계 이름("생활비 › 식비"). 맨 위면 null. */
data class DeleteCandidate(val category: CategoryEntity, val path: String?)

/**
 * 관리 화면에서 열어 둔 카테고리 하나와 그 바로 밑.
 *
 * [canOpenChildren] 가 false 면 밑이 마지막 단계라 더 들어갈 수 없다.
 */
data class OpenCategory(
    val category: CategoryEntity,
    val children: List<CategoryEntity>,
    val childCounts: Map<Long, Int>,
    val canOpenChildren: Boolean,
)

data class CategoryManagerUiState(
    val type: TransactionType = TransactionType.EXPENSE,
    val nodes: List<CategoryNode> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class CategoryManagerViewModel(
    private val repository: LedgerRepository,
) : ViewModel() {

    private val _type = MutableStateFlow(TransactionType.EXPENSE)
    val type: StateFlow<TransactionType> = _type.asStateFlow()

    /** 들어가 있는 길(맨 위부터 id). 비어 있으면 맨 위 목록을 보는 중이다. */
    private val _openPath = MutableStateFlow<List<Long>>(emptyList())

    private val _editTarget = MutableStateFlow<CategoryEditTarget?>(null)
    val editTarget: StateFlow<CategoryEditTarget?> = _editTarget.asStateFlow()

    private val _deleteTarget = MutableStateFlow<DeleteTarget?>(null)
    val deleteTarget: StateFlow<DeleteTarget?> = _deleteTarget.asStateFlow()

    /** 다이얼로그에 띄울 오류 한 줄(이름 중복 등). */
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val state: StateFlow<CategoryManagerUiState> =
        _type.flatMapLatest { type ->
            repository.observeCategoryTree(type).map { nodes ->
                CategoryManagerUiState(type = type, nodes = nodes)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CategoryManagerUiState(),
        )

    /**
     * 열어 둔 카테고리.
     *
     * 목록에서 찾아 쓰므로, 그 카테고리가 지워지면 자연히 null 이 되어 맨 위 목록으로 돌아온다.
     */
    val openParent: StateFlow<OpenCategory?> =
        combine(state, _openPath) { uiState, path -> resolve(uiState.nodes, path) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    /**
     * 순서 변경 중인 목록. null 이면 보통 상태다.
     *
     * DB 대신 이 사본을 화면에 보여준다. 한 칸 옮길 때마다 저장하면 저장 결과가 Flow 로
     * 되돌아오는 사이에 화면이 튄다. 손을 뗄 때 한 번만 저장한다.
     */
    private val _reorderDraft = MutableStateFlow<List<CategoryEntity>?>(null)
    val reorderDraft: StateFlow<List<CategoryEntity>?> = _reorderDraft.asStateFlow()

    fun selectType(type: TransactionType) {
        _type.value = type
        // 종류가 바뀌면 카테고리 목록 자체가 달라지므로 열어 둔 것도 닫는다.
        _openPath.value = emptyList()
        stopReorder()
    }

    fun openParent(categoryId: Long) {
        if (_openPath.value.size < CategoryEntity.MAX_DEPTH - 1) _openPath.value = _openPath.value + categoryId
        stopReorder()
    }

    /** 한 단계 위로. */
    fun closeParent() {
        _openPath.value = _openPath.value.dropLast(1)
        stopReorder()
    }

    /** 지금 보고 있는 목록(맨 위 목록이거나 열어 둔 카테고리의 바로 밑)의 순서를 바꾸기 시작한다. */
    fun startReorder() {
        val parent = openParent.value
        _reorderDraft.value = parent?.children ?: state.value.nodes.map { it.category }
    }

    fun moveInDraft(from: Int, to: Int) {
        val draft = _reorderDraft.value ?: return
        if (from !in draft.indices || to !in draft.indices) return
        _reorderDraft.value = draft.toMutableList().apply { add(to, removeAt(from)) }
    }

    /** 손을 뗐을 때 저장. 모드는 그대로 두어 이어서 다른 줄도 옮길 수 있다. */
    fun commitOrder() {
        val draft = _reorderDraft.value ?: return
        viewModelScope.launch { repository.reorderCategories(draft.map { it.id }) }
    }

    fun stopReorder() {
        _reorderDraft.value = null
    }

    fun startAddTopLevel() {
        _editTarget.value = CategoryEditTarget.NewTopLevel
    }

    fun startAddChild(parent: CategoryEntity) {
        _editTarget.value = CategoryEditTarget.NewChild(parent)
    }

    fun startEdit(category: CategoryEntity) {
        _editTarget.value = CategoryEditTarget.Edit(category)
    }

    fun dismissEdit() {
        _editTarget.value = null
        _errorMessage.value = null
    }

    fun submitEdit(name: String, colorArgb: Int) {
        val target = _editTarget.value ?: return
        viewModelScope.launch {
            val result = when (target) {
                is CategoryEditTarget.NewTopLevel ->
                    repository.addCategory(name, _type.value, colorArgb, parentId = null).map { }

                is CategoryEditTarget.NewChild ->
                    repository.addCategory(name, _type.value, colorArgb, parentId = target.parent.id).map { }

                is CategoryEditTarget.Edit ->
                    repository.renameCategory(target.category.id, name, colorArgb)
            }
            result
                .onSuccess { dismissEdit() }
                .onFailure { _errorMessage.value = it.message }
        }
    }

    /**
     * 삭제 준비. 옮길 것이 있으면 후보를 함께 담는다.
     *
     * 밑 카테고리는 옮길 곳 밑으로 통째로 붙는다. 붙였을 때 [CategoryEntity.MAX_DEPTH] 를 넘는 곳은 후보에서 뺀다.
     * 자기 자신과 자기 밑도 뺀다(자기 밑으로 옮기면 지우는 순간 같이 사라진다).
     */
    fun startDelete(category: CategoryEntity) {
        viewModelScope.launch {
            val usage = repository.categoryUsage(category.id)
            val candidates = if (usage.needsReassign) deleteCandidates(state.value.nodes, category.id) else emptyList()
            _deleteTarget.value = DeleteTarget(category, usage, candidates)
        }
    }

    fun dismissDelete() {
        _deleteTarget.value = null
    }

    fun confirmDelete(reassignToId: Long?) {
        val target = _deleteTarget.value ?: return
        viewModelScope.launch {
            repository.deleteCategory(target.category.id, reassignToId)
            _deleteTarget.value = null
        }
    }

    fun clearError() {
        _errorMessage.update { null }
    }

    companion object {
        /** [path] 를 따라 들어간 카테고리. 중간이 사라졌으면 갈 수 있는 데까지만. */
        internal fun resolve(nodes: List<CategoryNode>, path: List<Long>): OpenCategory? {
            val node = nodes.firstOrNull { it.category.id == path.firstOrNull() } ?: return null
            val child = path.getOrNull(1)?.let { id -> node.children.firstOrNull { it.id == id } }
            return if (child == null) {
                OpenCategory(
                    category = node.category,
                    children = node.children,
                    childCounts = node.children.associate { it.id to node.childrenOf(it.id).size },
                    canOpenChildren = true,
                )
            } else {
                OpenCategory(child, node.childrenOf(child.id), emptyMap(), canOpenChildren = false)
            }
        }

        internal fun deleteCandidates(nodes: List<CategoryNode>, deletingId: Long): List<DeleteCandidate> {
            // (카테고리, 깊이 0..2, 위 단계 이름)
            val all = nodes.flatMap { node ->
                listOf(Triple(node.category, 0, null as String?)) + node.children.flatMap { child ->
                    listOf(Triple(child, 1, node.category.name)) +
                        node.childrenOf(child.id).map { Triple(it, 2, "${node.category.name} › ${child.name}") }
                }
            }
            val node = nodes.firstOrNull { n -> n.category.id == deletingId || n.descendants.any { it.id == deletingId } }
                ?: return emptyList()
            // 지우는 것 밑으로 몇 단계가 있나. 그만큼 옮길 곳 밑에 자리가 있어야 한다.
            val below: Set<Long>
            val height: Int
            if (node.category.id == deletingId) {
                below = node.descendants.map { it.id }.toSet()
                height = when {
                    node.children.any { node.childrenOf(it.id).isNotEmpty() } -> 2
                    node.hasChildren -> 1
                    else -> 0
                }
            } else {
                val grand = node.childrenOf(deletingId)
                below = grand.map { it.id }.toSet()
                height = if (grand.isEmpty()) 0 else 1
            }
            return all
                .filter { (c, depth, _) -> c.id != deletingId && c.id !in below && depth + height < CategoryEntity.MAX_DEPTH }
                .map { (c, _, path) -> DeleteCandidate(c, path) }
        }

        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CategoryManagerViewModel(repository = appContainer().ledgerRepository)
            }
        }
    }
}

