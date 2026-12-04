package com.mediahub.android.feature.tv

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration

/**
 * 电视/投影仪设备能力快照，便于纯函数单元测试。
 */
internal data class TvDeviceCapabilities(
    val uiModeType: Int,
    val hasTouchscreen: Boolean,
    val hasLeanback: Boolean,
)

/**
 * 纯函数判断当前设备是否应进入 10-foot 电视/投影仪观看模式：
 * 1. 系统 UI 模式为电视；
 * 2. 或具备 Leanback 特性；
 * 3. 或不具备触屏硬件（如部分投影仪、电视盒子）。
 */
internal fun isTvDevice(capabilities: TvDeviceCapabilities): Boolean =
    capabilities.uiModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
        capabilities.hasLeanback ||
        !capabilities.hasTouchscreen

/**
 * 从 Android Context 读取系统能力并判断是否为电视/投影仪设备。
 */
internal fun isTvDevice(context: Context): Boolean {
    val uiModeManager = context.getSystemService(UiModeManager::class.java)
    val uiModeType = uiModeManager?.currentModeType
        ?: (context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK)
    val packageManager = context.packageManager
    return isTvDevice(
        TvDeviceCapabilities(
            uiModeType = uiModeType,
            hasTouchscreen = packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN),
            hasLeanback = packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK),
        ),
    )
}
