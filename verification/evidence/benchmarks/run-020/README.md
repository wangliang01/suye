# v0.1.19 release 冒烟 — run-020

- 构建：`app/build/outputs/apk/release/app-release.apk` → 留档 `build/suye-0.1.19.apk`
  - `versionCode 20` / `versionName 0.1.19`；17,096,290 bytes；sha256 `7f8adf712b18cc5cf4621685a63d6b8550558b408a586a5444d779dbf8b8222d`
  - 代码 = T32 + T33 最终 release 包（与 `reader/run-024` 的 `1678b80a…` 同代码，只有 versionCode/versionName 不同）
- 设备：模拟器 `suye_api33`（emulator-5554，1080×2400，420dpi，x86_64，swiftshader）
- 方法：`adb install -r` 覆盖安装 → `am start -W`（cold）→ 书架 5 本 → `logcat -c` → 固定坐标 `input tap 205 678`（`large-10mb`，恢复进度在第 4 章）→ 读 `SuyeBench` 打点与 `uiautomator dump` 页脚 → 静置 12s 等账本收敛 → next / prev 各一次
- 单元测试：`./gradlew :app:testDebugUnitTest --rerun-tasks` → 51/51（`app/build/test-results/testDebugUnitTest/`：ShelfBatchTest 12 + ShelfProgressTest 7 + BookPageIndexTest 11 + BookProgressTest 13 + PageSegmentsTest 8）

## 结果

| 检查项 | 结果 |
| --- | --- |
| 包版本 | `versionCode=20`、`versionName=0.1.19`（`raw/package-version.txt`） |
| 书架 | 5 本，进度文案 `4章/372章`、`已读 41%`、`3章/3章`、`已读 0%`、`1章/2章` 正常 |
| 打开 `large-10mb` | `click f083c651` → `parse 154ms chapters=372` → `first-page 391ms`；页脚初始估算 `141/15793` |
| 账本收敛 | 静置约 12s 后 `141/15516`（与 `run-024` 精确值一致） |
| 翻页 | next → `142/15516`；prev → `141/15516`（`raw/after-next.xml`、`raw/after-prev.xml`） |
| 稳定性 | `logcat` 中 `FATAL` / `ANR` / `Exported Denial` 0 条 |

说明：本轮是覆盖安装后的冒烟，`first-page 391ms` 高于 `run-019` 的 clean 266ms，宿主当时负载与后台收敛任务同时在跑，不作为性能结论；性能结论仍以 `run-019`（T33 A/B）与 `run-015`（v0.1.16 基线）为准。

## 原始文件

- `raw/package-version.txt`：安装包的 versionCode / versionName
- `raw/after-next.xml` / `raw/after-prev.xml`：翻页往返后的 `reader_page_indicator`
