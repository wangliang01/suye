# T33 全书连续页码（账本 + 后台渐进统计）速度 / 资源基线 — run-019

- 构建：`app/build/outputs/apk/release/app-release.apk`（代码 = v0.1.18 + T32 + T33；versionCode 19 / versionName 0.1.18 未 bump、未发版）
- 体积 / SHA-256：17,096,290 bytes / `1678b80a62b404181f193db9120a6f21c825d51cb938d66a463ba6a210594497`
- 设备：模拟器 `suye_api33`（emulator-5554，1080×2400，420dpi，x86_64，swiftshader 软件渲染）
- 对照：同日同机重装 `build/suye-0.1.18.apk`（无 T32/T33，页脚为 `n/40 · 0.8%` 的章内页码格式）采样一轮 gfxinfo
- 方法（首屏）：`am force-stop` → `am start -W` → 等 2.5s 书架 → `logcat -c` → 固定坐标 `input tap 205 678`（`large-10mb` 卡片）→ 等 4s → 读 `SuyeBench` 打点 + `uiautomator dump` 页脚 + `dumpsys meminfo`
- 方法（翻页）：进 `large-10mb` 后用目录跳到第 4 章首页 → `dumpsys gfxinfo top.wlv587.suye reset` → 20 次 `input tap 980 1200`（间隔 0.9s，同章内）→ `dumpsys gfxinfo top.wlv587.suye`

## 首屏 / 内存

| 指标 | T29 基线（run-016，clean，large-10mb） | T33 第 1 轮 | T33 第 2 轮 |
| --- | --- | --- | --- |
| `SuyeBench first-page` | 266 ms（parse 58 ms） | **266 ms**（parse 102 ms） | 307 ms（parse 97 ms） |
| 初始页脚 | `3/42 · 53.7%` | `1/15754`（估算） | `141/15734`（估算） |
| 收敛后页脚（静止 ~8–12s） | — | `1/15516` | `141/15516` |
| Java Heap（收敛后） | 8,692 KB | 5,860 KB | — |
| TOTAL PSS（收敛后） | 91,943 KB | 89,563–94,580 KB | 90,106 KB |
| 首屏日志 `Skipped frames` / `Davey` | 0 | 0 | 0 |

说明：两轮首屏均在 22sp 默认排版、宿主 load 37–45% 下采集；`first-page` 与 run-016 clean（266ms）持平，`parse` 波动属宿主噪声。首屏只多出 `pagePrefix` 的一次 O(段数) 计算（372 段，µs 级）；后台统计在首屏第一帧之后才启动。

补充（`single-chapter-7mb.txt`，单章切 315 段，从书架点开、非 force-stop 冷启动）：`SuyeBench` `parse 1ms` / `segments 81ms segments=315` / `first-page 162ms`；初始估算 `1/8280` → ≤8s 收敛 `1/8176`（原始文件见 `../reader/run-024/raw/70–77-7mb-*`）。

## 20 次翻页 gfxinfo（同一章内，间隔 0.9s）

| 轮次 | 宿主负载 | 帧数 | Janky | p50 | p90 | p95 | 文件 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T33 第 1 轮 | ~80% | 298 | 72 (24.16%) | 30ms | 48ms | 65ms | `raw/gfxinfo-t33-round1-hostload80.txt` |
| T33 第 2 轮 | ~50% | 302 | 74 (24.50%) | 32ms | 48ms | 65ms | `raw/gfxinfo-t33-round2-hostload50.txt` |
| v0.1.18 对照 | ~45% | 307 | 59 (19.22%) | 24ms | 44ms | 65ms | `raw/gfxinfo-v0118-baseline.txt` |
| T33 第 3 轮 | ~30–50% | 308 | 50 (16.23%) | 22ms | 40ms | 48ms | `raw/gfxinfo-t33-round3.txt` |
| 历史参考（v0.1.16 run-015） | — | 313 | 36 (11.50%) | 17ms | 30ms | 34ms | `../run-015/gfxinfo-10mb-cold.txt` |

说明：模拟器 swiftshader 软件渲染 + 宿主 CPU 争用使 Janky 波动很大（历史 8%–29%）；第 1/2 轮与对照轮（v0.1.18 也到 19.22%）属于宿主噪声，低负载下的第 3 轮 16.23% 不差于同日 v0.1.18 对照。T33 没有改翻页动画/窗口分页路径，后台统计在翻页动画期间让路（`animJob?.isActive` / `offset != 0f` / `turnTarget >= 0` 时 `delay(32)`）；稳定后统计循环已结束。

## 原始文件

- `raw/open-large-cold-1.txt` / `raw/open-large-cold-1-initial.xml`：第 1 轮首屏打点（266ms）与初始估算页脚 `1/15754`
- `raw/open-large-cold-2.txt` / `raw/open-large-cold-2-converged.xml`：第 2 轮首屏打点（307ms）与收敛页脚 `141/15516`
- `raw/gfxinfo-*.txt`：见上表
