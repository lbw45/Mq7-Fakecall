# Mq7-Fakecall

一款基于 Android 系统 Telecom 框架的模拟来电应用：注册系统级电话账户，让**原生拨号器**弹出与真实来电一致的界面，而不是自绘假的来电页。

> 仅用于个人演示、视频拍摄、恶搞等合法场景。请勿用于诈骗、骚扰或任何违法用途，详见[免责声明](#免责声明)。

## 功能

- **来电信息**：自定义来电人姓名与号码，触发前随时可改；可选保存到通讯录以正确显示姓名
- **定时触发**：立即 / 预设档位（10s / 30s / 1min / 5min）/ 自定义秒数 / 指定时刻；支持锁屏、息屏、杀后台后准时响铃
- **接听音频**：为来电设置接听后循环播放的音频（媒体库、录音机录音、系统文件选择器或分享导入）
- **拨号键音频**：为 `0-9`、`*`、`#` 各配置一段音频，通话中按对应键即播放
- **音频库**：搜索、按文件夹筛选、试听预览；录音机录音通过 SAF 目录授权单独列出（不需要“所有文件访问”权限）
- **权限体检**：卡片 5 集中展示电话/通讯录/音频/闹钟/电池白名单/自启动等权限状态，顶部提醒支持一键忽略

## 工作原理

```
PhoneAccount 注册
  └─> TelecomManager.addNewIncomingCall()
        └─> ConnectionService.onCreateIncomingConnection()
              └─> Connection.setRinging()          // 系统拨号器弹真实来电页
                    └─> Connection.onAnswer() → setActive()  // 进入通话计时页
                          └─> 按 DTMF 键 → onPlayDtmfTone() → 播放对应音频
```

所有来电与通话界面均由系统和厂商拨号器提供，因此锁屏、通知、通话计时、按键音等行为与真实来电一致。

## 权限说明

| 权限 | 用途 |
|---|---|
| `READ_PHONE_STATE` / `READ_PHONE_NUMBERS` | 读取本机号码与电话账户状态 |
| `READ_CONTACTS` / `WRITE_CONTACTS` | 从通讯录选择联系人、保存来电人姓名以正确显示 |
| `READ_MEDIA_AUDIO`（Android 13+）/ `READ_EXTERNAL_STORAGE`（≤12） | 读取本机音频文件 |
| `SCHEDULE_EXACT_ALARM` / `RECEIVE_BOOT_COMPLETED` / `WAKE_LOCK` | 定时精确响铃、开机恢复、锁屏唤醒 |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 引导加入电池白名单，防止定时被系统冻死 |

录音机目录通过 **SAF（系统文件选择器）** 单独授权，不申请 `MANAGE_EXTERNAL_STORAGE`（所有文件访问）。

## 构建

环境要求：**JDK 11**、**Android SDK platform 33**（compileSdk / targetSdk = 33，勿随意升级到 34+，否则需同步升级 AGP 与 Gradle）。

```bash
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

或用 Android Studio 打开项目直接运行。安装：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

技术栈：Kotlin 1.9.24 + Jetpack Compose（Material 3）+ Android Telecom + Gradle 7.6.4 / AGP 7.4.2。

## 兼容性与已知厂商差异

- `minSdk 23`（Android 6.0），已在 **Android 11（vivo V2045A）/ Android 13（Redmi Note 12 Turbo）/ Android 14（AOSP 模拟器）** 实测
- **自启动**：Android 无公开检测 API，应用不做“已开启”的误判，由你确认后使用顶部提醒的「忽略」
- **电池白名单**：MIUI 等 ROM 写入白名单存在异步延迟，返回应用后会自动复查刷新
- **录音机录音**：MIUI 等厂商录音目录带 `.nomedia` 且不入系统媒体库；连接录音目录后应用会自动移除 `.nomedia` 并触发系统扫描，让录音可被列出与播放

## 免责声明

本软件仅提供模拟来电的技术演示，不提供任何伪装主叫号码、绕过运营商或欺诈能力。使用者须遵守当地法律法规，不得用于骚扰、诈骗或侵犯他人权益。作者与贡献者不对任何滥用行为承担责任。

## 许可

[MIT License](LICENSE) —— 本项目为独立实现，未复制任何第三方 GPL 源码。
