# 贡献指南

欢迎提交 Issue 和 Pull Request。

## 开工纪律

1. **独立实现，学思想不抄源码**：不复制任何第三方项目的源码片段、包名、类名、prefs key 或广播 action，以保持 MIT 许可自由。
2. **环境固定**：JDK 11、compileSdk/targetSdk = 33、Gradle 7.6.4、AGP 7.4.2。升级前请确认 SDK 与 JDK 兼容性。
3. **提交前自检**：

```bash
./gradlew assembleDebug
```

并在至少一台真机上验证涉及的功能（来电接听、定时、音频播放等）。

## 提交流程

1. Fork 仓库并创建分支：`git checkout -b feat/xxx`
2. 保持提交信息简洁，说明改动目的
3. 提交 PR，描述改动内容、测试设备与 Android 版本

## 多机型兼容

本应用依赖系统 Telecom / 定时 / 媒体库 / SAF，不同厂商 ROM 行为差异较大。报告问题时请附上：

- 设备型号与 Android 版本
- 复现步骤与预期/实际表现
- `logcat` 中 `AudioLib` / `SimulatedCall` 相关日志（如有）
