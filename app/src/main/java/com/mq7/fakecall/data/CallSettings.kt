package com.mq7.fakecall.data

import android.content.Context
import org.json.JSONObject

/**
 * 应用配置存储（SharedPreferences）。
 * 自有 key 命名；接听音频与按键音映射是持久配置，通话对象直接读取。
 */
object CallSettings {

    private const val PREFS = "mq7_call_prefs"

    private const val K_CALLER_NAME = "caller_name"
    private const val K_CALLER_NUMBER = "caller_number"
    private const val K_DELAY_SECONDS = "delay_seconds"
    private const val K_SCHEDULE_SET = "schedule_set"        // 用户是否主动设置过启动时间
    private const val K_RING_SET = "ring_set"                // 用户是否主动设置过响铃时长
    private const val K_ANSWER_AUDIO_URI = "answer_audio_uri"
    private const val K_ANSWER_AUDIO_NAME = "answer_audio_name"
    private const val K_KEY_SOUNDS = "key_sounds_json" // {"1":"uri","2":...}
    private const val K_PROVIDER_LABEL = "provider_label"
    private const val K_RING_TIMEOUT_SECONDS = "ring_timeout_seconds"
    private const val K_SCHEDULED_AT = "scheduled_at"       // 已预约触发时刻(epoch ms, 0=无)
    private const val K_EXACT_AT = "exact_at"               // 精确时刻触发时刻(epoch ms)
    private const val K_EXACT_LABEL = "exact_label"         // 精确时刻显示 HH:mm
    private const val K_EXACT_TOMORROW = "exact_tomorrow"   // 已过时刻自动顺延到明天
    private const val K_BG_HINT_SHOWN = "bg_hint_shown"     // 已展示过"保持后台"提示
    private const val K_AUTOSTART_DONE = "autostart_done"   // 已引导开启自启动
    private const val K_PHONE_PERM_ASKED = "phone_perm_asked" // 首次启动已弹过电话权限请求
    private const val K_SHARE_PENDING = "share_pending_name"   // 分享导入待提示的音频名
    private const val K_TOP_WARN_IGNORE = "top_warn_ignore"     // 顶部提醒被忽略的项(battery/autostart)

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ---- 来电信息 ----

    /** 电话账户显示名（来电界面上的"运营商"名）。 */
    fun providerLabel(context: Context): String =
        prefs(context).getString(K_PROVIDER_LABEL, "Mq7").orEmpty().ifBlank { "Mq7" }

    fun saveProviderLabel(context: Context, label: String) {
        prefs(context).edit().putString(K_PROVIDER_LABEL, label).apply()
    }

    fun saveCaller(context: Context, name: String, number: String) {
        prefs(context).edit()
            .putString(K_CALLER_NAME, name)
            .putString(K_CALLER_NUMBER, number)
            .apply()
    }

    fun callerName(context: Context): String =
        prefs(context).getString(K_CALLER_NAME, "").orEmpty()

    fun callerNumber(context: Context): String =
        prefs(context).getString(K_CALLER_NUMBER, "").orEmpty()

    // ---- 定时 ----

    fun saveDelaySeconds(context: Context, seconds: Int) {
        prefs(context).edit().putInt(K_DELAY_SECONDS, seconds).apply()
    }

    fun delaySeconds(context: Context): Int =
        prefs(context).getInt(K_DELAY_SECONDS, 10)

    /** 启动时间是否被用户主动设置过（用于总结卡"待设置"判定）。 */
    fun saveScheduleSet(context: Context, set: Boolean) {
        prefs(context).edit().putBoolean(K_SCHEDULE_SET, set).apply()
    }

    fun isScheduleSet(context: Context): Boolean =
        prefs(context).getBoolean(K_SCHEDULE_SET, false)

    // ---- 接听音频 ----

    fun saveAnswerAudio(context: Context, uri: String, displayName: String) {
        prefs(context).edit()
            .putString(K_ANSWER_AUDIO_URI, uri)
            .putString(K_ANSWER_AUDIO_NAME, displayName)
            .apply()
    }

    fun clearAnswerAudio(context: Context) {
        prefs(context).edit()
            .remove(K_ANSWER_AUDIO_URI)
            .remove(K_ANSWER_AUDIO_NAME)
            .apply()
    }

    fun answerAudioUri(context: Context): String =
        prefs(context).getString(K_ANSWER_AUDIO_URI, "").orEmpty()

    fun answerAudioName(context: Context): String =
        prefs(context).getString(K_ANSWER_AUDIO_NAME, "").orEmpty()

    // ---- 振铃超时 ----

    /** 响铃 N 秒无人接则自动转"未接来电"；0 = 不超时。默认 45 秒（贴近真实来电行为）。 */
    fun saveRingTimeoutSeconds(context: Context, seconds: Int) {
        prefs(context).edit().putInt(K_RING_TIMEOUT_SECONDS, seconds).apply()
    }

    fun ringTimeoutSeconds(context: Context): Int =
        prefs(context).getInt(K_RING_TIMEOUT_SECONDS, 45)

    // ---- 已预约时刻（取消定时仅在真实存在预约时显示 / 过期对账） ----

    fun saveScheduledAt(context: Context, at: Long) {
        prefs(context).edit().putLong(K_SCHEDULED_AT, at).apply()
    }

    fun scheduledAt(context: Context): Long =
        prefs(context).getLong(K_SCHEDULED_AT, 0L)

    // ---- 精确时刻（罗盘设定）持久化：重启后展示保持一致 ----

    fun saveExact(context: Context, triggerAt: Long, label: String, tomorrow: Boolean) {
        prefs(context).edit()
            .putLong(K_EXACT_AT, triggerAt)
            .putString(K_EXACT_LABEL, label)
            .putBoolean(K_EXACT_TOMORROW, tomorrow)
            .apply()
    }

    fun clearExact(context: Context) {
        prefs(context).edit()
            .remove(K_EXACT_AT)
            .remove(K_EXACT_LABEL)
            .remove(K_EXACT_TOMORROW)
            .apply()
    }

    fun exactAt(context: Context): Long = prefs(context).getLong(K_EXACT_AT, 0L)

    fun exactLabel(context: Context): String =
        prefs(context).getString(K_EXACT_LABEL, "").orEmpty()

    fun exactTomorrow(context: Context): Boolean =
        prefs(context).getBoolean(K_EXACT_TOMORROW, false)

    // ---- "保持后台"首次提示 ----

    fun bgHintShown(context: Context): Boolean =
        prefs(context).getBoolean(K_BG_HINT_SHOWN, false)

    fun saveBgHintShown(context: Context) {
        prefs(context).edit().putBoolean(K_BG_HINT_SHOWN, true).apply()
    }

    // ---- 自启动引导（无法程序检测，引导开启即记已处理） ----

    private const val K_AUTOSTART_MIGRATED = "autostart_mark_migrated"

    /** 旧版本"跳转自启动设置即标记已获取"会误报：升级时重置一次，恢复诚实状态。 */
    fun migrateAutoStartReset(context: Context) {
        val p = prefs(context)
        if (p.getBoolean(K_AUTOSTART_MIGRATED, false)) return
        p.edit().putBoolean(K_AUTOSTART_DONE, false).putBoolean(K_AUTOSTART_MIGRATED, true).apply()
    }

    fun autoStartDone(context: Context): Boolean =
        prefs(context).getBoolean(K_AUTOSTART_DONE, false)

    fun saveAutoStartDone(context: Context) {
        prefs(context).edit().putBoolean(K_AUTOSTART_DONE, true).apply()
    }

    // ---- 首次启动的电话权限请求（只弹一次，之后由用户在"权限设置"卡自主控制） ----

    fun phonePermAsked(context: Context): Boolean =
        prefs(context).getBoolean(K_PHONE_PERM_ASKED, false)

    fun savePhonePermAsked(context: Context) {
        prefs(context).edit().putBoolean(K_PHONE_PERM_ASKED, true).apply()
    }

    // ---- 分享导入（其他应用分享音频到本应用） ----

    fun saveSharePending(context: Context, name: String) {
        prefs(context).edit().putString(K_SHARE_PENDING, name).apply()
    }

    fun sharePendingName(context: Context): String =
        prefs(context).getString(K_SHARE_PENDING, "").orEmpty()

    fun clearSharePending(context: Context) {
        prefs(context).edit().remove(K_SHARE_PENDING).apply()
    }

    // ---- 顶部权限提醒忽略 ----

    fun topWarnIgnored(context: Context, key: String): Boolean =
        prefs(context).getStringSet(K_TOP_WARN_IGNORE, null)?.contains(key) == true

    // ---- 录音目录 SAF 授权（持久） ----

    private const val K_RECORDER_TREE = "recorder_tree_uri"

    fun recorderTreeUri(context: Context): String? =
        prefs(context).getString(K_RECORDER_TREE, null)

    fun saveRecorderTreeUri(context: Context, uri: String) {
        prefs(context).edit().putString(K_RECORDER_TREE, uri).apply()
    }

    fun saveTopWarnIgnored(context: Context, key: String, ignored: Boolean) {
        val set = prefs(context).getStringSet(K_TOP_WARN_IGNORE, emptySet())
            ?.toMutableSet() ?: mutableSetOf()
        if (ignored) set.add(key) else set.remove(key)
        prefs(context).edit().putStringSet(K_TOP_WARN_IGNORE, set).apply()
    }

    /** 响铃时长是否被用户主动设置过（用于总结卡"待设置"判定）。 */
    fun saveRingSet(context: Context, set: Boolean) {
        prefs(context).edit().putBoolean(K_RING_SET, set).apply()
    }

    fun isRingSet(context: Context): Boolean =
        prefs(context).getBoolean(K_RING_SET, false)

    // ---- 按键音映射 ----

    /** 返回键 -> 音频 URI 的映射（不可变）。 */
    fun keySounds(context: Context): Map<Char, String> {
        val raw = prefs(context).getString(K_KEY_SOUNDS, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<Char, String>()
            for (key in obj.keys()) {
                val uri = obj.optString(key)
                if (key.length == 1 && uri.isNotBlank()) {
                    map[key[0]] = uri
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun keySoundUri(context: Context, key: Char): String? =
        keySounds(context)[key]

    fun setKeySound(context: Context, key: Char, uri: String) {
        val updated = keySounds(context).toMutableMap()
        updated[key] = uri
        saveKeySounds(context, updated)
    }

    fun clearKeySound(context: Context, key: Char) {
        val updated = keySounds(context).toMutableMap()
        updated.remove(key)
        saveKeySounds(context, updated)
    }

    private fun saveKeySounds(context: Context, map: Map<Char, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k.toString(), v) }
        prefs(context).edit().putString(K_KEY_SOUNDS, obj.toString()).apply()
    }
}
