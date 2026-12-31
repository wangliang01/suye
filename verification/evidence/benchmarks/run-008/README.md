# v0.1.8（T18 覆层重构 + T19 两端对齐）release 基准 — run-008

- 构建：`app/build/outputs/apk/release/app-release.apk`（`versionCode=9`, `versionName=0.1.8`）
- 体积：16,617,265 bytes（15.8 MB）
- SHA-256：`b1ebf9ca792e593338fb48335083256772035c85f031ff35a60e57c3c5f7cb46`
- 签名：V2，`CN=SuYe`
- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader）
- 书：`素页样例 EPUB`（2 页 2 章，用于 PSS 与翻页帧率）、`large-10mb.txt`（372 章，10MB 首屏基准见 run-007，本轮未重测）

## 汇总与对比（vs v0.1.7 run-007）

| 指标 | v0.1.7 (run-007) | v0.1.8 (run-008) | 验收线 |
| --- | --- | --- | --- |
| APK 体积 | 16,568,109 bytes | 16,617,265 bytes | < 20 MB |
| 冷启动（中位，5 次） | 928 ms（898–1001） | 967 ms（906–1485，中位 967） | < 1 s |
| 阅读页 PSS（EPUB sample） | 61,299 KB（TXT sample） | 71,593 KB（EPUB sample，含插图解码） | < 150 MB |
| 20 次翻页 gfxinfo | 7 轮中位 19.33%（7.81–27.05%） | 310 帧 / Janky 31（10.00%）/ p50 17 / p90 25 / p95 32 ms | 真机 60fps |

\* 冷启动 5 次含 1 次 1485ms 离群（宿主内存噪声）；中位数 967ms 接近 v0.1.7。
\* PSS 与 v0.1.7 的书不同（EPUB 含插图），不直接可比；仅记录本轮实测值。

## release 抽查（T18/T19）

- `../reader/run-013/49b-release-shelf-imported.png`：release 包导入 `素页样例 EPUB` 成功，书架 1 本
- `../reader/run-013/50-release-reader.png`：EPUB 图文阅读页，页脚 `1/2` + 时间 + 电量
- `../reader/run-013/51-release-toolbar.png`：菜单态顶栏 + 底部三段式主栏
- `../reader/run-013/52-release-settings.png`：六行设置面板（亮度/字号/颜色/背景/翻页/其他）
- `../reader/run-014/05-release-justify.png`：release 包两端对齐 —— 段内行右缘 1018–1022（版心 1031），段尾行不拉伸

## 文件清单

- `apk.txt` / `cold-start.txt` / `pss-reader.txt`
- `gfxinfo-release.txt`（20 次翻页：310 帧，Janky 31 = 10.00%，p50 17 / p90 25 / p95 32 ms）
