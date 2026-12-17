package com.mq7.fakecall.telecom

import android.telecom.Connection
import android.telecom.ConnectionRequest
import android.telecom.ConnectionService
import android.telecom.PhoneAccountHandle

/**
 * 系统回调入口：TelecomManager.addNewIncomingCall() 之后，
 * 系统会调用本服务的 onCreateIncomingConnection 创建连接。
 *
 * 说明：answer/reject/disconnect/DTMF 等 ConnectionService 回调为 @hide 方法
 * （android.jar 中被移除，第三方无法 override），但设备 framework 上有默认转发
 * 实现（findConnectionForAction -> Connection.onAnswer/onReject/...），
 * 因此 Connection 的回调在标准 Telecom 上可正常触发。
 */
class SimulatedCallService : ConnectionService() {

    override fun onCreateIncomingConnection(
        connectionManagerPhoneAccount: PhoneAccountHandle,
        request: ConnectionRequest
    ): Connection {
        val extras = request.extras
        val name = extras?.getString(TelecomBridge.EXTRA_CALLER_NAME).orEmpty()
        val number = request.address?.schemeSpecificPart
            ?: extras?.getString(TelecomBridge.EXTRA_CALLER_NUMBER)
            ?: ""
        android.util.Log.i("SimulatedCallSvc", "onCreateIncomingConnection name=$name number=$number")

        return SimulatedCall(applicationContext, name, number)
    }
}
