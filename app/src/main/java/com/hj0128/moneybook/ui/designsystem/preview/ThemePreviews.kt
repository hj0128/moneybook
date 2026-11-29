package com.hj0128.moneybook.ui.designsystem.preview

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.hj0128.moneybook.ui.designsystem.theme.MoneyBookTheme

/**
 * 라이트·다크·큰 글자·좁은 화면을 한 번에 띄우는 미리보기.
 *
 * 디자인을 고칠 때마다 기기에서 네 가지를 다 바꿔 보기는 번거롭다. 부품과 화면 미리보기에 이것 하나만 붙인다.
 * 큰 글자(200%)와 좁은 화면(320dp)은 금액이 잘리거나 줄이 넘치는지 보려고 넣었다.
 */
@Preview(name = "라이트", showBackground = true)
@Preview(name = "다크", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "글자 200%", showBackground = true, fontScale = 2f)
@Preview(name = "좁은 화면", showBackground = true, widthDp = 320)
annotation class ThemePreviews

/** 미리보기 본문을 앱 테마와 배경으로 감싼다. 동적 색상은 끈다(미리보기마다 색이 달라지면 비교가 안 된다). */
@Composable
fun PreviewSurface(content: @Composable () -> Unit) {
    MoneyBookTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box { content() }
        }
    }
}
