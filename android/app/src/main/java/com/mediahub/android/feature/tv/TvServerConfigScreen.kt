package com.mediahub.android.feature.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.mediahub.android.BuildConfig
import com.mediahub.android.core.designsystem.MediaHubText

/**
 * 电视端服务器地址配置页。
 */
@Composable
internal fun TvServerConfigScreen(
    initialUrl: String,
    canCancel: Boolean,
    onSaved: (String) -> Unit,
    onCancel: () -> Unit = {},
) {
    var inputUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val inputFocusRequester = remember { FocusRequester() }

    BackHandler(enabled = canCancel) {
        onCancel()
    }

    LaunchedEffect(Unit) {
        runCatching { inputFocusRequester.requestFocus() }
    }

    fun submit() {
        val normalized = normalizeTvServerUrl(inputUrl)
        if (normalized == null) {
            errorMessage = if (BuildConfig.DEBUG) {
                "请输入有效的 http:// 或 https:// 服务器地址"
            } else {
                "请输入有效的 https:// 服务器地址"
            }
        } else {
            errorMessage = null
            onSaved(normalized)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Canvas)
            .padding(horizontal = TvSpacing.SafeHorizontal, vertical = TvSpacing.SafeVertical),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 520.dp, max = 680.dp)
                .clip(TvShapes.Dialog)
                .background(TvColors.Surface)
                .border(1.dp, TvColors.BorderMuted, TvShapes.Dialog)
                .padding(36.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MediaHubText(
                    text = "配置服务器地址",
                    color = TvColors.TextPrimary,
                    fontSize = TvTypography.PageTitle,
                    fontWeight = FontWeight.Bold,
                )
                MediaHubText(
                    text = if (BuildConfig.DEBUG) {
                        "输入 Media Hub 服务地址（调试版支持 http://10.0.2.2:端口 或 https://）。"
                    } else {
                        "输入 Media Hub 的 HTTPS 服务地址。"
                    },
                    color = TvColors.TextSecondary,
                    fontSize = TvTypography.Body,
                )
            }

            TvTextInputField(
                label = "服务器地址",
                value = inputUrl,
                onValueChange = {
                    inputUrl = it.take(2048)
                    errorMessage = null
                },
                placeholder = if (BuildConfig.DEBUG) "http://10.0.2.2:18080" else "https://media.example.com",
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
                onSubmit = ::submit,
                modifier = Modifier.focusRequester(inputFocusRequester),
            )

            errorMessage?.let { message ->
                MediaHubText(
                    text = message,
                    color = TvColors.Danger,
                    fontSize = TvTypography.Body,
                    fontWeight = FontWeight.Medium,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
            ) {
                if (canCancel) {
                    TvFocusableButton(
                        label = "取消",
                        icon = Lucide.X,
                        variant = TvButtonVariant.Secondary,
                        onClick = onCancel,
                    )
                }
                TvFocusableButton(
                    label = "保存地址",
                    icon = Lucide.Check,
                    variant = TvButtonVariant.Primary,
                    onClick = ::submit,
                )
            }
        }
    }
}
