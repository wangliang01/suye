# -*- coding: utf-8 -*-
"""T25 逐字回归：把 sample 6 页 UI 树里的 reader_page 文本拼接，与 fixture 正文逐字比对（去空白口径）。"""
import sys
import xml.etree.ElementTree as ET

sys.stdout.reconfigure(encoding="utf-8", errors="replace")
base = r"D:/wangliang/ai/suye/verification/evidence/reader/run-017/xml/"
parts = []
counts = []
for i in range(1, 7):
    tree = ET.parse(base + "text-page0%d.xml" % i)
    texts = [
        node.get("text") or ""
        for node in tree.iter("node")
        if node.get("resource-id") == "reader_page"
    ]
    counts.append(len(texts))
    parts.append("".join(texts))

ui_all = "".join(parts)
orig_lines = [
    line
    for line in open(r"D:/wangliang/ai/suye/verification/fixtures/sample.txt", encoding="utf-8").read().splitlines()
    if not (line.startswith("第") and "章" in line)
]
norm = lambda s: "".join(s.split())
a, b = norm(ui_all), norm("".join(orig_lines))
print("per-page reader_page counts:", counts)
print("ui body chars:", len(a), "fixture body chars:", len(b))
print("equal:", a == b)
if a != b:
    sys.exit(1)
