package com.mq7.fakecall.schedule

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * 各厂商"自启动 / 后台管理"设置页跳转适配。
 *
 * 按候选顺序逐个尝试 startActivity（组件不存在会抛 ActivityNotFoundException 自动跳过），
 * 全部失败时退回本应用系统详情页（用户可从中进入电池/权限/自启动）。
 * 覆盖：小米/Redmi、华为、荣耀、OPPO/一加/realme（ColorOS 新旧）、vivo/iQOO、魅族、三星、中兴、一加旧版。
 */
object OemAutoStart {

    private val CANDIDATES: List<Pair<String, String>> = listOf(
        // 小米 / Redmi（MIUI / HyperOS）
        "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
        // 华为（EMUI / HarmonyOS）
        "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        "com.huawei.systemmanager" to "com.huawei.systemmanager.optimize.process.ProtectActivity",
        "com.huawei.systemmanager" to "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity",
        // 荣耀（MagicOS / 独立后）
        "com.hihonor.systemmanager" to "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        "com.hihonor.systemmanager" to "com.hihonor.systemmanager.optimize.process.ProtectActivity",
        // OPPO / 一加 / realme（ColorOS 旧版）
        "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
        "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
        // OPPO / 一加 / realme（ColorOS 新版 oplus）
        "com.oplus.safecenter" to "com.oplus.safecenter.startupapp.StartupAppListActivity",
        // 一加（氢/氧 OS 旧版）
        "com.oneplus.security" to "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity",
        // vivo / iQOO
        "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
        "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
        // 魅族
        "com.meizu.safe" to "com.meizu.safe.permission.SmartBGActivity",
        // 三星（无自启动管理，跳电池/未监视应用页）
        "com.samsung.android.lool" to "com.samsung.android.sm.battery.ui.BatteryActivity",
        // 中兴
        "com.zte.heartyservice" to "com.zte.heartyservice.setting.AutoStartActivity"
    )

    /** 尝试打开本机厂商的自启动/后台管理页；成功返回 true。 */
    fun open(context: Context): Boolean {
        for ((pkg, cls) in CANDIDATES) {
            val ok = runCatching {
                context.startActivity(
                    Intent().setComponent(ComponentName(pkg, cls))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.isSuccess
            if (ok) return true
        }
        return false
    }

    /** 打开自启动管理（优先厂商页，退回应用详情页）。 */
    fun openOrAppDetails(context: Context) {
        if (open(context)) return
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
