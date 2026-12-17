package com.mq7.fakecall.telecom

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager

/**
 * 系统电话账户的桥接层：注册账户、检查启用状态、发起来电。
 *
 * 原理：把本应用注册为一个 CAPABILITY_CALL_PROVIDER 电话账户后，
 * 通过 TelecomManager.addNewIncomingCall() 让系统用原生拨号器弹出真实来电。
 */
object TelecomBridge {

    const val ACCOUNT_ID = "mq7_sim_account"
    const val EXTRA_CALLER_NAME = "mq7_caller_name"
    const val EXTRA_CALLER_NUMBER = "mq7_caller_number"

    private fun accountHandle(context: Context): PhoneAccountHandle {
        return PhoneAccountHandle(
            ComponentName(context, SimulatedCallService::class.java),
            ACCOUNT_ID
        )
    }

    private fun telecomManager(context: Context): TelecomManager {
        return context.getSystemService(TelecomManager::class.java)
    }

    /** 注册（或按新名字更新）电话账户。label 会显示为来电的"运营商"名。 */
    fun registerAccount(context: Context, label: String): Boolean {
        return runCatching {
            val account = PhoneAccount.Builder(accountHandle(context), label)
                .setCapabilities(PhoneAccount.CAPABILITY_CALL_PROVIDER)
                .addSupportedUriScheme(PhoneAccount.SCHEME_TEL)
                .build()
            telecomManager(context).registerPhoneAccount(account)
            true
        }.getOrDefault(false)
    }

    /** 账户是否已启用。未启用时 addNewIncomingCall 无效，必须先引导用户开启。 */
    fun isAccountEnabled(context: Context): Boolean {
        return runCatching {
            telecomManager(context).getPhoneAccount(accountHandle(context))?.isEnabled == true
        }.getOrDefault(false)
    }

    /** 打开系统"通话账户"设置页，让用户手动启用本应用账户。 */
    fun openAccountSettings(context: Context) {
        fun open(intent: android.content.Intent): Boolean = runCatching {
            context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess

        val opened = runCatching { open(android.content.Intent(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS)) }
            .getOrDefault(false)
        if (!opened) {
            // 个别系统没有"通话账户"设置页时，退回应用详情页
            open(
                android.content.Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        }
    }

    /**
     * 发起来电。必须在账户已启用时调用，否则系统静默忽略。
     */
    fun placeIncomingCall(context: Context, callerName: String, callerNumber: String): Boolean {
        return runCatching {
            val normalized = callerNumber.trim()
            val extras = Bundle().apply {
                putParcelable(
                    TelecomManager.EXTRA_INCOMING_CALL_ADDRESS,
                    Uri.fromParts(PhoneAccount.SCHEME_TEL, normalized, null)
                )
                putString(EXTRA_CALLER_NAME, callerName.trim())
                putString(EXTRA_CALLER_NUMBER, normalized)
            }
            telecomManager(context).addNewIncomingCall(accountHandle(context), extras)
            true
        }.getOrDefault(false)
    }
}
