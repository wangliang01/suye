# 测试素材（fixtures）

## 可入库的合成样例（体积小、无版权问题）

- `sample.txt`：3 章样例书（963 字 → 正文 948 字 + 3 个章节标题）
- `single-chapter.txt`：无章节标记的短篇（1 章「正文」4 页，验证 `已读 X%`）
- `sample.epub` / `fixed-layout.epub`：EPUB 样例（固定版式用于验证拒绝逻辑）

## local-books/：本地真实电子书（不入库）

真实电子书体积大且有版权，仅作本地验证素材放在 `verification/fixtures/local-books/`，
已在 `.gitignore` 忽略，**不要提交**：

- `wojiushini.epub`（764 KB，68 章，10 张图）——普通文字 EPUB
- `jiangmo.epub`（373 MB，304 个 spine 文档，302 张图）——图片为主的大 EPUB

用法：`adb push verification/fixtures/local-books/<file> /sdcard/Download/` 推到模拟器，
再在应用里用「导入」选择该文件。
