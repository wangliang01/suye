# 素页（SuYe）

免费、无广告、开源的 Android 电子书阅读器。本地导入 TXT / EPUB，原生文本栈自研分页，纯本地、无账号、不联网。

## 下载

- [GitHub Releases](https://github.com/wangliang01/suye/releases/latest) → `suye-0.1.12.apk`（Android 7.0+，约 15.9MB，release 签名）
- 应用不申请 `INTERNET` 权限；书库、进度、设置、书签只存在本机。

## 截图

![素页 Logo](docs/screenshots/00-logo.png)

| 书架 | 阅读页（护眼） | 排版设置 | 夜间 |
|---|---|---|---|
| ![书架](docs/screenshots/01-shelf.png) | ![阅读页](docs/screenshots/02-reader.png) | ![排版设置](docs/screenshots/03-typography-panel.png) | ![夜间](docs/screenshots/05-night.png) |

| 目录 | 书签 | EPUB 图文 |
|---|---|---|
| ![目录](docs/screenshots/04-toc.png) | ![书签](docs/screenshots/06-bookmarks.png) | ![EPUB](docs/screenshots/07-epub-image.png) |

## 功能（v1）

- **书架**：番茄式 3 列封面网格——顶栏左侧是墨色「素」字书页 + 朱砂印章的品牌 Logo，每本书一张宣纸竹影封面（内置底图 `cover_default.webp`：宣纸底、墨竹、双线框、朱砂「素」印，上面叠宋体书名），封面下显示书名（最多 2 行省略）与进度：有章节结构的书显示「{当前章}章/{总章数}章」（旧书自动回填总章数），单章 / 未切章的书降级显示「已读 X%」（按正文字符位置估算，未读为「已读 0%」）；空书架有线描书页与导入引导；桌面图标同为该 Logo（自适应图标，底色米白）
- **导入**：TXT（UTF-8 / GBK / GB18030 等自动识别编码，按「第X章」等切分章节；公版书固定宽度硬换行会自动合并续行）；EPUB（章节、粗体/斜体/下划线、ruby 注音、插图；固定版式 EPUB 会提示不支持）
- **阅读页**：番茄式沉浸版面——隐藏系统栏、纸底护眼配色、宋体正文默认 22sp / 行高 1.6 / 边距 16dp、段首首行缩进 2 字 + 段间距 1em、章首标题拆「第一章」+「清晨」两行、底部页码 + 时间 + 电量；双态顶栏——阅读态左上弱化「‹ 当前章节标题」纯文字，菜单态系统状态栏出现、高对比纯返回箭头 + 书签/书签列表图标
- **工具栏**：点屏幕中间 1/3 呼出底部三段式工具栏——进度行（章名 + 页数 + 百分比）/ 上一章 · 拖动进度滑块跳页 · 下一章 / 目录 · 一键夜间 · 设置（字号、行距、边距、字体、对齐、主题）
- **翻页**：点击左右 1/3 或左右滑动翻页，可跨章；三页常驻的跟手**覆盖**翻页（左滑当前页滑出露出下一页，右滑上一页从左侧盖入，右缘 16dp 投影，一次手势一屏内，可打断/快滑连点不丢页，tween 230ms 收尾）；整页跟手——每页的页眉（‹ 章名）、正文、页脚（页码/时间/电量）作为一张纸一起位移，跨章时邻页带自己的页眉页脚参与预览，夜间投影加重
- **排版设置**：对齐番茄骨架的同底色设置面板——亮度（自绘胶囊滑块真实调屏亮 + 护眼模式切换）、字号与字体（A-/A+、宋体/黑体分段胶囊）、颜色（日间/护眼/豆绿/青蓝/夜间 5 色点）、背景风格卡（护眼/暖宣/竹影/素麻 + 自定义纸底调色盘与明暗条）、翻页模式、间距设置（行距/边距/对齐/实时预览，默认两端对齐：中文行按行补字距贴齐版心，左右留白对称）与更多阅读设置（屏幕常亮/恢复默认），即时重排并持久化
- **主题**：护眼 / 日间 / 豆绿 / 青蓝 / 夜间 5 种，支持浅色自定义纸底与竹影角纹，即时切换并持久化
- **目录、进度记忆、书签**：目录支持正倒序、章名实时搜索过滤与当前章自动滚动定位；书签并入目录面板 Tab 便捷管理；退出重进回到上次位置
- **大书渐进分页**：进度锚点章同步分页、其余章节后台前后补齐，10MB TXT 首屏 < 1s 可见；重开直接落在上次读到的页

## 技术栈

- Kotlin + Jetpack Compose（Material3），单 Activity；AGP 9.5.3 / Kotlin 2.2.10 / Compose BOM 2026.12.00 / Gradle 9.9.4 / minSdk 24 / compileSdk 37.2
- Rust core（`suye-core/`，`rbook` + `scraper`）解析 TXT / EPUB，经 UniFFI 0.33 桥接（JNA 运行时）
- 分页：Kotlin 侧用 Compose `TextMeasurer` 自研分页（`reader/Pagination.kt`），TXT / EPUB 共用同一套「内容项（文本/插图）」页模型
- 数据：书库文件存 `filesDir/library/<id>/`，设置 / 进度 / 书签存 SharedPreferences；无数据库、无网络、无账号

## 基准（release 构建，模拟器实测）

| 指标 | 目标 | 实测 |
|---|---|---|
| 冷启动 | < 1s | v0.1.4 参考基线中位 584ms（518–637ms）；v0.1.7 测时宿主内存偏紧中位 928ms；v0.1.8 中位 967ms（906–1485ms，5 次含 1 次离群） |
| 阅读页 PSS | < 150MB | v0.1.7 sample 61,299 KB（~60MB）；v0.1.8 EPUB sample 71,593 KB（含插图解码） |
| 翻页帧率 | 60fps | 20 次翻页（v0.1.8 release）：310 帧 Janky 31（10.00%），p50 17 / p90 25 / p95 32 ms |
| APK 体积 | < 20MB | 16,617,265 bytes（15.8MB，v0.1.8） |
| 打开 10MB TXT | < 1s | v0.1.7 实测：点击→首屏冷进程 733ms / 同进程重开 406ms；全书 15,516 页约 4.36–4.79s 后台补齐（v0.1.8 未重测） |
| 同机同书对比 ReadEra | 记录 | 未测：模拟器 x86_64 装不上（ReadEra 仅 arm64-v8a 原生库），待真机补测 |

> 测试环境：模拟器 `suye_api33`（Android 13 / x86_64 / 4 核 / 1080×2400 / swiftshader 软件渲染），**不是中端真机**，数值只代表本模拟器，真机实测后可校准。
> 以上均为 v0.1.8 实测（[`run-008`](verification/evidence/benchmarks/run-008/README.md)）；历史数据见 `run-007`（v0.1.7）、`run-006`（v0.1.6）、`run-005`（v0.1.5）、`run-004`（v0.1.4）、`run-003`（v0.1.2）、`run-001`（v0.1.0）、`run-002`（v0.1.1）。
> 方法、原始日志与 ReadEra 安装尝试记录见 [`verification/evidence/benchmarks/run-008/`](verification/evidence/benchmarks/run-008/README.md) 与 `run-001/readera-attempt.txt`。

## 构建

需要 JDK 17、Android SDK（compileSdk 37.2）、Rust 工具链（Windows 还需 MSVC link.exe + Windows SDK，`scripts/build-rust.sh` 内置默认路径）。

```bash
# 1. 构建 Rust core（先跑 cargo test，再生成 UniFFI 绑定与 x86_64 / arm64-v8a 的 .so）
scripts/build-rust.sh

# 2. 构建 APK
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease      # 需要根目录 keystore.properties（不入库），否则 release 不签名
```

`keystore.properties` 字段：`storeFile`、`storePassword`、`keyAlias`、`keyPassword`（`keystore/` 与 `keystore.properties` 已在 `.gitignore`）。

样例素材：

```bash
py scripts/make-epub-fixtures.py    # verification/fixtures/sample.epub、fixed-layout.epub
py scripts/make-large-txt.py        # build/fixtures/large-10mb.txt（372 章、约 12.9MB，基准用）
cd suye-core && cargo test          # Rust 解析测试（TXT + EPUB）
```

## 验证

- 模拟器驱动技能：`.agent/skills/verify-suye/`（`scripts/suye-verify.sh <doctor|emulator-start|build|install|launch|tap-id|tap-text|screenshot|evidence|cleanup>`），功能配方见 `features/`。
- 证据：`verification/evidence/<feature>/<run-id>/`；基准：`verification/evidence/benchmarks/run-008/`。
- 决策记录：`docs/adr/`（EPUB 解析与渲染、翻页动画、大书分批分页、段首缩进与硬换行合并、连续跟手翻页与排版面板重做、单手势覆盖式翻页与段间距 1em、双态顶栏与底部三段式工具栏）。

## 已知限制

- 不支持复杂 CSS 与固定版式 EPUB（导入时拒绝并提示）。
- v1 不做：标注、搜索、词典、TTS、同步、账号、云同步、后端。
- 单章 10MB 的 TXT（没有章节标记）仍是整章一次性分页，首屏会慢。
- 公版书里没有缩进标记、整篇硬换行的文本（如 Gutenberg《李娃传》）会被合并成一整段；「楔子」「序」这类不叫「第 X 章」的标题不会单独切章。

## 许可

[AGPL-3.0](LICENSE)
