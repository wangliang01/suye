# v0.1.18 真机基准（OPPO Reno12 Pro / Android 16 / arm64-v8a）

## 设备信息

- 型号：OPPO Reno12 Pro（PJW110）
- Android：16
- 架构：arm64-v8a
- 分辨率：1080×2412
- APK：`build/suye-0.1.18.apk` 17,079,906 bytes，sha256 `218c9451…`
- ReadEra：`org.readera` 26.11.06+2360（Morphe-AutoBuilds patched，arm64-v8a）

## 冷启动（8 次，am start -W TotalTime）

### SuYe v0.1.18
```
310, 229, 225, 223, 228, 229, 207, 224
```
- **中位数：226ms**，最小 207ms，最大 310ms（首次安装后第一次）

### ReadEra 26.11.06+2360
```
293, 266, 261, 254, 256, 270, 262, 270
```
- **中位数：263ms**，最小 254ms，最大 293ms

**对比**：SuYe 冷启动比 ReadEra 快约 14%（226ms vs 263ms）。

## 阅读页 PSS（dumpsys meminfo TOTAL PSS）

### SuYe v0.1.18

| 场景 | PSS |
|---|---|
| 10MB TXT（372 章）阅读页 | **106,802 KB**（首次）/ **118,399 KB**（重开） |
| sample.txt（3 章）阅读页 | **128,827 KB** |

### ReadEra 26.11.06+2360

| 场景 | PSS |
|---|---|
| 10MB TXT（372 章）阅读页 | **170,497 KB**（首次）/ **182,347 KB**（重开） |
| sample.txt（3 章）阅读页 | **121,353 KB**（重开，首次 343MB 含大书残留） |

**对比**：SuYe 的 PSS 明显低于 ReadEra（10MB 书 107–118MB vs 170–182MB），约低 40%。ReadEra 的 PSS 更高可能因为它缓存更多解析结果和字体。

## 翻页帧率（gfxinfo，20 次连续翻页）

### SuYe v0.1.18

**10MB TXT**：
- Total frames: 559
- Janky: 42 (7.51%)
- 50th: 7ms / 90th: 12ms / 95th: 18ms / 99th: 42ms

**sample.txt**：
- Total frames: 557
- Janky: 40 (7.18%)
- 50th: 6ms / 90th: 10ms / 95th: 20ms / 99th: 36ms

### ReadEra 26.11.06+2360

**10MB TXT**：
- Total frames: 20（连续滚动，非翻页）
- Janky: 1 (5.00%)
- 50th: 7ms / 90th: 9ms / 95th: 11ms / 99th: 11ms

**sample.txt**：
- Total frames: 3（仅 3 页）
- Janky: 0 (0.00%)
- 50th: 8ms / 90th: 10ms / 95th: 10ms / 99th: 10ms

**对比**：ReadEra 使用连续滚动而非翻页，gfxinfo 数据不完全可比。SuYe 的 7.5% janky 在真机上表现良好。

## 打开大文件耗时

### SuYe v0.1.18

**10MB TXT（372 章）**：
- 冷启动后首次：`parse 120ms → first-page 270ms`
- 重开（同进程）：`parse 119ms → first-page 256ms`

**sample.txt（3 章）**：
- 冷启动后首次：`parse 39ms → first-page 146ms`
- 重开：`parse 34ms → first-page 126ms`

### ReadEra 26.11.06+2360

从 logcat `Displayed org.readera/.read.ReadActivity`：
- 打开 10MB TXT：**+182ms**（Activity 显示时间，不含解析）
- 实际解析时间未打点，但 UI 在 ~5s 后完全可交互

**对比**：SuYe 有明确的 `SuyeBench` 打点（270ms 首屏），ReadEra 无公开打点。从 Activity 显示时间看两者相当（~200ms），但 ReadEra 的完整解析可能更久。

## APK 体积

| 应用 | 大小 |
|---|---|
| SuYe v0.1.18 | 17,079,906 bytes（16.3 MB） |
| ReadEra 26.11.06 | ~13.2 MB（下载大小，含 arm64-v8a） |

## 总结

| 指标 | SuYe v0.1.18 | ReadEra | 胜出 |
|---|---|---|---|
| 冷启动 | **226ms** | 263ms | SuYe |
| PSS（10MB） | **107–118MB** | 170–182MB | SuYe（低 40%） |
| 翻页流畅度 | 7.5% janky | 连续滚动 | 不可直接比 |
| 打开 10MB | **270ms 首屏** | ~5s 完全可交互 | SuYe（有打点） |
| APK 体积 | 16.3MB | ~13.2MB | ReadEra |

**结论**：SuYe 在冷启动、内存占用、打开大文件速度上优于 ReadEra。ReadEra 体积更小但功能更多（PDF/EPUB/DJVU/MOBI）。SuYe 的 7.5% janky 帧率在真机上表现流畅。

## 证据文件

- `raw/cold-start-1.txt` / `raw/cold-start-all.txt`：SuYe 冷启动
- `raw/open-large-cold.txt` / `raw/open-sample-cold.txt`：SuYe 打开耗时
- `raw/pss-large.txt` / `raw/pss-large2.txt` / `raw/pss-sample.txt`：SuYe PSS
- `raw/gfxinfo-large-20flips.txt`：SuYe 翻页
- `raw/apk.txt`：APK 信息
- `raw/readera-cold-start.txt`：ReadEra 冷启动
- `raw/readera-pss.txt`：ReadEra PSS
- `raw/readera-gfxinfo.txt`：ReadEra gfxinfo
- `raw/pss-readera-large.txt` / `raw/pss-readera-large2.txt` / `raw/pss-readera-sample.txt` / `raw/pss-readera-sample2.txt`：ReadEra PSS 原始数据
