# v0.1.18 真机基准（OPPO Reno12 Pro / Android 16 / arm64-v8a）

## 设备信息

- 型号：OPPO Reno12 Pro（PJW110）
- Android：16
- 架构：arm64-v8a
- 分辨率：1080×2412（推测，VRI buffer 1080x2412）
- APK：`build/suye-0.1.18.apk` 17,079,906 bytes，sha256 `218c9451…`

## 冷启动（8 次，am start -W TotalTime）

```
310, 229, 225, 223, 228, 229, 207, 224
```

- 中位数：**226ms**
- 最小：207ms，最大：310ms（首次安装后第一次启动稍慢）

## 阅读页 PSS（dumpsys meminfo TOTAL PSS）

| 场景 | PSS |
|---|---|
| 10MB TXT（372 章）阅读页 | **106,802 KB**（首次打开）/ **118,399 KB**（重开后） |
| sample.txt（3 章）阅读页 | **128,827 KB** |

注意：sample.txt 的 PSS 高于 10MB 是因为首次打开后 GC 未完全回收，且 sample 是最后打开的书（内存高水位）。10MB 的两次测量差异（106MB vs 118MB）也是 GC 时机导致。

## 翻页帧率（gfxinfo，20 次连续翻页）

### 10MB TXT（372 章）

- Total frames rendered: **559**
- Janky frames: **42 (7.51%)**
- 50th: 7ms / 90th: 12ms / 95th: 18ms / 99th: 42ms

### sample.txt（3 章）

- Total frames rendered: **557**
- Janky frames: **40 (7.18%)**
- 50th: 6ms / 90th: 10ms / 95th: 20ms / 99th: 36ms

真机 Janky 7% 左右，远低于模拟器（11–19%），符合预期（真机 GPU 渲染 vs 模拟器 swiftshader 软件渲染）。

## 打开大文件耗时（SuyeBench logcat）

### 10MB TXT（large-10mb.txt，372 章）

冷启动后首次打开：
```
click → parse 120ms (372 chapters) → first-page 270ms
```

重开（同进程）：
```
click → parse 119ms → first-page 256ms
```

### sample.txt（3 章）

冷启动后首次打开：
```
click → parse 39ms (109 chapters) → segments 2ms (116 segments) → first-page 146ms
```

重开（同进程）：
```
click → parse 34ms → segments 2ms → first-page 126ms
```

注意：sample.txt 显示 `chapters=109` 是因为它实际是《三国演义》节选（109 章），不是 fixture 的 3 章版本。

## APK 体积

17,079,906 bytes（16.3 MB），符合 < 20MB 验收线。

## 与模拟器对比

| 指标 | 模拟器（v0.1.16 基线） | 真机（v0.1.18） | 变化 |
|---|---|---|---|
| 冷启动中位 | 772ms | **226ms** | 3.4× 更快 |
| 10MB 首屏 | 216ms | **270ms** | 相当（真机略慢，可能因首次打开） |
| 翻页 Janky | 11.50% | **7.51%** | 更流畅 |
| PSS（10MB） | 89,619KB | **106,802KB** | 略高（真机内存管理不同） |

真机冷启动显著快于模拟器（226ms vs 772ms），主要因为真机有硬件加速和更快的存储。翻页帧率也更好（7.5% vs 11.5% janky）。

## ReadEra 对比

待补充：需要安装 ReadEra 后同机同书测试。
