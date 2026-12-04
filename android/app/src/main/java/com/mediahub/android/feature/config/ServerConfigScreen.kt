package com.mediahub.android.feature.config

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Link
import com.composables.icons.lucide.Lucide
import com.mediahub.android.core.designsystem.MediaHubButton
import com.mediahub.android.core.designsystem.MediaHubCard
import com.mediahub.android.core.designsystem.MediaHubCenteredPane
import com.mediahub.android.core.designsystem.MediaHubColors
import com.mediahub.android.core.designsystem.MediaHubIcon
import com.mediahub.android.core.designsystem.MediaHubShapes
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.core.designsystem.MediaHubTextField

@Composable
fun ServerConfigScreen(
    viewModel: ServerConfigViewModel,
    onConfigured: (String) -> Unit,
) {
    val value by viewModel.serverUrl.collectAsState()
    MediaHubCenteredPane(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MediaHubShapes.Poster)
                    .background(MediaHubColors.SurfaceSelected)
                    .border(1.dp, MediaHubColors.AccentBorder, MediaHubShapes.Poster),
                contentAlignment = Alignment.Center,
            ) {
                MediaHubIcon(
                    imageVector = Lucide.Film,
                    contentDescription = null,
                    tint = MediaHubColors.AccentGlow,
                    modifier = Modifier.size(20.dp),
                )
            }
            MediaHubText("Media Hub 服务器", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        }
        MediaHubText("填写私有部署的 HTTPS 地址", color = MediaHubColors.TextMuted, fontSize = 12.sp)
        MediaHubCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = false,
            insideMargin = PaddingValues(18.dp),
        ) {
            MediaHubTextField(
                value = value,
                onValueChange = viewModel::update,
                placeholder = "https://media.example.com",
            )
            Spacer(Modifier.height(16.dp))
            MediaHubButton(
                label = "连接服务器",
                icon = Lucide.Link,
                enabled = value.isNotBlank(),
                onClick = { viewModel.save()?.let(onConfigured) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
