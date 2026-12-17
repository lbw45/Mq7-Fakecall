package com.mq7.fakecall.telecom

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.telecom.Connection
import android.telecom.DisconnectCause
import android.telecom.PhoneAccount
import android.util.Log
import com.mq7.fakecall.data.CallSettings

/**
 * 一次模拟来电的连接对象：
 * - 创建即振铃（setRinging），系统拨号器弹出真实来电界面
 * - 接听后进入通话态并循环播放预设音频
 * - 通话中按下拨号键（DTMF）时，若该键配置了预设声音则播放
 * - 挂断/拒接时清理所有资源
 */
class SimulatedCall(
    private val context: Context,
    private val callerName: String,
    private val callerNumber: String
) : Connection() {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var player: MediaPlayer? = null
    private var dtmfPlayer: MediaPlayer? = null  // 按键音独立播放器：不打断接听循环音频
    private var answered = false
    private val ringTimeoutHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val ringTimeoutRunnable = Runnable {
        // 响铃超时无人接听：按真实来电行为转"未接来电"
        if (!answered) close(DisconnectCause.MISSED)
    }

    init {
        val shownName = callerName.ifBlank { callerNumber }
        setAddress(
            Uri.fromParts(PhoneAccount.SCHEME_TEL, callerNumber, null),
            PRESENTATION_ALLOWED
        )
        setCallerDisplayName(shownName, PRESENTATION_ALLOWED)
        setConnectionCapabilities(CAPABILITY_MUTE)
        setRinging()
        val timeoutSeconds = CallSettings.ringTimeoutSeconds(context)
        if (timeoutSeconds > 0) {
            ringTimeoutHandler.postDelayed(ringTimeoutRunnable, timeoutSeconds * 1_000L)
        }
    }

    override fun onAnswer() {
        Log.i(TAG, "onAnswer -> setActive")
        answered = true
        ringTimeoutHandler.removeCallbacks(ringTimeoutRunnable)
        setActive()
        runCatching { audioManager.mode = AudioManager.MODE_IN_COMMUNICATION }
            .onFailure { Log.w(TAG, "setAudioMode failed", it) }
        playAnswerAudio()
    }

    override fun onAnswer(videoState: Int) {
        Log.i(TAG, "onAnswer(videoState=$videoState)")
        onAnswer()
    }

    override fun onReject() {
        ringTimeoutHandler.removeCallbacks(ringTimeoutRunnable)
        close(DisconnectCause.REJECTED)
    }

    override fun onDisconnect() {
        ringTimeoutHandler.removeCallbacks(ringTimeoutRunnable)
        close(DisconnectCause.LOCAL)
    }

    override fun onAbort() {
        ringTimeoutHandler.removeCallbacks(ringTimeoutRunnable)
        close(DisconnectCause.CANCELED)
    }

    /** 通话中拨号键盘按键回调：按键音已配置则播放对应声音。 */
    override fun onPlayDtmfTone(digit: Char) {
        val soundUri = CallSettings.keySoundUri(context, digit) ?: return
        playOnce(Uri.parse(soundUri))
    }

    // ---- 音频 ----

    private fun voiceAttributes(): AudioAttributes {
        return AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    private fun playAnswerAudio() {
        val uriText = CallSettings.answerAudioUri(context)
        if (uriText.isBlank()) return  // 未配置接听音频：保持静音通话
        runCatching {
            player?.release()
            val p = MediaPlayer()
            p.setAudioAttributes(voiceAttributes())
            p.setDataSource(context, Uri.parse(uriText))
            p.isLooping = true
            p.prepare()
            p.start()
            player = p
        }.onFailure { Log.w(TAG, "接听音频播放失败", it) }
    }

    private fun playOnce(uri: Uri) {
        runCatching {
            dtmfPlayer?.release()
            val p = MediaPlayer()
            p.setAudioAttributes(voiceAttributes())
            p.setDataSource(context, uri)
            p.isLooping = false
            p.setOnCompletionListener {
                it.release()
                if (dtmfPlayer === it) dtmfPlayer = null
            }
            p.prepare()
            p.start()
            dtmfPlayer = p
        }.onFailure { Log.w(TAG, "按键音播放失败: $uri", it) }
    }

    private fun releasePlayer() {
        runCatching {
            player?.let { p ->
                if (p.isPlaying) p.stop()
                p.release()
            }
        }
        player = null
        runCatching {
            dtmfPlayer?.let { p ->
                if (p.isPlaying) p.stop()
                p.release()
            }
        }
        dtmfPlayer = null
    }

    // ---- 结束 ----

    private fun close(cause: Int) {
        Log.i(TAG, "close cause=$cause")
        releasePlayer()
        runCatching { audioManager.mode = AudioManager.MODE_NORMAL }
        setDisconnected(DisconnectCause(cause))
        destroy()
    }

    companion object {
        private const val TAG = "SimulatedCall"
        // TelecomManager.PRESENTATION_ALLOWED 的值（避免额外依赖导入）
        private const val PRESENTATION_ALLOWED = 1
    }
}
