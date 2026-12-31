# ADR 0006：单手势一屏内覆盖式翻页 + 段间距 1em

- 状态：已采纳（2026-12-31，T14 / issue #15；取代 ADR 0005 中的翻页几何、多页手势与段间距系数）
- 背景：v0.1.4 真机反馈两件事：① 段落间距仍不够（对比番茄截图）；② 翻页效果是两页一起平移，而不是用户想要的「覆盖」——向右滑时上一页从左侧盖在当前页上，向左滑时当前页滑出露出下层的下一页。且用户在确认交互时明确：「手不松一直滑，也只是在这屏里面滑，没有连续翻多页，松手按速度和位置决定落定还是弹回」。

## 决定

1. **翻页几何改为覆盖式（单手势 `offset ∈ [-1, 1]`）**
   - 图层顺序从下到上：`nextPage` → `currentPage` → `prevPage`（各用 `key(index±1)` 常驻渲染）。
   - 每张纸 `PageContent` 根 `Column` 必须设不透明底 `.background(theme.paper)`，否则上层盖住下层时文字重影。
   - 向左滑（`offset < 0`）：`currentPage` `translationX = offset * turnWidthPx` 向左滑出，`nextPage` 在下层原地（`translationX = 0`）露出；右缘 16dp 线性渐变投影（贴边黑 16% → 外侧透明）挂在 `currentPage` 右缘外侧，`alpha = -offset`。
   - 向右滑（`offset > 0`）：`prevPage` 在最上层 `translationX = (offset - 1) * turnWidthPx` 从左侧盖入，`currentPage` 原地静止；同款右缘投影挂在 `prevPage` 右缘外侧，`alpha = offset`。
   - `dragBy` 限制 `raw.coerceIn(-1f, 1f)`（首页往右 / 末页往左仍用 30% 阻尼，上限 ±0.35）；`releaseTurn` 按速度（≥600dp/s）或位移（≥12% 屏宽）只返回 `delta ∈ {-1, 0, +1}`。
2. **快速连滑不丢页**
   - `pointerInput` key 去掉 `index`（改为 `pages.size, widthPx, heightPx, settings`），避免 commit 翻页后重启手势检测器吞掉紧随的下一滑；手势内通过 `curIndex()` 读最新页号。
   - `onDragStart` 在 `animJob.cancel()` 之后，若 `turnTarget >= 0 && turnTarget != curIndex()`，先 `commitTurn(turnTarget)` 再起新手势。原因：本模型 `offset` 限在 `[-1, 1]`，不像 T13 能越过 -1 累积；若不先把未完成的上一腿落定，连滑 3 次都会从旧页算，只翻 1 页。
3. **段间距改为 1em，并修复两处 bug**
   - `paragraphGapDp = settings.fontSizeSp.dp`（默认 22sp → 22dp；行高 1.6 不变）。
   - `Pagination.addText` 去掉 `!headingPending` 条件，只保留 `items.isNotEmpty()`（否则章首第一段后/标题后口径不一致）。
   - `PageContent` 补上段间 `Spacer(Modifier.height(paragraphGap))`（T13 测量阶段加了 `paragraphGapPx`，但渲染侧漏加，导致 22sp 下段间空白实测等于行间空白）。

## 后果

- 默认 22sp 下 `sample.txt` 仍为 6 页（963 字逐字一致），行间空白 39px、段间空白 86–87px。
- 10MB TXT 页数从 14,499（v0.1.4）增至 15,516（v0.1.5），冷开首屏 714ms、重开 355ms；PSS 99,417 KB；20 次翻页 gfxinfo 308 帧 / Janky 33（10.71%）。
- 已知限制（留后续）：`BoxWithConstraints` 位于 `padding(horizontal = sideInset)` 内，拖动时纸边与文字会在左右边距处被裁切，而非整屏边缘。
- 验证：`verification/evidence/reader/run-010/`（中间帧四区像素误差均为 0.0、阴影带宽 42px 衰减到 0、6 页文本一致、连滑/连点/回弹/混合手势/重启恢复）；`verification/evidence/benchmarks/run-005/`。
