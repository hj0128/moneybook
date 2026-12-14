package com.hj0128.moneybook.ui.more

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.hj0128.moneybook.data.prefs.LockTimeout
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.twotone.Timer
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
import com.hj0128.moneybook.ui.lock.canUseBiometric
import com.hj0128.moneybook.ui.lock.PinSetupDialog
import com.hj0128.moneybook.data.prefs.AppLockRepository
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.twotone.Password
import androidx.compose.material.icons.twotone.Fingerprint
import androidx.compose.material.icons.twotone.Lock
import com.hj0128.moneybook.ui.book.currentBookIfMany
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

class MoreViewModel(
    private val settings: SettingsRepository,
    val lock: AppLockRepository,
) : ViewModel() {

    val lockEnabled: StateFlow<Boolean> = lock.enabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val biometric: StateFlow<Boolean> = lock.biometric
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setPin(pin: String) {
        viewModelScope.launch { lock.setPin(pin) }
    }

    fun disableLock() {
        viewModelScope.launch { lock.disable() }
    }

    fun setBiometric(on: Boolean) {
        viewModelScope.launch { lock.setBiometric(on) }
    }

    val lockTimeout: StateFlow<LockTimeout> = lock.lockTimeout
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LockTimeout.IMMEDIATE)

    fun setLockTimeout(value: LockTimeout) {
        viewModelScope.launch { lock.setLockTimeout(value) }
    }

    val dynamicColor: StateFlow<Boolean> = settings.dynamicColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settings.setDynamicColor(enabled) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MoreViewModel(appContainer().settingsRepository, appContainer().appLock) }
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
        lockSection = { AppLockSection(viewModel) },
    )
}

/** 비밀번호 창이 무엇을 하러 열렸는지. */
private enum class PinFlow { NEW, DISABLE, CHANGE_VERIFY, CHANGE_NEW }

/**
 * 앱 잠금 켜고 끄기. 켜면 4자리 비밀번호를 두 번 적어 정한다.
 * 끄거나 바꿀 때는 지금 비밀번호를 먼저 묻는다. 폰을 잠깐 빌려 간 사람이 잠금을 끄지 못하게.
 */
@Composable
private fun AppLockSection(viewModel: MoreViewModel) {
    val enabled by viewModel.lockEnabled.collectAsStateWithLifecycle()
    val biometric by viewModel.biometric.collectAsStateWithLifecycle()
    val timeout by viewModel.lockTimeout.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var flow by remember { mutableStateOf<PinFlow?>(null) }

    SectionLabel("보안")
    ListItem(
        leadingContent = { IconBadge(Icons.TwoTone.Lock, BadgeColors.blue) },
        headlineContent = { Text("앱 잠금") },
        trailingContent = { Switch(checked = enabled, onCheckedChange = null) },
        modifier = Modifier.toggleable(
            value = enabled,
            role = Role.Switch,
            onValueChange = { on -> flow = if (on) PinFlow.NEW else PinFlow.DISABLE },
        ),
    )
    if (enabled) {
        if (context.canUseBiometric()) {
            ListItem(
                leadingContent = { IconBadge(Icons.TwoTone.Fingerprint, BadgeColors.teal) },
                headlineContent = { Text("지문으로 풀기") },
                trailingContent = { Switch(checked = biometric, onCheckedChange = null) },
                modifier = Modifier.toggleable(value = biometric, role = Role.Switch, onValueChange = viewModel::setBiometric),
            )
        }
        LockTimeoutRow(selected = timeout, onSelect = viewModel::setLockTimeout)
        MenuRow(Icons.TwoTone.Password, BadgeColors.indigo, "비밀번호 바꾸기") { flow = PinFlow.CHANGE_VERIFY }
    }

    flow?.let { current ->
        PinSetupDialog(
            verifyCurrent = current == PinFlow.DISABLE || current == PinFlow.CHANGE_VERIFY,
            check = viewModel.lock::matches,
            onDone = { pin ->
                flow = when (current) {
                    PinFlow.NEW, PinFlow.CHANGE_NEW -> { viewModel.setPin(pin); null }
                    PinFlow.DISABLE -> { viewModel.disableLock(); null }
                    PinFlow.CHANGE_VERIFY -> PinFlow.CHANGE_NEW
                }
            },
            onDismiss = { flow = null },
        )
    }
}

/** 잠금 시간. 누르면 바로 / 1분 / 5분 중에서 고른다. 고른 값은 줄 오른쪽에 보인다. */
@Composable
private fun LockTimeoutRow(selected: LockTimeout, onSelect: (LockTimeout) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ListItem(
        leadingContent = { IconBadge(Icons.TwoTone.Timer, BadgeColors.orange) },
        headlineContent = { Text("잠금 시간") },
        trailingContent = {
            // 고른 값 옆에서 메뉴가 열리도록 값에 붙인다.
            Box {
                Text(
                    text = selected.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    LockTimeout.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(if (option == LockTimeout.IMMEDIATE) "나가면 바로" else "${option.label} 뒤") },
                            trailingIcon = {
                                if (option == selected) Icon(Icons.Rounded.Check, contentDescription = "선택됨")
                            },
                            onClick = {
                                expanded = false
                                onSelect(option)
                            },
                        )
                    }
                }
            }
        },
        modifier = Modifier.clickable { expanded = true },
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
    lockSection: @Composable () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        topBar = { MbTopAppBar(title = "더보기", onBack = null, book = currentBookIfMany()) },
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

            lockSection()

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
