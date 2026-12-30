#!/usr/bin/env python3
"""生成大文件 TXT 样例，用于「打开 10MB TXT」基准测试（T9）。

用法：py scripts/make-large-txt.py [输出路径] [--chapters N] [--paras N]
默认输出 build/fixtures/large-10mb.txt：372 章、每章 155 段、约 12.9MB，内容确定可复现。
"""
import argparse
import pathlib

TEMPLATES = [
    "窗台上的那盆绿萝又抽出了新叶，嫩绿的颜色在晨光里显得格外精神。他给花浇了点水，又回到椅子上，把书翻到了夹着书签的那一页，慢慢地读了起来。",
    "午后的风从北边的窗子吹进来，吹动了书页的一角。他把书合上，又打开，反复了好几次，才终于翻到了下一章。",
    "读到这里，他忽然想起小时候在旧书摊上淘书的日子。那时候没有手机，没有广告，一本书可以翻来覆去读上很多遍。",
    "旧书摊摆在菜市场旁边的巷子里，摊主是个戴眼镜的老人，总爱把书按厚薄排成一排，谁要是蹲下来翻得久了，他就递过来一张小板凳。",
    "他挑书从不看封面，只看里面有没有被人写下的批注。那些铅笔留下的痕迹，像陌生人隔着许多年递过来的一句话，让他觉得这本书并不孤单。",
]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("out", nargs="?", default="build/fixtures/large-10mb.txt")
    parser.add_argument("--chapters", type=int, default=372)
    parser.add_argument("--paras", type=int, default=155)
    args = parser.parse_args()

    out = pathlib.Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    with out.open("w", encoding="utf-8", newline="\n") as f:
        for c in range(1, args.chapters + 1):
            f.write(f"第{c}章 大文件章节{c}\n")
            for p in range(args.paras):
                tpl = TEMPLATES[(c + p) % len(TEMPLATES)]
                f.write(f"这是第{c}章第{p}段，{tpl}（段落{c}-{p}）。\n")
    print(f"{out} {out.stat().st_size} bytes ({args.chapters} chapters x {args.paras} paragraphs)")


if __name__ == "__main__":
    main()
