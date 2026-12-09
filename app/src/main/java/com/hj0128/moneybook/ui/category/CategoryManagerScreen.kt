package com.hj0128.moneybook.ui.category

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hj0128.moneybook.ui.designsystem.component.AddActionButton
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.data.local.entity.CategoryEntity
import com.hj0128.moneybook.data.model.TransactionType
import com.hj0128.moneybook.ui.designsystem.component.PaletteGrid
import com.hj0128.moneybook.ui.designsystem.component.ReorderableList
import com.hj0128.moneybook.ui.designsystem.theme.CategoryPalette
import com.hj0128.moneybook.ui.designsystem.theme.paletteColorOrDefault
import com.hj0128.moneybook.util.withSubjectJosa

private val manageableTypes = listOf(TransactionType.EXPENSE, TransactionType.INCOME)

/**
 * 카테고리 관리: 3단계 트리를 한 단계씩 들어가며 보고 추가/수정/삭제하고, 순서를 바꾼다.
 *
 * 순서 변경은 별도 모드다. 보통 상태의 줄에는 수정·삭제 버튼과 소분류로 들어가는 길이 이미
 * 붙어 있어서, 손잡이까지 늘 띄워두면 무엇을 누르는 화면인지 흐려진다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CategoryManagerViewModel = viewModel(factory = CategoryManagerViewModel.factory()),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openParent by viewModel.openParent.collectAsStateWithLifecycle()
    val editTarget by viewModel.editTarget.collectAsStateWithLifecycle()
    val deleteTarget by viewModel.deleteTarget.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val reorderDraft by viewModel.reorderDraft.collectAsStateWithLifecycle()

    // 뒤로가기는 한 겹씩만 벗긴다. 순서 변경 중이면 모드만 끝내고, 들어가 있으면 한 단계 위로.
    BackHandler(enabled = reorderDraft != null) { viewModel.stopReorder() }
    BackHandler(enabled = reorderDraft == null && openParent != null) { viewModel.closeParent() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            when {
                                reorderDraft != null -> viewModel.stopReorder()
                                openParent != null -> viewModel.closeParent()
                                else -> onBack()
                            }
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                    }
                },
                title = {
                    val parent = openParent
                    when {
                        reorderDraft != null -> Text("순서 변경")
                        parent == null -> Text("카테고리 관리")
                        else -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(parent.category.colorArgb)),
                            )
                            Spacer(Modifier.width(Spacing.s))
                            Text(parent.category.name)
                        }
                    }
                },
                actions = {
                    if (reorderDraft != null) {
                        TextButton(onClick = viewModel::stopReorder) { Text("완료") }
                    } else if (canReorder(openParent, state)) {
                        IconButton(onClick = viewModel::startReorder) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = "순서 변경")
                        }
                    }
                    // 순서를 바꾸는 중에는 추가 버튼을 감춘다. 목록이 바뀌면 끌던 자리가 어긋난다.
                    if (reorderDraft == null) {
                        val parent = openParent
                        AddActionButton(
                            contentDescription = if (parent == null) "카테고리 추가" else "${parent.category.name} 안에 추가",
                            onClick = {
                                if (parent == null) viewModel.startAddTopLevel() else viewModel.startAddChild(parent.category)
                            },
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            val parent = openParent
            val draft = reorderDraft
            if (draft != null) {
                ReorderableList(
                    items = draft,
                    keyOf = { it.id },
                    labelOf = { it.name },
                    onMove = viewModel::moveInDraft,
                    onDrop = viewModel::commitOrder,
                    contentPadding = PaddingValues(bottom = Spacing.xl),
                ) { category ->
                    ReorderRow(category = category)
                }
            } else if (parent == null) {
                // 종류는 맨 위 목록에서만 고른다. 들어가 있으면 종류가 이미 정해져 있다.
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.l, vertical = Spacing.m),
                ) {
                    manageableTypes.forEachIndexed { index, type ->
                        SegmentedButton(
                            selected = type == state.type,
                            onClick = { viewModel.selectType(type) },
                            shape = SegmentedButtonDefaults.itemShape(index, manageableTypes.size),
                        ) {
                            Text(type.label)
                        }
                    }
                }

                LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                    items(state.nodes, key = { it.category.id }) { node ->
                        ParentRow(
                            category = node.category,
                            childCount = node.children.size,
                            onOpen = { viewModel.openParent(node.category.id) },
                            onEdit = { viewModel.startEdit(node.category) },
                            onDelete = { viewModel.startDelete(node.category) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            } else {
                if (parent.children.isEmpty()) {
                    EmptyChildren(parentName = parent.category.name)
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                        items(parent.children, key = { it.id }) { child ->
                            if (parent.canOpenChildren) {
                                ParentRow(
                                    category = child,
                                    childCount = parent.childCounts[child.id] ?: 0,
                                    onOpen = { viewModel.openParent(child.id) },
                                    onEdit = { viewModel.startEdit(child) },
                                    onDelete = { viewModel.startDelete(child) },
                                )
                            } else {
                                ChildRow(
                                    category = child,
                                    onEdit = { viewModel.startEdit(child) },
                                    onDelete = { viewModel.startDelete(child) },
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }

    editTarget?.let { target ->
        CategoryEditDialog(
            target = target,
            errorMessage = errorMessage,
            onDismiss = viewModel::dismissEdit,
            onSubmit = viewModel::submitEdit,
            onErrorShown = viewModel::clearError,
        )
    }

    deleteTarget?.let { target ->
        CategoryDeleteDialog(
            target = target,
            onDismiss = viewModel::dismissDelete,
            onConfirm = viewModel::confirmDelete,
        )
    }
}

/**
 * 더 들어갈 수 있는 카테고리 한 줄.
 *
 * 줄을 누르면 그 밑으로 들어간다. 수정은 연필로만 한다. 줄 탭이 수정이면
 * 밑을 보러 들어갈 길이 없어진다.
 */
@Composable
private fun ParentRow(
    category: CategoryEntity,
    childCount: Int,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "${category.name} 하위 보기", onClick = onOpen)
            .padding(start = Spacing.l, end = Spacing.xs)
            .heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color(category.colorArgb)),
        )
        Spacer(Modifier.width(Spacing.m))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (childCount > 0) "하위 ${childCount}개" else "하위 없음",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RowActions(name = category.name, onEdit = onEdit, onDelete = onDelete)
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.outline,
        )
        Spacer(Modifier.width(Spacing.s))
    }
}

/** 마지막 단계 한 줄. 더 들어갈 곳이 없으므로 줄 탭이 수정이다. */
@Composable
private fun ChildRow(
    category: CategoryEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "${category.name} 수정", onClick = onEdit)
            .padding(start = Spacing.l, end = Spacing.xs)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(Color(category.colorArgb)),
        )
        Spacer(Modifier.width(Spacing.m))
        Text(
            text = category.name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        RowActions(name = category.name, onEdit = onEdit, onDelete = onDelete)
    }
}

@Composable
private fun RowActions(name: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    IconButton(onClick = onEdit) {
        Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "$name 수정",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    IconButton(onClick = onDelete) {
        Icon(
            imageVector = Icons.Rounded.Delete,
            contentDescription = "$name 삭제",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 옮길 것이 하나뿐이면 순서라는 게 없다. 눌러도 아무 일 없는 버튼은 두지 않는다. */
private fun canReorder(openParent: OpenCategory?, state: CategoryManagerUiState): Boolean =
    if (openParent == null) state.nodes.size >= 2 else openParent.children.size >= 2

/**
 * 순서 변경 모드의 줄.
 *
 * 이름과 색만 남긴다. 이 모드에서는 수정도 삭제도 안 되므로, 그 버튼들을 회색으로 남겨두면
 * 왜 안 눌리는지 묻게 된다.
 */
@Composable
private fun ReorderRow(category: CategoryEntity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.l)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color(category.colorArgb)),
        )
        Spacer(Modifier.width(Spacing.m))
        Text(
            text = category.name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptyChildren(parentName: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$parentName 안에 하위 카테고리가 없습니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CategoryEditDialog(
    target: CategoryEditTarget,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (name: String, colorArgb: Int) -> Unit,
    onErrorShown: () -> Unit,
) {
    val existing = (target as? CategoryEditTarget.Edit)?.category
    var name by remember(target) { mutableStateOf(existing?.name.orEmpty()) }
    var colorArgb by remember(target) {
        // 고칠 때는 지금 색을 그대로 둔다. 팔레트에 없는 예전 색이어도 저장만 했는데 색이 바뀌면 안 된다.
        // 팔레트에서 하나를 누르면 그때 바뀐다.
        mutableIntStateOf(existing?.colorArgb ?: paletteColorOrDefault(null))
    }

    val title = when (target) {
        CategoryEditTarget.NewTopLevel -> "카테고리 추가"
        is CategoryEditTarget.NewChild -> "${target.parent.name} 안에 추가"
        is CategoryEditTarget.Edit -> "카테고리 수정"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        onErrorShown()
                    },
                    label = { Text("이름") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(Spacing.l))
                Text(
                    text = "색상",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.s))
                PaletteGrid(
                    selected = colorArgb,
                    onSelect = { colorArgb = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(name, colorArgb) },
                enabled = name.isNotBlank(),
            ) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )
}


/**
 * 삭제 확인.
 *
 * 옮길 것이 없으면 그냥 지울지만 묻고, 있으면 어디로 옮길지 반드시 고르게 한다.
 * 고르지 않고 지우면 과거 내역이 미분류가 되는데 되돌릴 방법이 없다.
 */
@Composable
private fun CategoryDeleteDialog(
    target: DeleteTarget,
    onDismiss: () -> Unit,
    onConfirm: (reassignToId: Long?) -> Unit,
) {
    var selectedId by remember(target) {
        mutableLongStateOf(target.candidates.firstOrNull()?.category?.id ?: 0L)
    }
    // 지금 결정하기 어려우면 미분류로 미뤄둘 수 있다. 카테고리별 탭에 미분류 줄이
    // 남으니 잊히지 않고, 거기서 여러 건을 골라 제자리로 나눠 보낼 수 있다.
    var sendToUncategorized by remember(target) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("'${target.category.name}' 삭제") },
        text = {
            Column {
                if (!target.usage.needsReassign) {
                    Text("이 카테고리를 쓴 내역이 없습니다. 바로 삭제합니다.")
                } else {
                    Text(buildDeleteSummary(target))
                    Spacer(Modifier.height(Spacing.m))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { sendToUncategorized = !sendToUncategorized }
                            .padding(vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = sendToUncategorized,
                            onCheckedChange = { sendToUncategorized = it },
                        )
                        Text(
                            text = "미분류로 보내고 나중에 정리",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    if (sendToUncategorized) {
                        Text(
                            text = "카테고리별 탭에 '미분류'로 남습니다. 거기서 여러 건을 골라 나눠 보낼 수 있습니다.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (target.candidates.isEmpty()) {
                        Text(
                            text = "옮길 카테고리가 없습니다. 미분류로 보내거나, 먼저 다른 카테고리를 만들어 주세요.",
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        Text(
                            text = "어디로 옮길까요?",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        // 카테고리가 많으면 다이얼로그를 넘쳐 마지막 후보가 잘린다. 목록만 스크롤시킨다.
                        Column(
                            modifier = Modifier
                                .selectableGroup()
                                .heightIn(max = 280.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            target.candidates.forEach { (candidate, path) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedId = candidate.id }
                                        .padding(vertical = Spacing.xxs),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = candidate.id == selectedId,
                                        onClick = { selectedId = candidate.id },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(candidate.colorArgb)),
                                    )
                                    Spacer(Modifier.width(Spacing.s))
                                    Text(
                                        text = candidate.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    // 같은 이름이 다른 카테고리 밑에 또 있을 수 있다. 어디 밑인지 함께 적는다.
                                    path?.let {
                                        Spacer(Modifier.width(Spacing.xs))
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val movesToCategory = target.usage.needsReassign && !sendToUncategorized
            TextButton(
                onClick = { onConfirm(if (movesToCategory) selectedId else null) },
                enabled = !movesToCategory || target.candidates.isNotEmpty(),
            ) { Text("삭제") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )
}

private fun buildDeleteSummary(target: DeleteTarget): String {
    val parts = buildList {
        val usage = target.usage
        if (usage.transactions > 0) {
            // 지금 가계부 목록에는 안 보이는 내역이 걸릴 수 있다. 어디 있는지 같이 적는다.
            val outside = if (usage.otherBookTransactions > 0) "(다른 가계부 ${usage.otherBookTransactions}건)" else ""
            add("내역 ${usage.transactions}건$outside")
        }
        if (usage.recurring > 0) {
            add("고정 지출 ${usage.recurring}개")
        }
        if (target.usage.children > 0) {
            add("하위 카테고리 ${target.usage.children}개")
        }
    }
    val summary = parts.joinToString(", ")
    return "이 카테고리에 ${summary.withSubjectJosa()} 달려 있습니다."
}
