package com.mediahub.android.feature.tv

import com.mediahub.android.BuildConfig
import java.net.URI

/**
 * 校验并规范化电视端服务器地址。
 * Release 模式仅允许 HTTPS；Debug 模式额外允许 HTTP（方便连接模拟器宿主机 10.0.2.2）。
 */
internal fun normalizeTvServerUrl(
    raw: String,
    allowCleartext: Boolean = BuildConfig.DEBUG,
): String? {
    val trimmed = raw.trim().trimEnd('/')
    if (trimmed.isEmpty() || trimmed.length > 2048) return null
    val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null
    val schemeAllowed = scheme == "https" || (allowCleartext && scheme == "http")
    if (!schemeAllowed) return null
    if (uri.host.isNullOrBlank()) return null
    if (uri.userInfo != null || uri.query != null || uri.fragment != null) return null
    return trimmed
}
