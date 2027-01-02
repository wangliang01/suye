# 基准与发布

release 构建的验收基准：冷启动、阅读页 PSS、翻页帧率、APK 体积、打开 10MB TXT 耗时；发布物是 GitHub Release 上的签名 APK（当前 `suye-0.1.17.apk`，17,025,670 bytes；历史 `suye-0.1.16.apk` 17,025,674 bytes、`suye-0.1.15.apk` 16,919,666 bytes、`suye-0.1.14.apk` 16,687,386 bytes、`suye-0.1.7.apk` 16,568,109 bytes、`suye-0.1.6.apk` 16,551,725 bytes、 `suye-0.1.5.apk` 覆盖式翻页与段间距 1em、`suye-0.1.4.apk` 连续翻页与排版面板、`suye-0.1.3.apk` 品牌 Logo、`suye-0.1.2.apk` 排版收紧、`suye-0.1.1.apk` 书架改版、`suye-0.1.0.apk` 首个发布）。

## Sub-features

- `bench-cold-start` 冷启动：`am start -W` 的 `TotalTime`。
- `bench-pss` 阅读页内存：`dumpsys meminfo top.wlv587.suye` 的 `TOTAL PSS`。
- `bench-gfxinfo` 翻页帧率：`dumpsys gfxinfo top.wlv587.suye`（先 reset，再连续 20 次翻页）。
- `bench-open-10mb` 打开 10MB TXT：logcat `SuyeBench` 打点 `click` → `parse` → `first-page`（首屏；T25 起视窗懒分页不再有全书后台分页 `paged` 打点，历史构建会有 `paged`）。
- `release-apk` 签名 release APK：`app/build/outputs/apk/release/app-release.apk`，GitHub Release 附件 `suye-0.1.7.apk`。

## How to get to it (user POV)

- 用户从 GitHub Releases 下载 `suye-0.1.4.apk` 安装，冷启动直接进书架。
- 导入 10MB TXT 后点书名：首屏立刻可见，页码 `1/<已分页数>` 在后台补齐后稳定为 `1/总页数`。

## Driving it with adb

Preconditions:

- `./gradlew :app:assembleRelease` 已构建；先卸载 debug（签名不同）：`adb -s emulator-5554 uninstall top.wlv587.suye`，再 `adb -s emulator-5554 install -r app/build/outputs/apk/release/app-release.apk`。
- `py scripts/make-large-txt.py build/fixtures/large-10mb.txt`（12,914,880 bytes、372 章），push 到 `/sdcard/Download/` 并在应用里导入。

- **APK 体积 / 签名。** `ls -l app/build/outputs/apk/release/app-release.apk`（v0.1.4：16,535,345 bytes；v0.1.3：16,535,341 bytes；v0.1.2：16,404,949 bytes；v0.1.1：16,400,685 bytes；v0.1.0：16,384,301 bytes）；`apksigner verify --print-certs <apk>`（V2，`CN=SuYe`）。
- **冷启动。** am force-stop → am start -W，取 TotalTime（v0.1.4 共 8 次：633 / 579 / 518 / 539 / 589 / 617 / 637 / 559 ms，中位 584ms；v0.1.2 中位 730ms；v0.1.1 为 530 / 571 / 544 ms；v0.1.0 为 693 / 631 / 600 ms）。
- **阅读页 PSS。** force-stop → launch → 点书 → `dumpsys meminfo top.wlv587.suye | grep TOTAL`（v0.1.4：sample 63,104 KB；10MB 书 97,113 KB；v0.1.2：66,206 / 101,950 KB）。
- **翻页帧率。** 打开 10MB 书 → `dumpsys gfxinfo top.wlv587.suye reset` → 20 次 `tap-id reader_next`（间隔 0.8s）→ `dumpsys gfxinfo top.wlv587.suye`（v0.1.4：308 帧，Janky 39 = 12.66%，p50 17ms / p90 34ms / p95 44ms / p99 57ms；v0.1.2：938 帧，Janky 38 = 4.05%，p50 18ms / p90 27ms / p95 31ms）。
- **打开 10MB TXT。** `adb logcat -c` → `tap-text large-10mb` → `adb logcat -d -v epoch -s SuyeBench`：v0.1.4 `click` 到 `first-page` 冷进程 674ms / 重开 361ms；`paged` 约 5.2s / 3.9s（14,499 页）；v0.1.2 为 645 / 311ms、13,656 页。
- **T25 debug 对比（视窗懒分页，2027-01-01）。** `verification/evidence/benchmarks/run-011/`（`README.md`、`open-10mb-cold-1.txt`、`open-10mb-warm-1.txt`、`meminfo-10mb-after-flips.txt`、`meminfo-10mb-settled.txt`、`gfxinfo-20flips-samechapter.txt`），与基线 `run-010/` 对比：后台 `paged` 6.4–6.6s 归零（无 `paged` 行），10MB 首屏 debug 从 1.07–1.63s 降至 427–610ms，GC 后 Java Heap 从 35,064KB 降至 24,292KB、TOTAL PSS 从 137–141MB 降至 122.7MB，同章 20 次翻页 317 帧 Janky 48 (15.14%) 与 T18 持平。release 复测待下次发版时统一跑全量。
- **T28 未发版 release A/B（TXT 索引 + 懒解析 / 图片尺寸只读文件头，2027-01-01）。** `verification/evidence/benchmarks/run-014/`（`README.md` + `raw/clean-*.txt`、`raw/warm-large-warm.txt`、`img-head-host-bench.txt`）：同一模拟器先装 `build/suye-0.1.15.apk`（before，sha256 `bc2a0276…`）采 3–5 轮，再装 T28 最终包（after，17,025,674 bytes，sha256 `188e3c5e…`）采同样轮数。方法用 clean 法（`am force-stop` → `am start` 冷启动 → 等书架稳定 → 固定坐标 `input tap` 点书 → 等 3.5s → 读 `SuyeBench` 打点 + `dumpsys meminfo`），不用轮询 dump UI（轮询法会拖慢首屏 50–100ms，数据在 `raw/cold-*.txt`，只作参考）。结果：10MB/372 章 `parse` 中位 125→45ms、`first-page` 351→213ms、Java Heap 16–24→8.0MB、TOTAL PSS 97–100→87MB；sample.txt / sample.epub / 373MB 彩绘 `parse`/`first-page`/PSS 均持平；同进程返回书架再开 `parse 0ms`（Rust 缓存命中）、`first-page` 73–83ms；`jiangmo.epub` 302 张图取尺寸主机微基准 full 4.67→head 1.26ms/张（3.7×，读取字节 391MB→19.8MB）。注意口径：T28 起 `SuyeBench` 的 `parse` 打点是「Rust 建索引（`parse_txt_index_from_path`）」耗时，不再是全量解析；结果里新增 Java Heap 指标。
- **T29 release A/B（超长单章按段懒分页，v0.1.17，2027-01-02）。** `verification/evidence/benchmarks/run-016/`（`README.md` + `raw/`）：同一模拟器、同一 release 包（versionCode 17 / 0.1.16 未 bump，17,025,674 bytes，sha256 `f9e7cfee…`）对比 T29 前（v0.1.16 代码，即 run-015 包）与 T29 后。书：`single-chapter-7mb.txt`（7,000,107 bytes，32,662 段，无章节标记）、`single-chapter-10mb.txt`（10,000,005 bytes，46,615 段）、`large-10mb.txt`（372 章，对照）。结果：7MB 单章 `first-page` 4,159 → clean 207ms（`parse 2 / segments 61 / first-page 207`）/ warm 312–319ms，`Skipped 248 frames` → click 后 0，页脚 `1/8087` → `1/27`，PSS 111,410 → 110,449KB；10MB 单章 5,106 → clean 269ms（`parse 43 / segments 81`）/ warm 164–243ms，`Skipped 305` → 0，`1/11575` → `1/27`，PSS 123,242KB；large-10mb 不切段（无 `segments` 行）、章内 42 页不变、首屏 196–266ms（run-015 216ms）。口径：T29 起 `SuyeBench` 在超长章切段时多打一行 `segments <id8> <ms>ms segments=<N>`（7MB 315 段 / 10MB 450 段）；`parse` / `first-page` 含义不变。噪声：04:37 之后宿主 CPU load 77%，连未改动的 large-372ch 也 196–266 → 911–2,083ms、`parse` 58 → 171–493ms，记录在 `raw/noisy-host-load/` 与 `../reader/run-021/clean-bench-2.txt`，不作结论；结论取 04:32 clean run（`raw/after-clean-bench.txt`）与 04:22–04:28 warm run。
- **v0.1.17 release 冒烟（2027-01-02）。** `verification/evidence/benchmarks/run-017/`（`apk.txt`、`README.md`）：versionCode 18 / 0.1.17，`build/suye-0.1.17.apk` 17,025,670 bytes sha256 `b852d99a…`；覆盖安装后书架 8 本、7MB 单章 `25/26 · 48.7%`（`segments=315`）、10MB 单章 `1/27 · 0.0%`（`segments=450`）、372 章大书 `3/42 · 53.7%`（无 `segments` 行）、sample 翻页 `1/1 100.0% → 2/2 89.6% → 1/2 79.2% → 3/3 57.0%`、FATAL/ANR 0。采集时宿主同时跑 `quickjot_api33`（emulator-5556，约 73% CPU），耗时膨胀 3–5×（large-372ch 首屏 992ms、sample 239ms），只作冒烟、不作性能结论；冷启动 / gfxinfo 未重采，沿用 `run-015/`。
- **Proof（v0.1.7）。** `verification/evidence/benchmarks/run-007/`：`README.md`、`apk.txt`、`cold-start.txt`（8 次中位 928ms）、`pss-reader.txt`/`pss-10mb-reader.txt`、`open-10mb-cold.txt`/`open-10mb-warm.txt`、`open-10mb-first-page.png/xml`、`gfxinfo-release.txt` + `gfxinfo-v017-2..7.txt` + `gfxinfo-v016-1..3.txt`（同日 v0.1.6 对照）+ `gfxinfo-rounds.txt`、`release-reader.png/xml`、`release-toolbar.png/xml`、`release-mid-drag.png/xml`（T17 整页跟手中帧）。
- **Proof。** `verification/evidence/benchmarks/run-006/`（v0.1.6 全量：`README.md`、`apk.txt`、`cold-start.txt`、`open-10mb-cold.txt`/`open-10mb-warm.txt`、`open-10mb-first-page.png/xml`、`pss-reader.txt`/`pss-10mb-reader.txt`、`gfxinfo-release.txt`、`release-reader.png/xml`、`release-toolbar.png/xml`）；`run-005/`（v0.1.5 全量 + `env-note.txt`）；`run-004/`（v0.1.4 全量）；`run-003/`（v0.1.2 全量）：`README.md`（汇总 + 与 run-001 的差异说明）、`apk.txt`、`cold-start.txt`、`open-10mb-cold.txt`、`open-10mb-warm.txt`、`open-10mb-first-page.png/xml`、`pss-reader.txt`、`pss-10mb-reader.txt`、`gfxinfo-release.txt`。`run-001/`（v0.1.0 全量，含 `readera-attempt.txt`）；`run-002/`（v0.1.1 复测冷启动与 APK）。

## Gotchas

- release 构建 `run-as` 不可用（非 debuggable）；改 release 的 SharedPreferences 只能 `pm clear` 或卸载重装。
- `wait-ui <text>` 只精确匹配 UI 树的 `text="..."`：`1/` 永远匹配不到 `1/27801`，测打开耗时不要用它，用 `SuyeBench` 的 logcat epoch 打点（设备与主机同一时钟）。
- `SuyeBench` 打点是相对进入阅读页时刻（`benchStart`）的累计毫秒；改字号触发重新分页时 `parse` 打点仍按 `benchStart` 累计（数值很大，不代表真实解析耗时）。
- **历史说明（T9–T24）：** 10MB 书首屏可见后，后台分页期间页码总数曾从已分页数增长到 14,499（v0.1.4 段间距版面；v0.1.2 为 13,656，v0.1.0 为 27,801）；T25 起已彻底移除全书后台分页，窗口只保留当前章 ± 1 章（详见 `docs/adr/0008-windowed-pagination.md`；历史方案见 `docs/adr/0003-incremental-pagination.md`）。
- T11 起 TXT 每段一个内容块（为段首首行缩进），首章逐段 `TextMeasurer` 测量，10MB 冷开首屏从 377ms 升到 645ms、全书后台分页从约 3.1s 升到约 4.6s，仍在验收线内（见 run-003 README）。
- T13 起动画 230ms（T8 spring 约 470ms），20 次翻页总帧数下降使 Janky 百分比升高，但绝对 janky 帧数几乎不变（38 → 39）；PSS 需在 force-stop 重启或切后台再回前台后测稳定值，首次安装后的值是 GC 前高水位（sample 95MB / 10MB 124MB）。
- gfxinfo 统计的是 reset 之后的帧；翻页前先 reset，翻页间隔 ≥ 0.8s 以免动画叠加。
- 模拟器 x86_64（无 ARM 转译）装不上 ReadEra（只有 arm64-v8a 原生库，`INSTALL_FAILED_NO_MATCHING_ABIS`），同机同书对比未测；尝试记录在 `readera-attempt.txt`，待真机补测。
- 模拟器是 swiftshader 软件渲染，数值只代表本模拟器，不是中端真机。
- T28 起 `SuyeBench` 的 `parse` 打点语义改为「Rust 建索引」（`parse_txt_index_from_path`），不是全量解析，与 v0.1.15 及以前的 `parse` 数值不可直接对比；对比表见 `run-014/README.md`。`first-page` 仍是从 `click` 起的累计时间（含 `parse`）。
- T29 起超长单章（> 16,000 字）按段切分（`docs/adr/0011-segment-lazy-pagination.md`）：页脚 `n/N` 为段内页码（每段约 26–27 页重置），全书百分比连续；目录/书架章节数仍按原始章。`SuyeBench` 的 `segments` 行只在发生切段时出现，基准脚本按 `click/parse/first-page` 过滤时不会匹配。宿主机负载高时模拟器耗时整体膨胀 3–10×（同一次 run 里未改动的对照书也会变慢），采集前先看宿主 CPU load；变慢的 run 留档但不要当结论。
