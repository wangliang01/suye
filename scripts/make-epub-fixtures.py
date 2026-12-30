"""生成 EPUB 测试素材（可重复执行）：
  verification/fixtures/sample.epub           两章、内联样式(b/i/u/ruby)、插图
  verification/fixtures/fixed-layout.epub     固定版式（pre-paginated）EPUB，应被拒绝
cargo 测试通过 include_bytes 引用 verification/fixtures 下的这两个文件。
"""
import pathlib
import struct
import zipfile
import zlib

ROOT = pathlib.Path(__file__).resolve().parent.parent

CONTAINER = """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
  <rootfiles>
    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
  </rootfiles>
</container>
"""


def make_png(width: int, height: int) -> bytes:
    rows = []
    for y in range(height):
        row = bytearray([0])
        for x in range(width):
            r = 232 - int(60 * x / width)
            g = 227 - int(40 * y / height)
            b = 207 - int(80 * x / width)
            if 140 <= x < 340 and 70 <= y < 200:
                r, g, b = 120, 90, 60
            row += bytes((r, g, b))
        rows.append(bytes(row))
    raw = b"".join(rows)

    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0))
        + chunk(b"IDAT", zlib.compress(raw, 9))
        + chunk(b"IEND", b"")
    )


def make_opf(title: str, fixed_layout: bool) -> str:
    meta = '    <meta property="dcterms:modified">2026-12-30T00:00:00Z</meta>\n'
    if fixed_layout:
        meta += '    <meta property="rendition:layout">pre-paginated</meta>\n'
    return f"""<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="bookid">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:identifier id="bookid">urn:uuid:11111111-2222-3333-4444-555555555555</dc:identifier>
    <dc:title>{title}</dc:title>
    <dc:language>zh-CN</dc:language>
{meta}  </metadata>
  <manifest>
    <item id="ch1" href="text/ch1.xhtml" media-type="application/xhtml+xml"/>
    <item id="ch2" href="text/ch2.xhtml" media-type="application/xhtml+xml"/>
    <item id="pic" href="images/pic.png" media-type="image/png"/>
  </manifest>
  <spine>
    <itemref idref="ch1"/>
    <itemref idref="ch2"/>
  </spine>
</package>
"""


CH1 = """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml">
<head><title>第一章 晨光</title></head>
<body>
  <h1>第一章 晨光</h1>
  <p>清晨的光落在书页上，<b>加粗的句子</b>、<i>倾斜的字</i>和<u>带下划线的词</u>都能看清。</p>
  <p>生僻字也能注音：<ruby>漢字<rp>(</rp><rt>hàn zì</rt><rp>)</rp></ruby>是书中常见的 ruby 写法。</p>
  <p><img src="../images/pic.png" alt="晨光插图"/></p>
  <p>图片下面还有一段正文，用来确认图文顺序：一页一句，翻页不丢字。</p>
</body>
</html>
"""

CH2 = """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml">
<head><title>第二章 夜读</title></head>
<body>
  <h1>第二章 夜读</h1>
  <p>夜里的灯下，书页翻动的声音很轻。<strong>重点</strong>和<em>强调</em>都用内联样式标出。</p>
  <p>床前明月光，疑是地上霜。</p>
</body>
</html>
"""


def write_epub(out: pathlib.Path, title: str, fixed_layout: bool) -> None:
    out.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out, "w") as z:
        z.writestr(zipfile.ZipInfo("mimetype"), "application/epub+zip", compress_type=zipfile.ZIP_STORED)
        files = {
            "META-INF/container.xml": CONTAINER,
            "OEBPS/content.opf": make_opf(title, fixed_layout),
            "OEBPS/text/ch1.xhtml": CH1,
            "OEBPS/text/ch2.xhtml": CH2,
        }
        for path, text in files.items():
            z.writestr(path, text.encode("utf-8"), compress_type=zipfile.ZIP_DEFLATED)
        z.writestr("OEBPS/images/pic.png", make_png(480, 270), compress_type=zipfile.ZIP_DEFLATED)
    print(f"wrote {out} ({out.stat().st_size} bytes)")


if __name__ == "__main__":
    write_epub(ROOT / "verification/fixtures/sample.epub", "素页样例 EPUB", False)
    write_epub(ROOT / "verification/fixtures/fixed-layout.epub", "固定版式样例", True)
