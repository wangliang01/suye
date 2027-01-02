<p align="center">
  <img src="docs/screenshots/00-logo.png" width="96" alt="素页" />
</p>

<h1 align="center">素页 · SuYe</h1>

<p align="center">
  免费、无广告、开源的 Android 电子书阅读器<br/>
  <strong>纯本地 · 无账号 · 不申请网络权限</strong>
</p>

<p align="center">
  <a href="https://github.com/wangliang01/suye/releases/latest"><img src="https://img.shields.io/github/v/release/wangliang01/suye?label=release&color=1f1f1f" alt="Release"></a>
  <img src="https://img.shields.io/badge/License-AGPL--3.0-2b6cb0.svg" alt="AGPL-3.0">
  <img src="https://img.shields.io/badge/Android-7.0%2B-3ddc84.svg" alt="Android 7.0+">
  <img src="https://img.shields.io/badge/Kotlin-2.2.10-7f52ff.svg" alt="Kotlin">
  <img src="https://img.shields.io/badge/Rust-core-dea584.svg" alt="Rust">
  <img src="https://img.shields.io/badge/APK-15.9MB-6e6e6e.svg" alt="APK size">
</p>

> 本地导入 TXT / EPUB，原生文本栈自研分页。不推送、不采集、不联网——只管把书排好。

## 截图

<p align="center">
  <img src="docs/screenshots/01-shelf.png" width="32%" alt="书架" />
  <img src="docs/screenshots/02-reader.png" width="32%" alt="阅读页" />
  <img src="docs/screenshots/04-toc.png" width="32%" alt="目录" />
</p>
<p align="center">
  <em>书架 · 阅读页（护眼）· 目录</em>
</p>

<p align="center">
  <img src="docs/screenshots/03-typography-panel.png" width="23%" alt="排版设置" />
  <img src="docs/screenshots/05-night.png" width="23%" alt="夜间" />
  <img src="docs/screenshots/07-epub-image.png" width="23%" alt="EPUB 图文" />
  <img src="docs/screenshots/06-bookmarks.png" width="23%" alt="书签" />
</p>
<p align="center">
  <em>排版设置 · 夜间 · EPUB 图文 · 书签</em>
</p>

## 特性

### 阅读体验

- **沉浸版面**：进入阅读页隐藏系统栏，纸底护眼配色，宋体正文默认 22sp / 行高 1.6 / 边距 16dp。
- **中文排版细节**：段首首行缩进 2 字、段间距 1em、章首标题拆「第一章」+「清晨」两行；默认两端对齐，纯中文行按行补字距贴齐版心，段尾行保留自然留白。
- **页脚常驻：全书连续页码 `n/N` + 时间 + 电量**，像番茄一样从第一页连续数到最后一页（跨章不重置、不显示百分比），不用下拉状态栏就能看时间。
- **双态顶栏**：阅读态是弱化的「‹ 章节名」纯文字；呼出菜单后切换为高对比返回箭头 + 搜索 / 书签 / 书签列表，系统状态栏同时出现。

### 翻页

- **跟手覆盖翻页**：三个页面常驻，左滑当前页滑出露出下一页，右滑上一页从左侧盖入；一次手势只翻一页，可中途反向取消。
- **整页跟手**：页眉、正文、页脚作为一整张纸一起位移，跨章时邻页带自己的页码与章名参与预览，不是「固定框里刷内容」。
- **快滑不丢页**：动画可打断，手指落下即从当前帧接管，连滑连点不漏。
- **纸缘投影**：动页右缘 16dp 渐变投影，夜间自动加重。

### 排版与主题

- **5 套主题**：护眼 / 日间 / 豆绿 / 青蓝 / 夜间，即时切换并记住。
- **自定义纸底**：8 色调色盘 + 竹影角纹 + 明暗滑条。
- **可调排版**：字号 16–32、行距 1.4–2.4、边距 12–40dp、宋体 / 黑体、左对齐 / 两端对齐；实时预览，改完立即重排并按字符偏移回到原位置。
- **亮度与常亮**：真实写系统屏幕亮度；可开「阅读时屏幕常亮」。

### 书库

- **三列封面网格**：EPUB 有内嵌封面就显示真实封面（不叠书名），没有则用内置宣纸竹影底图 + 宋体书名；书名最多 2 行省略。
- **进度一眼看懂**：有章节的书显示「5章/986章」，单章或未切章的书显示「已读 55%」。
- **目录**：正 / 倒序、章名实时搜索过滤、当前章自动滚动定位；超长章会展开成「章 + 第 N 段」条目可直接跳；书签并入目录面板 Tab。
- **进度记忆**：退出重进回到上次那一页；改字号重排后仍按「章节 + 字符偏移」定位。
- **长按多选**：长按任意封面进入多选（自动勾选该书），单击切换勾选，支持全选 / 取消全选；底栏只有「重置进度」和「删除」——重置清空所选书的阅读进度（书签保留），删除二次确认后移除书库条目、本地文件及对应进度 / 书签记录；未选任何书时两项置灰。
- **跟随阅读主题**：书架底色、文字、多选栏和删除弹窗都用当前阅读主题的纸色，自定义纸底与竹影角纹也会带到书架。

### 解析

- **TXT**：自动识别 UTF-8 / UTF-16（含 BOM）/ GBK / GB18030；按「第X章 / 回 / 节 / 卷」切章，楔子 / 序 / 引子 / 后记 / 尾声 / 番外等独立标题也切章；公版书固定宽度硬换行自动识别并合并续行，整篇都是硬换行又没有缩进标记时按句末标点推断段落（约 120 字一段）；Gutenberg 的许可头尾自动剥掉。
- **EPUB**：内嵌封面（支持 EPUB3 `cover-image`、EPUB2 `<meta name="cover">` 与首页首图兜底）、章节、粗体 / 斜体 / 下划线、ruby 注音（Compose 无原生 ruby，用上标降级）、插图；固定版式（`pre-paginated`）按书脊一项一页读：整页是图的按一页一图等比缩放且进度与滑块按页联动，文字型退回正文流。
- **大 EPUB 按需读取**：导入流式落盘，解析与插图都从磁盘按需读取，373MB 图集 EPUB（302 张彩绘）也不整本进内存；插图缓存按 32MB 上限淘汰。
- **大书不卡**：10MB / 372 章，只分当前章 ± 1 段，不再后台分页全书；TXT 只建索引、按章懒解析（不再整本解析后整本传给 Kotlin），release 实测首屏 206–216ms；没有章节标记的超长单章（7–10MB 整本一个「正文」）按段落切成约 8,000 字的分页段再懒分页，首屏 4.2–5.1 秒 → 0.2–0.3 秒；全书连续页码也一样不等全书排完——当前窗口的段直接算页码，其余段先按字符估算总页数，静止时后台逐段只统计页数（不存页对象、不写章节缓存），首屏与翻页不等待。

## 架构

```
┌─────────────────────────────────────────────────────────┐
│  Kotlin · Jetpack Compose（单 Activity）                 │
│  ├─ 书架 / 阅读页 / 覆层 / 排版面板                       │
│  ├─ reader/Pagination.kt   TextMeasurer 自研分页           │
│  └─ reader/*   排版 · 主题 · 进度 · 书签                  │
└──────────────────────────┬──────────────────────────────┘
                           │ UniFFI 0.33（JNA 运行时）
┌──────────────────────────▼──────────────────────────────┐
│  Rust core · suye-core                                    │
│  ├─ TXT：编码识别 → 章节切分 → 硬换行合并                  │
│  └─ EPUB：rbook + scraper → 段落 run / ruby / 插图块       │
└──────────────────────────┬──────────────────────────────┘
                           │
        filesDir/library/<id>/（source.bin + meta.json）
        SharedPreferences（排版 · 主题 · 进度 · 书签）
```

TXT 与 EPUB 共用同一套页模型（文本块 / 插图块），所以分页、翻页、主题、进度逻辑只有一份。

设计取舍记录在 [docs/adr/](docs/adr/)：EPUB 解析与渲染、翻页动画、大书分批分页、段首缩进与硬换行合并、连续跟手翻页、单手势覆盖翻页、双态顶栏与底部三段式工具栏、视窗懒分页、EPUB 流式按需读取、TXT 索引与懒解析 / 图片头量尺寸、超长单章按段懒分页、固定版式按页渲染与内嵌封面、全书连续页码账本。

## 性能

release 构建，模拟器 `suye_api33`（Android 13 / x86_64 / 1080×2400 / swiftshader 软件渲染）。

| 指标 | 目标 | v0.1.19 实测 |
| --- | --- | --- |
| 冷启动 | < 1s | 中位 772ms（717–954ms，8 次；v0.1.16/0.1.17/0.1.18 解析与分页代码相同，未重测） |
| 阅读页 PSS | < 150MB | sample.txt 71,212KB；10MB 大书 89,619KB；373MB 彩绘 EPUB 封面页 81,384KB（v0.1.16/0.1.17/0.1.18 同代码） |
| 翻页 | 60fps | 10MB 大书 20 次：313 帧，Janky 11.50%，p50 17ms；彩绘 EPUB 20 次：320 帧，11.56%，p50 19ms（v0.1.16/0.1.17/0.1.18 同代码） |
| APK 体积 | < 20MB | 17,096,290 bytes（16.3MB，v0.1.19 实际上传） |
| 打开 10MB TXT（372 章） | < 1s | 首屏 216ms（建索引 43ms）；不再后台分页全书 |
| 打开无章节标记的单章 TXT | < 1s | 7MB 首屏 207ms（冷进程）/ 312–319ms（热）；10MB 269ms（冷进程）/ 164–243ms（热）；此前整章分页 4,159 / 5,106ms |
| 打开 373MB 彩绘 EPUB | — | 解析 19ms，首屏 63ms，封面与插图正常 |

说明：

- 上表为 v0.1.16 release 包实测；v0.1.17 = v0.1.16 + T29（仅分页单位改为分页段），v0.1.18 = v0.1.17 + T30 书架多选 + T31 解析/封面修复，解析与分页路径与 v0.1.16 基本一致，性能数据沿用（模拟器 `suye_api33`，swiftshader 软件渲染）：冷启动 / 翻页 / PSS / 372 章大书 / 彩绘 EPUB 沿用 v0.1.16 同代码数据（`run-015`），单章 TXT 为 T29 同机 A/B（`run-016`，分页段逻辑与 v0.1.17/0.1.18 相同，04:32 冷进程 run + 04:22–04:28 热启动 run）；v0.1.17 的 release 冒烟（`run-017`）在宿主被另一台模拟器占用约 73% CPU 时采集，耗时膨胀 3–5×，不作性能结论。软件渲染的模拟器不代表真机；冷启动在宿主内存紧张时曾波动到 0.9–1.5s（v0.1.4 最低 584ms）。
- 翻页帧率同理：模拟器 Janky 历史波动 8%–29%，只作趋势参考，真机复测才算数。
- 10MB 大书只分「当前章 ± 1 章」，不再为全书建页表，后台全书分页 6.9s 归零（[证据](verification/evidence/benchmarks/run-011/)）。
- 10MB TXT 只让 Rust 建索引、按章懒解析（T28）：同机 A/B `parse` 125→45ms、首屏 351→213ms、Java 堆 16–24→8.0MB、PSS 97–100→87MB；EPUB 图片尺寸只读 64KB 头，302 张图取尺寸 4.67→1.26ms/张（[证据](verification/evidence/benchmarks/run-014/)）。
- 373MB 彩绘 EPUB：导入流式落盘、解析/读图按路径直读、插图缓存 32MB 上限、SVG `<image>` 封面可解析（[证据](verification/evidence/reader/run-018/)、[run-019](verification/evidence/reader/run-019/)）。
- 超长单章（无章节标记的 7–10MB 整本一个「正文」）按段落切成约 8,000 字的分页段再懒分页（T29）：同机 A/B 首屏 7MB 4,159→207ms、10MB 5,106→269ms，普通 372 章大书不受影响（[证据](verification/evidence/benchmarks/run-016/)）。目录展开「第 N 段」可跳转（T31）；页脚本身是全书连续 `n/N`（T33）。
- **全书连续页码（T33，v0.1.19）**：[ADR 0013](docs/adr/0013-continuous-book-page-numbers.md) 段页数账本：每段只记一个整数页数（372 章 ≈ 1.5KB），当前窗口的段直接实测，其余段按首屏窗口的每页字符数估算，首屏第一帧后空闲时逐段只统计页数（不写章节缓存、翻页/拖动/面板打开时让路）。release 实测 large-10mb 首屏 `first-page` 266ms（`parse 102ms`，与 run-016 clean 266ms 持平；另一轮 307ms 属宿主波动），初始估算 `1/15754` → 静止约 8–12s 收敛为 `1/15516`；收敛后 Java Heap 5,860KB、PSS 90–95MB；20 次翻页 gfxinfo 16.23%（p50 22ms）vs 同日 v0.1.18 对照 19.22%（p50 24ms；宿主负载 80% 时两包都到 24% 上下的噪声轮次）。行为回归（sample `1/6`…`6/6`、图册 `1/2` `2/2`、liwachuan `7/15`、large-10mb 跨章 `40/41 → 80/81`、7MB 单章 315 段跨段 `27/8176 → 28/8176` 且 `1/8280` 估算收敛 `1/8176`、改字号重排 6→7 页）见 [`reader/run-024/`](verification/evidence/reader/run-024/)，基准原始数据见 [`benchmarks/run-019/`](verification/evidence/benchmarks/run-019/)。
- v0.1.14 发布说明里的基准数字实为 debug 包采集（见 `run-012` 更正），已由 `run-013`（v0.1.15 release 复测）与 `run-015`（v0.1.16）取代。

原始数据与测量方法：[`verification/evidence/benchmarks/run-020/`](verification/evidence/benchmarks/run-020/)（v0.1.19 release 冒烟）、[`run-019/`](verification/evidence/benchmarks/run-019/)（T33 连续页码首屏/翻页 A/B）、[`run-017/`](verification/evidence/benchmarks/run-017/)（v0.1.17 冒烟，v0.1.18 未单独重跑基准）、[`run-016/`](verification/evidence/benchmarks/run-016/)（T29 超长单章 A/B）、[`run-015/`](verification/evidence/benchmarks/run-015/)（v0.1.16）、[`run-014/`](verification/evidence/benchmarks/run-014/)（T28 同机 A/B）、[`run-013/`](verification/evidence/benchmarks/run-013/)（v0.1.15），历史数据见 `run-001` … `run-012`。

## 下载

- [GitHub Releases](https://github.com/wangliang01/suye/releases/latest) → 最新 APK（Android 7.0+，约 16.3MB，V2 签名，`CN=SuYe`）
- 应用不申请 `INTERNET` 权限；书库、进度、排版、书签全部只存在本机。

## 构建

环境：JDK 17、Android SDK（compileSdk 37.2）、Rust 工具链；Windows 还需 MSVC `link.exe` + Windows SDK（`scripts/build-rust.sh` 内置默认路径）。

```bash
# 1. 构建 Rust core：先跑 cargo test，再生成 UniFFI 绑定与 x86_64 / arm64-v8a 的 .so
scripts/build-rust.sh

# 2. 构建 APK
./gradlew :app:assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease    # 需根目录 keystore.properties，否则 release 不签名
```

`keystore.properties` 字段：`storeFile`、`storePassword`、`keyAlias`、`keyPassword`；`keystore/` 与 `keystore.properties` 已在 `.gitignore`，不入库。

样例素材与测试：

```bash
py scripts/make-epub-fixtures.py   # verification/fixtures/{sample,fixed-layout,fixed-layout-image,cover}.epub
py scripts/make-large-txt.py       # build/fixtures/large-10mb.txt（372 章 / 约 12.9MB）
cd suye-core && cargo test         # Rust 解析测试（TXT + EPUB）
./gradlew :app:testDebugUnitTest   # Kotlin 单元测试（书架进度、进度换算、分页段切分、页码账本）
```

## 项目结构

```
suye/
├── app/                         Android 应用
│   └── src/main/java/top/wlv587/suye/
│       ├── MainActivity.kt      书架、阅读页、覆层与全部 Composable
│       ├── reader/              分页、排版设置、主题、进度、书签
│       ├── library/             书库存储与导入、书架进度格式化
│       └── uniffi/              UniFFI 生成的 Kotlin 绑定
├── suye-core/                   Rust core（TXT / EPUB 解析）
├── docs/adr/                    架构决策记录
├── docs/screenshots/            README 截图源
├── verification/evidence/       验证证据与基准原始数据（按功能 / run-id）
├── .agent/skills/verify-suye/   模拟器驱动脚本与功能验证配方
└── scripts/                     构建 Rust、生成样例与品牌资源
```

## 验证

每个功能都有可复现的模拟器验证路径，证据落在 `verification/evidence/<feature>/<run-id>/`。

```bash
# 一键驱动（doctor / install / launch / dump-ui / screenshot / tap-id / evidence / cleanup）
.agent/skills/verify-suye/scripts/suye-verify.sh doctor
.agent/skills/verify-suye/scripts/suye-verify.sh evidence reader run-016
```

功能配方在 [`.agent/skills/verify-suye/features/`](.agent/skills/verify-suye/features/)：书架与导入、阅读页、排版、主题、目录与进度、书签、EPUB 图文。稳定句柄统一用 Compose `testTag`（`testTagsAsResourceId = true`）。

## 路线图

- **真机基准校准**：冷启动、PSS、翻页帧率、ReadEra 同机同书对比（模拟器 x86_64 装不上 ReadEra 的 arm64 原生库）。
- 问题与计划见 [Issues](https://github.com/wangliang01/suye/issues)。

## 已知限制

- **不解析 EPUB 复杂 CSS 与脚本**：忽略多栏（columns）、绝对定位与 JavaScript 脚本，文字型退回普通正文流，保持纯本地自研排版与低内存开销。
- **全书连续页码先估算后精确**：打开书或改排版后，未统计到的分页段先按当前版面每页字符数估算总页数；静止时后台逐段实算收敛为精确值（翻页、拖动、面板操作期间让路），超长单章（300+ 段）需要十余秒量级。收敛过程中总页数（及当前页之前的前缀）会小幅跳动；首屏与翻页不等待全量分页。
- **纯硬换行公版书段落基于标点推断**：对没有任何缩进与空行标记的纯硬换行文本，按句末标点推断段落（约 120 字一段），可能与作者原始段落存在微小差异。
- **v1 暂未支持**：书内全文高亮划线、词典查询、TTS 听书、多端云同步、账号系统与后端服务（保持纯本地、无网络、无广告）。

## 许可

[AGPL-3.0](LICENSE)
