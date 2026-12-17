package com.mq7.fakecall.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.mq7.fakecall.MainActivity
import com.mq7.fakecall.R
import com.mq7.fakecall.data.CallSettings
import java.io.File

/**
 * 接收其他应用"分享 → 模拟来电"的音频：复制到 App 私有目录并设为接听音频。
 * 系统分享面板里出现本应用，不修改任何其他应用。
 */
class ShareReceiveActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            val uri: Uri? = intent?.let {
                if (Build.VERSION.SDK_INT >= 33) {
                    it.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    it.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            if (uri != null) {
                val name = resolveName(uri)
                val dir = File(filesDir, "shared_audio").apply { mkdirs() }
                val safeName = name.replace(Regex("[^\\w.\\-\\u4e00-\\u9fa5]"), "_")
                val dest = File(dir, System.currentTimeMillis().toString() + "_" + safeName)
                val copied = contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { out -> input.copyTo(out) }
                    true
                } ?: false
                if (copied) {
                    CallSettings.saveAnswerAudio(this, Uri.fromFile(dest).toString(), name)
                    CallSettings.saveSharePending(this, name)
                } else {
                    Toast.makeText(
                        this, getString(R.string.toast_audio_share_failed), Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }.onFailure {
            Toast.makeText(this, getString(R.string.toast_audio_share_failed), Toast.LENGTH_SHORT).show()
        }
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
        )
        finish()
    }

    private fun resolveName(uri: Uri): String {
        return runCatching {
            contentResolver.query(
                uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull().orEmpty().ifBlank { uri.lastPathSegment ?: "audio" }
    }
}
