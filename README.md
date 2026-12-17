<div align="center">

# 📞 Mq7-Fakecall

**基于 Android Telecom 框架的模拟来电应用 —— 用系统拨号器弹出以假乱真的真实来电界面**

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android-green.svg)]()
[![MinSdk](https://img.shields.io/badge/minSdk-23-orange.svg)]()
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF.svg)]()
[![Compose](https://img.shields.io/badge/Jetpack_Compose-Material3-4285F4.svg)]()

*不是自绘的假来电页，而是系统级真实来电*

</div>

---

## ✨ 功能

<p align="center">
  <img src="assets/features.svg" width="820" alt="Mq7-Fakecall 功能总览" />
</p>

- 🧑 **来电信息**：自定义来电人姓名与号码（可从通讯录选择 / 保存到通讯录以正确显示姓名）
- ⏰ **定时触发**：立即 / 10s / 30s / 1min / 5min / 自定义秒数 / 指定时刻，锁屏息屏杀后台均准时响铃
- 🔔 **响铃时长**：15s–60s 或不超时（挂机前保持响铃）
- 🎵 **接听音频**：为来电预设一段音频，接听后自动循环播放
- ⌨️ **拨号键音频**：为 `0-9` `*` `#` 各配置一段声音，通话中按对应键即播放
- 🎧 **音频库**：搜索 / 按文件夹筛选 / 试听预览 / 录音机录音（SAF 单独授权，不需要"所有文件"权限）/ 分享导入
- 🩺 **权限体检**：集中展示电话、通讯录、音频、闹钟、电池白名单、自启动状态，顶部提醒一键忽略

## 📸 界面预览

<p align="center">
  <img src="Screenshots/preview.png" width="760" alt="Mq7-Fakecall 真机实拍预览" />
</p>

<details>
<summary>查看单张大图（vivo Android 11 实拍）</summary>

| 来电设置 | 音频库 / 试听 | 拨号键音频 |
|:---:|:---:|:---:|
| <img src="Screenshots/01_home.png" width="220" /> | <img src="Screenshots/03_audiolib.png" width="220" /> | <img src="Screenshots/04_keypad.png" width="220" /> |
| **真实来电页** | **通话计时页** | **权限体检** |
| <img src="Screenshots/05_incoming.png" width="220" /> | <img src="Screenshots/06_active.png" width="220" /> | <img src="Screenshots/07_permissions.png" width="220" /> |

</details>

## 📦 下载安装

前往 [**Releases**](https://github.com/lbw45/Mq7-Fakecall/releases/latest) 下载最新 APK：

- **`Mq7-Fakecall-v0.1.0-debug.apk`**（约 14 MB，debug 签名，适合个人安装体验）
- 也可从源码自行构建（见[从源码构建](#-从源码构建)）

> Android 6.0+（minSdk 23）。安装时若提示"未知来源应用"，按系统指引允许即可。

## 📱 使用方法

### 1️⃣ 首次准备

打开应用后先到 **卡片 5 · 权限设置**，按提示逐项开启：

- 电话权限（允许读取电话状态）
- 电池优化白名单（防止定时被系统冻结）
- 精确闹钟权限
- 厂商自启动（小米/华为等需要，确认开启后点顶部提醒的「忽略」即可）

### 2️⃣ 设置来电

1. **卡片 1**：填写来电人姓名与号码（可点「通讯录选择」，或勾选保存到通讯录）
2. **卡片 2**：选择触发方式 —— 立即 / 延迟秒数 / 精确时刻
3. **卡片 3**：设置响铃时长（建议 15 秒以上，留够接听时间）
4. **卡片 4（可选）**：点「更换」从音频库选择接听音频；在九宫格上给 `1` `2` `3` 等键配置按键音
5. 点底部 **「确定定时来电」**

### 3️⃣ 等待与接听

- 到时间后**系统拨号器**会弹出真实来电界面（锁屏、通知栏完全一致）
- 像接真实电话一样**滑动接听** → 进入通话计时页，自动循环播放你设置的接听音频
- 通话中点开**拨号键盘**，按已配置的键（如 `1`）即可播放对应声音
- 点挂断结束通话，一切如常

### 4️⃣ 添加音频

- 「更换 → 选择音频」：从媒体库搜索/筛选/试听
- 点 **🎙 录音机 → 连接**：在系统目录选择器里授权录音机文件夹，即可直接列出录音机的录音（自动解除厂商 `.nomedia` 限制）
- 也可以从文件管理器/微信里把音频**分享**给本应用直接设为接听音频

## ⚙️ 工作原理

```
PhoneAccount 注册（系统级电话账户）
  └─> TelecomManager.addNewIncomingCall()
        └─> ConnectionService.onCreateIncomingConnection()
              └─> Connection.setRinging()              // 系统拨号器弹出真实来电页
                    └─> Connection.onAnswer() → setActive()   // 进入通话计时页
                          └─> DTMF 按键 → onPlayDtmfTone() → 播放对应音频
```

来电界面、锁屏通知、通话计时、按键音全部由系统与厂商拨号器提供，因此体验与真实来电无法区分。

## 🔐 权限说明

| 权限 | 用途 |
|---|---|
| `READ_PHONE_STATE` / `READ_PHONE_NUMBERS` | 读取电话账户与本机号码状态 |
| `READ_CONTACTS` / `WRITE_CONTACTS` | 选择联系人、保存来电人姓名 |
| `READ_MEDIA_AUDIO`（13+）/ `READ_EXTERNAL_STORAGE`（≤12） | 读取本机音频文件 |
| `SCHEDULE_EXACT_ALARM` / `RECEIVE_BOOT_COMPLETED` / `WAKE_LOCK` | 精确定时响铃、开机恢复、锁屏唤醒 |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 引导加入电池白名单 |

录音机目录通过 **SAF 系统文件选择器**单独授权，不申请"所有文件访问"权限。应用完全离线，不上传任何数据。

## 🧩 兼容性

`minSdk 23`（Android 6.0+）。已实测：**Android 11**（vivo V2045A）、**Android 13**（Redmi Note 12 Turbo）、**Android 14**（AOSP 模拟器）。

已知厂商差异（应用已内置适配）：

- **自启动**：系统无公开检测 API，应用不做误判，由你确认后点「忽略」
- **电池白名单**：MIUI 等写入存在异步延迟，返回应用会自动复查
- **录音机录音**：MIUI 录音目录带 `.nomedia` 不入媒体库，连接录音目录后自动解除并扫描入库

## 🛠 从源码构建

环境：**JDK 11** + **Android SDK platform 33**。

```bash
./gradlew assembleDebug
# 产物: app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

技术栈：Kotlin 1.9.24 · Jetpack Compose (Material 3) · Android Telecom · Gradle 7.6.4 / AGP 7.4.2

## ⚠️ 免责声明

本软件仅为模拟来电的技术演示，不提供伪装主叫号码、绕过运营商或任何欺诈能力。使用者须遵守当地法律法规，不得用于骚扰、诈骗或侵犯他人权益；由此产生的责任由使用者自行承担。

## 📄 License

[MIT](LICENSE) © 2026 Mq7-Fakecall Contributors —— 本项目为独立实现，未复制任何第三方 GPL 源码。
