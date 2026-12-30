# 基准测试 run-002（v0.1.1 书架改版后的冷启动复测，2026-12-31）

v0.1.1 只改书架页 UI（番茄式封面网格，`app/build.gradle.kts` versionCode 2 / versionName 0.1.1），阅读页代码与 v0.1.0 相同。
冷启动和 APK 信息在 v0.1.1 上重新测量；阅读页 PSS、翻页 gfxinfo、打开 10MB TXT 仍引用 `run-001`（v0.1.0，阅读页同一份代码）。

环境同 run-001：模拟器 `suye_api33`（Android 13 / API 33 / x86_64 / 4 核 / 1080×2400 / swiftshader 软件渲染），release 签名 APK `CN=SuYe`，
16,400,685 bytes（约 15.6MB），sha256 `ab318846364ac05d76892c698fb9c40f98c221b35cecf0043d6e74bfdd719463`（详见 `apk.txt`）。

## 冷启动（`cold-start.txt`）

| 轮次 | TotalTime |
|---|---|
| 1 | 530 ms |
| 2 | 571 ms |
| 3 | 544 ms |
| 中位数 | 544 ms |

方法同 run-001：先启动一次预热，之后每次 `am force-stop` → `am start -W -n top.wlv587.suye/.MainActivity` 取 `TotalTime`。
v0.1.0（Material 默认书架）为 693 / 631 / 600 ms（中位 631ms），新书架去掉了 Scaffold/TopAppBar 组合，冷启动中位快约 87ms。
样本量只有 3 次，数值只代表本模拟器。

## 文件

- `apk.txt` — v0.1.1 release APK 大小 / sha256 / 签名 / versionName / 设备
- `cold-start.txt` — 冷启动 3 次原始输出
