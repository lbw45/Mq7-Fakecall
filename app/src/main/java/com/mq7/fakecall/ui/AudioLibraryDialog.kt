package com.mq7.fakecall.ui

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.mq7.fakecall.R
import com.mq7.fakecall.data.CallSettings

/** 音频库条目（MediaStore 音频或 SAF 录音目录文件）。 */
data class AudioItem(
    val uri: Uri,
    val name: String,
    val folder: String,
    val durationMs: Long
)

fun hasAudioReadPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
        context,
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED

/** 查询系统媒体库音频（按添加时间倒序）。 */
fun queryAudioLibrary(context: Context): List<AudioItem> {
    val out = ArrayList<AudioItem>()
    val isQ = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    val cols = if (isQ) arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.DISPLAY_NAME,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.RELATIVE_PATH
    ) else arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.DISPLAY_NAME,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATA
    )
    runCatching {
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            cols, null, null,
            MediaStore.Audio.Media.DATE_ADDED + " DESC"
        )?.use { c ->
            val idIdx = c.getColumnIndex(MediaStore.Audio.Media._ID)
            val nameIdx = c.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val durIdx = c.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val pathIdx = if (isQ) c.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            else c.getColumnIndex(MediaStore.Audio.Media.DATA)
            while (c.moveToNext()) {
                val name = c.getString(nameIdx) ?: continue
                val raw = (c.getString(pathIdx) ?: "").trim('/')
                val folder = if (isQ) raw.substringAfterLast('/').ifBlank { raw }
                else java.io.File(raw).parentFile?.name.orEmpty()
                out.add(
                    AudioItem(
                        uri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, c.getLong(idIdx)
                        ),
                        name = name,
                        folder = folder,
                        durationMs = c.getLong(durIdx)
                    )
                )
            }
        }
    }.onFailure {
        android.util.Log.e("AudioLib", "queryAudioLibrary failed", it)
    }
    android.util.Log.i("AudioLib", "queryAudioLibrary size=${out.size}")
    return out
}

/**
 * 枚举用户授权的录音目录（SAF 持久授权）：MIUI 等厂商录音机的文件完全不进
 * 系统媒体库，MediaStore 查询不到；通过 SAF 文档树可直接列出并播放。
 * 递归一层子目录（如 call_rec / app_rec）。
 */
fun enumerateRecorderAudio(context: Context, treeUri: Uri): List<AudioItem> {
    val out = ArrayList<AudioItem>()
    val toScan = ArrayList<String>()
    runCatching {
        val exts = setOf("m4a", "mp3", "wav", "amr", "aac", "ogg", "flac", "3gp", "opus", "wma")
        var dirVisited = 0
        fun listDir(docId: String, folder: String, depth: Int) {
            if (depth > 3 || dirVisited >= 300) return
            dirVisited++
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                ), null, null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    val name = c.getString(1) ?: continue
                    val mime = c.getString(2) ?: ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        listDir(id, name, depth + 1)  // 递归子目录（深度限制内）
                    } else if (name == ".nomedia") {
                        // MIUI 录音机故意放置 .nomedia 阻止录音进系统媒体库；
                        // 用户授权的目录内可直接删除，删除后扫描即可让录音入库
                        runCatching {
                            DocumentsContract.deleteDocument(
                                context.contentResolver,
                                DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                            )
                        }
                    } else {
                        val ext = name.substringAfterLast('.', "").lowercase()
                        if (mime.startsWith("audio/") || ext in exts) {
                            out += AudioItem(
                                uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id),
                                name = name,
                                folder = folder,
                                durationMs = -1L
                            )
                            if (docId.startsWith("primary:")) {
                                toScan += "/storage/emulated/0/" + docId.removePrefix("primary:")
                            }
                        }
                    }
                }
            }
        }
        listDir(DocumentsContract.getTreeDocumentId(treeUri), "录音机", 0)
        // 删除 .nomedia 后触发系统扫描：录音正式入库，重启后媒体库也能查到
        if (toScan.isNotEmpty()) {
            android.media.MediaScannerConnection.scanFile(context, toScan.toTypedArray(), null, null)
        }
    }
    return out
}

fun formatAudioDuration(ms: Long): String {
    if (ms < 0) return "--"
    val totalSec = ms / 1000
    return "%d:%02d".format(totalSec / 60, totalSec % 60)
}

/**
 * 全屏"选择音频"页面：搜索 + 文件夹 chips + 音频列表（媒体库 + 录音目录），
 * 顶栏右侧"浏览其他文件"为系统文件选择器兜底。
 */
@Composable
fun AudioLibraryDialog(
    onPick: (Uri, String) -> Unit,
    onBrowse: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mediaGranted by remember { mutableStateOf(hasAudioReadPermission(context)) }
    var recorderTree by remember { mutableStateOf(CallSettings.recorderTreeUri(context)) }
    var reloadTick by remember { mutableStateOf(0) }
    val audioPerm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE
    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { mediaGranted = hasAudioReadPermission(context); reloadTick++ }
    val treePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                )
            }
            CallSettings.saveRecorderTreeUri(context, uri.toString())
            recorderTree = uri.toString()
            reloadTick++
        }
    }
    val recorderInitialUri = remember {
        runCatching {
            DocumentsContract.buildDocumentUri(
                "com.android.externalstorage.documents",
                "primary:" + when {
                    android.os.Build.MANUFACTURER.lowercase().let {
                        it.contains("xiaomi") || it.contains("redmi") || it.contains("poco")
                    } -> "MIUI/sound_recorder"
                    else -> "Recordings"  // Android 12+ 标准录音目录（官方自动收录）
                }
            )
        }.getOrNull()
    }
    var loading by remember { mutableStateOf(true) }
    var items by remember { mutableStateOf<List<AudioItem>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf("") }  // "" = 全部
    var recorderMode by remember { mutableStateOf(false) }  // true=单独展示录音机录音
    var recorderItems by remember { mutableStateOf<List<AudioItem>>(emptyList()) }
    var mediaItems by remember { mutableStateOf<List<AudioItem>>(emptyList()) }
    var playingUri by remember { mutableStateOf<Uri?>(null) }
    val previewPlayer = remember { android.media.MediaPlayer() }
    DisposableEffect(Unit) {
        onDispose { runCatching { previewPlayer.release() } }
    }

    // 从设置返回时刷新权限状态
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mediaGranted = hasAudioReadPermission(context)
                reloadTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(mediaGranted, recorderTree, reloadTick) {
        loading = true
        // 两个列表独立展示：媒体库（主列表）/ 录音机目录（单独入口），不再合并
        mediaItems = if (mediaGranted) queryAudioLibrary(context) else emptyList()
        recorderItems = recorderTree?.let {
            runCatching { enumerateRecorderAudio(context, Uri.parse(it)) }.getOrDefault(emptyList())
        }.orEmpty()
        items = if (recorderMode) recorderItems else mediaItems
        loading = false
    }

    // 试听：点击播放/停止，不改动来电配置；播放结束自动复位
    fun togglePreview(item: AudioItem) {
        runCatching {
            if (playingUri == item.uri) {
                previewPlayer.stop()
                previewPlayer.reset()
                playingUri = null
            } else {
                previewPlayer.reset()
                previewPlayer.setDataSource(context, item.uri)
                previewPlayer.prepare()
                previewPlayer.start()
                previewPlayer.setOnCompletionListener { playingUri = null }
                playingUri = item.uri
            }
        }.onFailure {
            android.util.Log.e("AudioLib", "preview failed", it)
            playingUri = null
        }
    }

    val folders = remember(items) {
        items.map { it.folder }.filter { it.isNotBlank() }.distinct().take(20)
    }
    val filtered = items.asSequence()
        .filter { folder.isEmpty() || it.folder == folder }
        .filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.folder.contains(query, ignoreCase = true)
        }
        .toList()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // ---- 顶栏：返回 + 标题 + 浏览其他文件（系统选择器兜底） ----
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.audio_lib_cancel),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = stringResource(R.string.audio_lib_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onBrowse) {
                        Text(
                            text = stringResource(R.string.audio_lib_browse),
                            fontSize = 13.sp
                        )
                    }
                }

                if (!mediaGranted) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                        Text(
                            text = stringResource(R.string.audio_lib_perm),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        TextButton(onClick = { audioPermLauncher.launch(audioPerm) }) {
                            Text(stringResource(R.string.audio_lib_grant))
                        }
                    }
                } else {
                    // ---- 搜索框 ----
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.audio_lib_search),
                                fontSize = 14.sp
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    // ---- 录音机入口：单独一个按钮打开展示录音文件 ----
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "🎙", fontSize = 15.sp)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.audio_lib_recorder_title),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (recorderTree == null)
                                    stringResource(R.string.audio_lib_recorder_none)
                                else stringResource(R.string.audio_lib_recorder_linked),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = {
                            if (recorderTree == null) {
                                treePicker.launch(recorderInitialUri)
                            } else {
                                recorderMode = !recorderMode
                                folder = ""
                                items = if (recorderMode) recorderItems else mediaItems
                            }
                        }) {
                            Text(
                                text = if (recorderTree == null)
                                    stringResource(R.string.audio_lib_recorder_pick_connect)
                                else if (!recorderMode) stringResource(R.string.audio_lib_recorder_open)
                                else stringResource(R.string.audio_lib_recorder_close),
                                fontSize = 12.sp
                            )
                        }
                    }
                    // ---- 文件夹分类 chips ----
                    if (folders.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                LibChip(
                                    label = stringResource(R.string.audio_lib_all),
                                    selected = folder.isEmpty(),
                                    onClick = { folder = "" }
                                )
                            }
                            items(folders) { f ->
                                LibChip(
                                    label = f,
                                    selected = folder == f,
                                    onClick = { folder = f }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    // ---- 音频列表 ----
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            loading -> Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }

                            filtered.isEmpty() -> Text(
                                text = stringResource(R.string.audio_lib_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
                            )

                            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(filtered) { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onPick(item.uri, item.name) }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceVariant,
                                                    RoundedCornerShape(11.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "♪",
                                                color = MaterialTheme.colorScheme.primary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = listOf(
                                                    item.folder.ifBlank { "-" },
                                                    formatAudioDuration(item.durationMs)
                                                ).joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        // 试听按钮：播放/停止预览
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                                    androidx.compose.foundation.shape.CircleShape
                                                )
                                                .clickable { togglePreview(item) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (playingUri == item.uri) "◼" else "▶",
                                                color = MaterialTheme.colorScheme.primary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(50)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}
