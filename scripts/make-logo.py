#!/usr/bin/env python3
"""由 docs/branding/logo-source.png 生成素页的品牌图标资源。

用法：py scripts/make-logo.py
输入：docs/branding/logo-source.png（1024×1024，米白底 + 墨色「素」/书页 + 朱砂印章）
输出：
  - app/src/main/res/drawable/logo_suye.png       256×256 透明底，书架顶栏用（透明底才能跟任意纸色/主题融合）
  - app/src/main/res/mipmap-*/ic_launcher.png     48/72/96/144/192，应用图标
  - app/src/main/res/mipmap-*/ic_launcher_foreground.png  108dp 自适应图标前景（内容在中心 66dp 安全区内）
  - app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml      自适应图标（底色 + 前景）
  - app/src/main/res/values/colors.xml             ic_launcher_background
  - docs/screenshots/00-logo.png                   透明底 logo 预览（README 用）
"""
import pathlib

from PIL import Image
import numpy as np

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "docs/branding/logo-source.png"
RES = ROOT / "app/src/main/res"

BG = np.array([245.0, 242.0, 234.0])  # 原图米白底
PAPER = (0xF4, 0xF0, 0xE3)  # 与书架底色 ShelfPaper 一致
INK = (0x1E, 0x1D, 0x18)
SEAL = (0xA6, 0x40, 0x2A)
# 原图是 JPEG 风格压缩：背景噪声 |Δ| ≤ ~15，抗锯齿边缘在 20–70 之间。按差值估 alpha。
LO, HI = 14.0, 70.0


def load_cutout() -> Image.Image:
    a = np.asarray(Image.open(SRC).convert("RGB")).astype(float)
    diff = np.abs(a - BG).sum(axis=2)
    alpha = np.clip((diff - LO) / (HI - LO), 0.0, 1.0)
    # 印章像素偏红：r 明显大于 g/b
    seal = (a[:, :, 0] > a[:, :, 1] + 40) & (a[:, :, 0] > a[:, :, 2] + 40)
    rgba = np.zeros(a.shape[:2] + (4,), dtype=np.uint8)
    rgba[:, :, 0], rgba[:, :, 1], rgba[:, :, 2] = INK
    rgba[seal, :3] = SEAL
    rgba[:, :, 3] = np.round(alpha * 255).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def content_box(img: Image.Image, pad: int = 4) -> Image.Image:
    """裁到墨迹/印章的包围盒，留一点边。"""
    bbox = img.getchannel("A").point(lambda v: 255 if v > 8 else 0).getbbox()
    x0, y0, x1, y1 = bbox
    return img.crop((x0 - pad, y0 - pad, x1 + pad, y1 + pad))


def fit(img: Image.Image, size: int, margin: float) -> Image.Image:
    """把图等比缩放到 size×size 的正方形画布中央，内容四周留 margin 比例。"""
    inner = round(size * (1 - 2 * margin))
    w, h = img.size
    scale = inner / max(w, h)
    resized = img.resize((round(w * scale), round(h * scale)), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    canvas.paste(resized, ((size - resized.width) // 2, (size - resized.height) // 2), resized)
    return canvas


def main() -> None:
    cut = content_box(load_cutout())
    print("content bbox size:", cut.size)

    drawable = RES / "drawable"
    drawable.mkdir(parents=True, exist_ok=True)
    fit(cut, 256, 0.06).save(drawable / "logo_suye.png")
    fit(cut, 256, 0.12).save(ROOT / "docs/screenshots/00-logo.png")

    # 应用图标：同底色米白 + 原图（前景压在圆角遮罩内）
    for density, size in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
        d = RES / f"mipmap-{density}"
        d.mkdir(parents=True, exist_ok=True)
        fit(cut, size, 0.14).save(d / "ic_launcher.png")
        # 自适应图标前景：108dp 画布，系统只显示中心 66dp（safe zone），内容再留 8% 边
        fg = round(size * 108 / 48)
        fit(cut, fg, 0.27).save(d / "ic_launcher_foreground.png")

    anydpi = RES / "mipmap-anydpi-v26"
    anydpi.mkdir(parents=True, exist_ok=True)
    (anydpi / "ic_launcher.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <background android:drawable="@color/ic_launcher_background" />\n'
        '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
        "</adaptive-icon>\n",
        encoding="utf-8",
    )
    (RES / "values/colors.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<resources>\n"
        f"    <color name=\"ic_launcher_background\">#FF{PAPER[0]:02X}{PAPER[1]:02X}{PAPER[2]:02X}</color>\n"
        "</resources>\n",
        encoding="utf-8",
    )
    print("wrote", drawable / "logo_suye.png")


if __name__ == "__main__":
    main()
