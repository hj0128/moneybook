package com.hj0128.moneybook.ui.lock

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.hj0128.moneybook.data.prefs.AppLockRepository
import com.hj0128.moneybook.ui.designsystem.theme.Spacing
import kotlinx.coroutines.launch

/** 이 기기에서 지문(또는 얼굴)으로 풀 수 있는지. 등록된 생체 정보가 없으면 false. */
fun Context.canUseBiometric(): Boolean =
    BiometricManager.from(this).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

/** 시스템 지문 창을 띄운다. 성공하면 [onSuccess]. 취소나 실패는 비밀번호로 풀면 되니 따로 알리지 않는다. */
fun FragmentActivity.promptBiometric(onSuccess: () -> Unit) {
    val prompt = BiometricPrompt(
        this,
        ContextCompat.getMainExecutor(this),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
        },
    )
    prompt.authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("MoneyBook 잠금 풀기")
            .setNegativeButtonText("비밀번호")
            .setAllowedAuthenticators(BIOMETRIC_WEAK)
            .build(),
    )
}

/**
 * 잠금 화면. 앱 전체를 덮는다. 아래 화면은 그대로 살아 있어 풀면 보던 곳으로 돌아간다.
 * 지문을 켰으면 뜨자마자 지문 창을 한 번 띄운다.
 */
@Composable
fun LockScreen(repository: AppLockRepository, biometric: Boolean) {
    val activity = LocalActivity.current as? FragmentActivity
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    val canBiometric = biometric && activity?.canUseBiometric() == true

    LaunchedEffect(canBiometric) {
        if (canBiometric) activity?.promptBiometric(repository::unlockByBiometric)
    }
    // 잠긴 채 뒤로가기를 누르면 앱을 내린다. 아래 화면으로 빠져나가면 안 된다.
    BackHandler { activity?.moveTaskToBack(true) }

    Surface(modifier = Modifier.fillMaxSize()) {
        PinEntry(
            title = "비밀번호",
            error = error,
            onBiometric = if (canBiometric) ({ activity?.promptBiometric(repository::unlockByBiometric) }) else null,
            onComplete = { pin ->
                scope.launch {
                    if (!repository.unlock(pin)) error = "비밀번호가 맞지 않습니다."
                }
            },
        )
    }
}

/**
 * 비밀번호 정하기(두 번 입력) 또는 지금 비밀번호 확인. 더보기의 앱 잠금에서 연다.
 * [verifyCurrent] 면 지금 비밀번호를 한 번 묻고 [onDone] 에 그 값을 넘긴다.
 */
@Composable
fun PinSetupDialog(
    verifyCurrent: Boolean,
    check: suspend (String) -> Boolean,
    onDone: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var first by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.safeDrawingPadding()) {
                TextButton(onClick = onDismiss, modifier = Modifier.padding(Spacing.s)) { Text("취소") }
                PinEntry(
                    title = when {
                        verifyCurrent -> "지금 비밀번호"
                        first == null -> "새 비밀번호"
                        else -> "한 번 더"
                    },
                    error = error,
                    // 단계가 바뀌면 점을 비운다.
                    resetKey = first,
                    onBiometric = null,
                    onComplete = { pin ->
                        when {
                            verifyCurrent -> scope.launch {
                                if (check(pin)) onDone(pin) else error = "비밀번호가 맞지 않습니다."
                            }
                            first == null -> {
                                first = pin
                                error = null
                            }
                            pin == first -> onDone(pin)
                            else -> {
                                first = null
                                error = "두 번 적은 것이 다릅니다. 처음부터 다시 적어 주세요."
                            }
                        }
                    },
                )
            }
        }
    }
}

/** 점 네 개와 숫자판. 네 자리를 다 누르면 [onComplete] 하고 비운다. */
@Composable
private fun PinEntry(
    title: String,
    error: String?,
    onBiometric: (() -> Unit)?,
    onComplete: (String) -> Unit,
    resetKey: Any? = null,
) {
    var pin by remember(resetKey) { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(Spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(Spacing.l))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            repeat(AppLockRepository.PIN_LENGTH) { index ->
                val filled = index < pin.length
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
        Spacer(Modifier.height(Spacing.m))
        Text(
            text = error.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.heightIn(min = 20.dp),
        )
        Spacer(Modifier.weight(1f))

        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("bio", "0", "del"))
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .then(
                                when {
                                    key == "bio" && onBiometric == null -> Modifier
                                    key == "bio" -> Modifier.clickable(onClickLabel = "지문으로 풀기") { onBiometric?.invoke() }
                                    key == "del" -> Modifier.clickable(onClickLabel = "한 자리 지우기") { pin = pin.dropLast(1) }
                                    else -> Modifier.clickable {
                                        if (pin.length < AppLockRepository.PIN_LENGTH) {
                                            pin += key
                                            if (pin.length == AppLockRepository.PIN_LENGTH) {
                                                val done = pin
                                                pin = ""
                                                onComplete(done)
                                            }
                                        }
                                    }
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (key) {
                            "bio" -> if (onBiometric != null) Icon(Icons.Rounded.Fingerprint, contentDescription = "지문으로 풀기")
                            "del" -> Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "한 자리 지우기")
                            else -> Text(key, style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(Spacing.l))
    }
}
