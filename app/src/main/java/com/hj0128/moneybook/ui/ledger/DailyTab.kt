package com.hj0128.moneybook.ui.ledger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.data.model.DaySortOrder
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import java.time.LocalDate

/** 일별 탭: 한 달을 날짜별로 묶어 보여준다. */
@Composable
fun DailyTab(
    viewModel: LedgerViewModel,
    onRequestDelete: (Long) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.dailyState.collectAsStateWithLifecycle()
    val savedDate by viewModel.savedDate.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        SummaryCard(summary = state.summary)

        if (!state.hasAnyInMonth) {
            EmptyPlaceholder(
                message = "이 달의 내역이 없습니다.",
                actionLabel = "내역 추가",
                onAction = onAddTransaction,
            )
        } else {
            // return@Column 으로 일찍 빠져나가면 안 된다. 첫 화면(빈 상태)에서 빠져나간 뒤
            // 데이터가 들어와 다시 그릴 때 아래 줄이 제대로 구성되지 않는다.
            FilteredList(
                state = state,
                onSelectFilter = viewModel::selectDailyFilter,
                onToggleSort = viewModel::toggleDaySortOrder,
                onRequestDelete = onRequestDelete,
                onOpenTransaction = onOpenTransaction,
                savedDate = savedDate,
                onSavedShown = viewModel::consumeSaved,
            )
        }
    }
}

@Composable
private fun FilteredList(
    state: DailyUiState,
    onSelectFilter: (DailyFilter) -> Unit,
    onToggleSort: () -> Unit,
    onRequestDelete: (Long) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    savedDate: LocalDate?,
    onSavedShown: () -> Unit,
) {
    val listState = rememberLazyListState()
    // 방금 저장한 줄로 옮긴다. 그 달 목록이 새로 들어온 뒤에 옮겨야 자리가 맞는다.
    LaunchedEffect(savedDate, state.groups) {
        val date = savedDate ?: return@LaunchedEffect
        val index = state.newestIndexOf(date) ?: return@LaunchedEffect
        listState.scrollToItem(index)
        onSavedShown()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.screen, end = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterSelector(
                selected = state.filter,
                onSelect = onSelectFilter,
            )
            Spacer(Modifier.weight(1f))
            SortToggle(
                sortOrder = state.sortOrder,
                onToggle = onToggleSort,
            )
        }

        if (state.isEmpty) {
            // 필터를 풀면 내역이 있다는 걸 알려야 한다. 그냥 "없음"이면 데이터가 날아간 줄 안다.
            EmptyPlaceholder(
                message = "이 달에는 ${state.filter.label} 내역이 없습니다.",
                actionLabel = "전체 보기",
                onAction = { onSelectFilter(DailyFilter.ALL) },
            )
        } else {
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = Spacing.xl)) {
                state.groups.forEach { group ->
                    item(key = "header-${group.date}") {
                        DayHeader(group)
                    }
                    items(group.items, key = { it.id }) { item ->
                        TransactionRow(
                            item = item,
                            parts = state.partsOf(item),
                            onLongClick = { onRequestDelete(item.id) },
                            onClick = { onOpenTransaction(item.id) },
                        )
                        if (item.id != group.items.last().id) TransactionDivider()
                    }
                }
            }
        }
    }
}

/**
 * 전체/수입/지출 중 하나만 고른다.
 *
 * 분할 버튼은 남는 폭을 나눠 갖는 방식이라 정렬 버튼과 한 줄에 두면 폭을 못 받아 찌그러진다.
 * 칩은 글자만큼만 차지해서 옆에 무엇이 와도 모양이 그대로다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSelector(
    selected: DailyFilter,
    onSelect: (DailyFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        DailyFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = { Text(filter.label) },
            )
        }
    }
}

/**
 * 정렬 방향 토글.
 *
 * 정렬 기준이 날짜 하나뿐이라 선택지를 늘어놓는 대신 한 번 눌러 뒤집는 버튼으로 뒀다.
 * 지금 어떤 순서인지 글자로 계속 보이므로 눌러보지 않아도 상태를 알 수 있다.
 */
@Composable
private fun SortToggle(
    sortOrder: DaySortOrder,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onToggle,
            modifier = Modifier.semantics {
                contentDescription = "날짜 정렬 ${sortOrder.label}. 눌러서 ${sortOrder.toggled().label}으로 변경"
            },
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = sortOrder.label,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/**
 * [date] 에 가장 나중에 쓴 줄이 목록에서 몇 번째인지. 날마다 머리글 한 줄과 내역 줄들이 차례로 놓인다.
 * 하루 안은 쓴 순서라 최신순이면 머리글 바로 아래, 오래된순이면 그날 맨 끝이다.
 * 최신순일 때는 머리글을 가리킨다. 머리글이 맨 위에 걸리고 방금 쓴 줄이 바로 아래 보인다.
 */
private fun DailyUiState.newestIndexOf(date: LocalDate): Int? {
    var index = 0
    for (group in groups) {
        if (group.date == date) {
            return if (sortOrder == DaySortOrder.NEWEST_FIRST) index else index + group.items.size
        }
        index += 1 + group.items.size
    }
    return null
}
