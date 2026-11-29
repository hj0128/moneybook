package com.hj0128.moneybook.ui.book

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hj0128.moneybook.data.book.LedgerBook
import com.hj0128.moneybook.ui.designsystem.component.ReorderableList
import com.hj0128.moneybook.util.formatAmount

/**
 * 가계부 관리. 자산·카테고리 관리와 같은 모양이다.
 *
 * 여기서 만든 가계부는 바로 열지 않는다. 여러 권을 한꺼번에 정리하러 들어온 곳이라,
 * 만들 때마다 화면이 바뀌면 하던 일이 끊긴다. 여는 것은 가계부 화면 맨 위 이름을 눌러서 한다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerBookManagerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LedgerBookViewModel = viewModel(factory = LedgerBookViewModel.Factory),
) {
    val books by viewModel.books.collectAsStateWithLifecycle()
    val reorderDraft by viewModel.reorderDraft.collectAsStateWithLifecycle()
    val deleteTarget by viewModel.deleteTarget.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<LedgerBook?>(null) }
    var creating by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { if (reorderDraft != null) viewModel.stopReorder() else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                title = { Text(if (reorderDraft != null) "순서 변경" else "가계부 관리") },
                actions = {
                    if (reorderDraft != null) {
                        TextButton(onClick = viewModel::stopReorder) { Text("완료") }
                    } else if (books.size > 1) {
                        IconButton(onClick = viewModel::startReorder) {
                            Icon(Icons.Default.SwapVert, contentDescription = "순서 변경")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (reorderDraft == null) {
                FloatingActionButton(onClick = { creating = true }) {
                    Icon(Icons.Default.Add, contentDescription = "가계부 추가")
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            val draft = reorderDraft
            if (draft != null) {
                ReorderableList(
                    items = draft,
                    keyOf = { it.id },
                    labelOf = { it.name },
                    onMove = viewModel::moveInDraft,
                    onDrop = viewModel::commitOrder,
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) { book ->
                    BookRow(book = book, current = book.id == viewModel.currentBookId)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(books, key = { it.id }) { book ->
                        BookRow(
                            book = book,
                            current = book.id == viewModel.currentBookId,
                            onEdit = { editing = book },
                            onDelete = { viewModel.startDelete(book) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    if (creating) {
        BookDialog(
            book = null,
            usedColors = books.map { it.colorArgb },
            onSave = { name, color -> viewModel.create(name, color).map { } },
            onDismiss = { creating = false },
        )
    }
    editing?.let { book ->
        BookDialog(
            book = book,
            usedColors = books.map { it.colorArgb },
            onSave = { name, color -> viewModel.update(book, name, color) },
            onDismiss = { editing = null },
        )
    }
    deleteTarget?.let { target ->
        DeleteBookDialog(
            target = target,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::cancelDelete,
        )
    }
}

@Composable
private fun BookRow(
    book: LedgerBook,
    current: Boolean,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookDot(book.colorArgb)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = book.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (current) {
                Text(
                    text = "지금 보는 가계부",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (onEdit != null) {
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "${book.name} 수정")
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "${book.name} 삭제")
            }
        }
    }
}

/**
 * 가계부 지우기. 파일째 지워 되돌릴 수 없으니 무엇이 사라지는지 적는다.
 * 지금 보는 가계부는 화면들이 읽고 있어 지울 수 없다. 그때는 어떻게 하면 되는지만 알린다.
 */
@Composable
private fun DeleteBookDialog(target: BookDeleteTarget, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    when (target) {
        is BookDeleteTarget.Current -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("지금 보는 가계부입니다") },
            text = { Text("다른 가계부로 바꾼 뒤에 지울 수 있습니다.") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("확인") } },
        )

        is BookDeleteTarget.Other -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("'${target.book.name}' 가계부를 지울까요?") },
            text = {
                Text(
                    "내역 ${target.transactionCount.toLong().formatAmount()}건과 카테고리·자산·예산·고정 지출이 " +
                        "모두 지워집니다. 되돌릴 수 없습니다.",
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirm) {
                    Text("삭제", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
        )
    }
}
