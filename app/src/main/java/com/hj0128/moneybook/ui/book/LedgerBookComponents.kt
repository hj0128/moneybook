package com.hj0128.moneybook.ui.book

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hj0128.moneybook.ui.designsystem.component.SheetTitle
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import com.hj0128.moneybook.MainActivity
import com.hj0128.moneybook.MoneyBookApp
import com.hj0128.moneybook.data.book.LedgerBook
import com.hj0128.moneybook.ui.designsystem.component.PaletteGrid
import com.hj0128.moneybook.ui.designsystem.theme.CategoryPalette
import com.hj0128.moneybook.util.formatWon
import kotlinx.coroutines.launch

/**
 * 지금 보는 가계부 이름. 가계부가 한 권뿐이면 null 이다.
 *
 * 한 권만 쓰는 사람에게 "가계부"라는 이름을 화면마다 붙여 봐야 뜻이 없다.
 * 여러 권일 때만 입력·백업 화면에 붙여 엉뚱한 가계부에 적는 일을 막는다.
 */
@Composable
fun currentBookNameIfMany(): String? {
    val container = (LocalContext.current.applicationContext as MoneyBookApp).container
    val books by container.ledgerBooks.books.collectAsStateWithLifecycle(initialValue = emptyList())
    return books.takeIf { it.size > 1 }?.firstOrNull { it.id == container.currentBookId }?.name
}

/**
 * 가계부를 바꾼 뒤 화면을 처음부터 다시 띄운다.
 *
 * 떠 있는 화면들의 ViewModel 은 앞 가계부를 붙잡고 있다. 태스크를 비우고 새로 띄우면
 * ViewModel 이 모두 버려지고, 새 화면은 새 가계부로 만들어진다. 프로세스는 그대로라 금방 뜬다.
 */
fun Activity.reopenForBook() {
    // 사람이 앱을 떠난 게 아니니 잠그지 않는다.
    (application as MoneyBookApp).container.appLock.onReopening()
    startActivity(
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )
}

/**
 * 지금 보는 가계부. 가계부가 한 권뿐이면 null 이다(이름 줄을 감춘다).
 * 하단 바의 어느 탭에서든 같은 자리에서 가계부를 바꿀 수 있게, 탭마다 상단 바에 이 값을 넘긴다.
 */
@Composable
fun currentBookIfMany(
    viewModel: LedgerBookViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = LedgerBookViewModel.Factory),
): LedgerBook? {
    val books by viewModel.books.collectAsStateWithLifecycle()
    return books.takeIf { it.size > 1 }?.firstOrNull { it.id == viewModel.currentBookId }
}

/** [BookChip] 과 고르는 창을 한데 묶었다. 누르면 창이 열리고, 고르면 그 가계부로 바뀐다. */
@Composable
fun BookSwitchChip(
    book: LedgerBook,
    modifier: Modifier = Modifier,
    viewModel: LedgerBookViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = LedgerBookViewModel.Factory),
) {
    var choosing by remember { mutableStateOf(false) }
    BookChip(book = book, onClick = { choosing = true }, modifier = modifier)
    if (choosing) LedgerBookSheet(viewModel = viewModel, onDismiss = { choosing = false })
}

/**
 * 가계부 화면 맨 위의 "[책] 집 ▾". 누르면 가계부를 고르는 창이 열린다.
 * 아이콘은 더보기의 가계부 관리와 같은 책 모양이고, 그 가계부 색으로 칠한다.
 */
@Composable
fun BookChip(book: LedgerBook, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            // 누르는 곳은 아이콘 앞으로 조금 넓히되, 아이콘은 밑의 제목과 같은 왼쪽 선에 둔다.
            .offset(x = -Spacing.xs)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = "가계부 바꾸기", onClick = onClick)
            .padding(start = Spacing.xs, end = Spacing.xxs, top = Spacing.xxs, bottom = Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoStories,
            contentDescription = null,
            tint = Color(book.colorArgb),
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(Spacing.xs + Spacing.xxs))
        Text(
            text = book.name,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            Icons.Rounded.ArrowDropDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun BookDot(colorArgb: Int, size: Int = 12) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Color(colorArgb)),
    )
}

/**
 * 가계부 고르기. 누르면 바로 그 가계부로 바뀐다.
 * 이번 달 지출을 함께 적어, 열어 보지 않고도 어느 쪽에 얼마 썼는지 알 수 있게 한다.
 *
 * 고르기만 한다. 만들고 고치는 일은 메뉴의 가계부 관리에 있다. 자주 하는 일이 아닌데
 * 여기 두면 가계부를 바꾸려고 열 때마다 목록이 길어진다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerBookSheet(
    viewModel: LedgerBookViewModel,
    onDismiss: () -> Unit,
) {
    val books by viewModel.books.collectAsStateWithLifecycle()
    val expenses by viewModel.monthExpenses.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.loadMonthExpenses() }

    fun open(book: LedgerBook) {
        scope.launch {
            viewModel.switchTo(book)
            activity?.reopenForBook()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle("가계부")
        books.forEach { book ->
            val current = book.id == viewModel.currentBookId
            ListItem(
                leadingContent = { BookDot(book.colorArgb) },
                headlineContent = { Text(book.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                supportingContent = expenses[book.id]?.let { { Text("이번 달 지출 ${it.formatWon()}") } },
                trailingContent = if (current) {
                    { Icon(Icons.Rounded.Check, contentDescription = "지금 보는 가계부", tint = MaterialTheme.colorScheme.primary) }
                } else {
                    null
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable(onClickLabel = "${book.name} 열기") {
                    if (current) onDismiss() else open(book)
                },
            )
        }
        Spacer(Modifier.height(Spacing.l))
    }
}

/**
 * 가계부 만들기·고치기. 이름과 색만 정한다.
 * 새 가계부는 다른 가계부가 안 쓴 색을 먼저 골라 둔다. 같은 색이면 맨 위 점만으로는 구별이 안 된다.
 */
@Composable
fun BookDialog(
    book: LedgerBook?,
    usedColors: List<Int>,
    onSave: suspend (name: String, colorArgb: Int) -> Result<Unit>,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(book?.name.orEmpty()) }
    var color by remember {
        mutableStateOf(book?.colorArgb ?: CategoryPalette.firstOrNull { it !in usedColors } ?: CategoryPalette.first())
    }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (book == null) "새 가계부" else "가계부 수정") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.replace("\n", "").take(LedgerBook.MAX_NAME_LENGTH)
                        error = null
                    },
                    label = { Text("이름") },
                    placeholder = { Text("예: 내 용돈") },
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(Spacing.s))
                Text(
                    text = "색상",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Spacing.s),
                )
                PaletteGrid(selected = color, onSelect = { color = it })
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    scope.launch {
                        onSave(name, color)
                            .onSuccess { onDismiss() }
                            .onFailure { error = it.message }
                    }
                },
                enabled = name.isNotBlank(),
            ) { Text(if (book == null) "만들기" else "저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )
}
