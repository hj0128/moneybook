package com.hj0128.moneybook.ui.more

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.twotone.AutoStories
import androidx.compose.material.icons.twotone.Category
import androidx.compose.material.icons.twotone.CloudUpload
import androidx.compose.material.icons.twotone.EventRepeat
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Savings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hj0128.moneybook.appContainer
import com.hj0128.moneybook.data.prefs.SettingsRepository
import com.hj0128.moneybook.ui.designsystem.component.BadgeColors
import com.hj0128.moneybook.ui.designsystem.component.IconBadge
import com.hj0128.moneybook.ui.designsystem.component.MbTopAppBar
import com.hj0128.moneybook.ui.designsystem.component.SectionLabel
import com.hj0128.moneybook.ui.designsystem.preview.PreviewSurface
import com.hj0128.moneybook.ui.designsystem.preview.ThemePreviews
import com.hj0128.moneybook.ui.designsystem.theme.supportsDynamicColor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MoreViewModel(private val settings: SettingsRepository) : ViewModel() {

    val dynamicColor: StateFlow<Boolean> = settings.dynamicColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settings.setDynamicColor(enabled) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MoreViewModel(appContainer().settingsRepository) }
        }
    }
}

/**
 * 하단 바의 '더보기'. 가끔 여는 관리 화면과 설정을 모은다.
 *
 * 예전에는 원장 위쪽 ⋮ 메뉴에 있었다. 메뉴는 열기 전에는 무엇이 있는지 보이지 않아,
 * 예산·고정 지출 같은 기능이 있는 줄도 모르고 지나치기 쉬웠다.
 * 자주 보는 예산은 '통계'에서도 바로 열 수 있다.
 */
@Composable
fun MoreScreen(
    onManageCategories: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenBackup: () -> Unit,
    onManageBooks: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MoreViewModel = viewModel(factory = MoreViewModel.Factory),
) {
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
    MoreContent(
        onManageCategories = onManageCategories,
        onOpenBudget = onOpenBudget,
        onOpenRecurring = onOpenRecurring,
        onOpenBackup = onOpenBackup,
        onManageBooks = onManageBooks,
        dynamicColor = dynamicColor,
        showDynamicColor = supportsDynamicColor(),
        onDynamicColorChange = viewModel::setDynamicColor,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreContent(
    onManageCategories: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenBackup: () -> Unit,
    onManageBooks: () -> Unit,
    dynamicColor: Boolean,
    showDynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { MbTopAppBar(title = "더보기", onBack = null) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SectionLabel("가계부")
            MenuRow(Icons.TwoTone.Savings, BadgeColors.pink, "예산", onOpenBudget)
            MenuRow(Icons.TwoTone.EventRepeat, BadgeColors.blue, "고정 지출", onOpenRecurring)
            MenuRow(Icons.TwoTone.Category, BadgeColors.orange, "카테고리 관리", onManageCategories)
            MenuRow(Icons.TwoTone.AutoStories, BadgeColors.teal, "가계부 관리", onManageBooks)

            SectionLabel("데이터")
            MenuRow(Icons.TwoTone.CloudUpload, BadgeColors.indigo, "백업 / 내보내기", onOpenBackup)

            if (showDynamicColor) {
                SectionLabel("화면")
                ListItem(
                    leadingContent = { IconBadge(Icons.TwoTone.Palette, BadgeColors.purple) },
                    headlineContent = { Text("배경화면 색 쓰기") },
                    supportingContent = {
                        Text("끄면 앱 고유 색을 씁니다. 수입·지출 색은 바뀌지 않습니다.")
                    },
                    trailingContent = { Switch(checked = dynamicColor, onCheckedChange = null) },
                    modifier = Modifier.toggleable(
                        value = dynamicColor,
                        role = Role.Switch,
                        onValueChange = onDynamicColorChange,
                    ),
                )
            }
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, color: Color, title: String, onClick: () -> Unit) {
    ListItem(
        leadingContent = { IconBadge(icon, color) },
        headlineContent = { Text(title) },
        trailingContent = {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@ThemePreviews
@Composable
private fun MoreContentPreview() {
    PreviewSurface {
        MoreContent(
            onManageCategories = {},
            onOpenBudget = {},
            onOpenRecurring = {},
            onOpenBackup = {},
            onManageBooks = {},
            dynamicColor = false,
            showDynamicColor = true,
            onDynamicColorChange = {},
        )
    }
}
