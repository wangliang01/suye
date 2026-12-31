# ADR 0005：三页常驻的跟手覆盖翻页 + 段间距 + 排版面板重做

- 状态：已采纳（2026-12-31，T13 / issue #14；翻页几何、多页手势与段间距系数已被 [ADR 0006](0006-overlay-page-turn-and-1em-paragraph-gap.md) 取代）
- 背景：用户真机反馈四件事：① 翻页延迟高、快滑没反应，要番茄那种「连续滑动翻页、间隔很短」；② 左右留白看起来不对称（右边显得更多）；③ 第二次进入阅读先闪第 1 页再跳到真实进度；④ 段落之间没有间距，排版面板不够美观。设计依据为用户提供的 `fanqie-reader-ux` 规范（三页缓冲跟手覆盖、阈值/速度、单击热区 1-1-1、段首缩进 + 段间距、圆角底部弹窗 + 实时预览）。

## 候选方案

1. **沿用 T8 的「单页 + Animatable 平移动画」，只把动画加快**：拖动时只有当前页和相邻页按同一位移平移，但状态机是「一次翻一页、动画期间忽略新输入」，快滑/连点仍会丢页或排队，做不到跟手覆盖，不选。
2. **用 Compose `HorizontalPager` 代替自研手势**：Pager 自带跟手、吸附与多页动画，但翻页吸附阈值/速度是内部固定参数，且大书页表后台追加、向前补页时需要对页索引做平移，Pager 的页面状态与索引模型不好同步，不选（未做原型实测，属架构判断）。
3. **自研三页常驻 + 单一 `offset`（单位：页）**（采纳）：当前页与前后邻页始终组合（邻页停在屏外），`graphicsLayer { translationX }` 由同一个 `offset` 驱动；拖动/松手/点击统一走 `settleTo(targetPage)`，可随时被新手势打断。

## 决定

- **翻页状态**（`MainActivity.kt` 的 `ReaderScreen`）：
  - `offset: Float`（当前页平移，单位页；负 = 向左滑 = 看下一页，正 = 向右滑 = 看上一页）；`turnTarget: Int`（动画目标绝对页，-1 空闲）；`animJob: Job?`。
  - 页面槽位 `slot(i) = (i - index + offset) * turnWidthPx`；`index±1` 两个邻页用 `key(i)` 常驻渲染（静止时停在 ±1 屏宽外），拖动时真实内容从另一侧滑入；当前页两侧叠 16dp 渐变投影（alpha 分别为 `-offset` / `offset`）。
  - 手势 `detectHorizontalDragGestures`：`dragBy` 直接改 `offset`（首页 / 末页之外越界时 30% 阻尼；阻尼只在 `index == 0` / 末页生效）；`releaseTurn(velocityPx)` 按速度（600dp/s）或位移（12% 屏宽）决定翻页，用 `floor/ceil/roundToInt(offset)` 计算目标页，支持一次拖过多页；否则回弹。
  - 动画 `settleTo(targetPage)`：`tween(230 + 110 × (页距-1)，上限 420ms，FastOutSlowInEasing)`；结束后 `commitTurn`（写 `pageIndex`、`anchor`、`offset = 0`）。拖动/点击先 `animJob.cancel()` 再从当前 `offset` 续滑（可打断）。
  - 点击左/中/右 1/3 热区不变（`reader_prev` / `reader_menu` / `reader_next`）；连续点击按 `turnTarget` 递进，不丢页。
- **首次组合即落在进度页**：首屏同步分「锚点章」（`startChapter = anchor?.chapterIndex`，其余章节后台先向后、再向前补齐，每批 16 章），不再先组合第 1 页再 `LaunchedEffect` 跳转；向前补页（`front`）时把 `pageIndex` / `turnTarget` 右移 `front.size` 并取消动画，避免当前页突然变成前面章节的内容。
- **段间距**：`Pagination.paginateChapters(paragraphGapPx)`，`paragraphGapPx = fontSizeSp × 0.5dp`（22sp 时 11dp）；段与段之间加 gap（章首标题后不加），跨页切片不重复加。sample.txt 由 5 页变 6 页（963 字逐字一致）。
- **左右对称**：去掉 T11 遗留的整块左缩进后正文左右 padding 都是 `marginDp`（16dp）；满行右缘剩余的 14px 是「行宽除不尽 1 个全角字」的正常余量，不是边距不对称。
- **默认对齐 = 左对齐（START）**：像素级对比同一页 `TextAlign.Start` 与 `TextAlign.Justify` 截图逐字节相同（sha256 一致），纯中文正文下两者渲染无差别（之前的「Justify 拉开字距」判断不成立）；默认值取番茄式左对齐。T13 开发中间的 v3/v4 迁移（曾把旧值强写为 JUSTIFY 再改回 START）未发布过、无真实用户受影响，已删除，`defaultsVersion` 回到 2。
- **排版面板重做**（`TypographyPanel`）：标题行「排版设置」+ 右侧 `bookmark_button`「书签」/ `toc_button`「目录」/ `typo_close`「完成」；实时预览 `TypographyPreview`（纸底卡片、两段示例文字，跟随字号/行距/边距/对齐/字体/主题）；四行并列选项（主题 `theme_eye/day/night`、字体 `typo_font_serif/sans`、对齐 `typo_align_start/justify`，选中为墨色底纸色字、`semantics { selected = checked }`）；三行步进器（`typo_size_*`、`typo_lineheight_*`、`typo_margin_*`）；底部留白 40dp。旧句柄 `typo_font` / `typo_align_toggle` 移除。
- `TypographySettings` 删掉面板重做后不再使用的 `nextFont()` / `nextAlign()`。

## 后果

- sample.txt 5 页 → 6 页（第 1/4/6 页为章首），sample.epub 仍 2 页。
- 快速连滑 3 次（50ms 滑动）1/6 → 4/6，连点右 1/3 3 次 1/6 → 4/6；末页阻尼不越界；反向拖回取消仍停原页。
- 三页常驻让静止时多渲染两个屏外页面；帧率与内存以 release 基准为准（`verification/evidence/benchmarks/run-004/`）。
- 已知限制：拖动一次最多翻到已分页的页；大书后台补页期间若发生向前补页，动画直接落定到当前页（不保留半程动画）。
- 验证：`verification/evidence/reader/run-009/`（连滑/连点/边界/反向取消/三页缓冲截图、6 页文本一致、主题/面板/修改与重启保留、EPUB 回归、START vs JUSTIFY 像素对比）。
