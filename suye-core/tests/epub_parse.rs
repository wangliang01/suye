use suye_core::{
    epub_cover_href_from_path, parse_epub, parse_epub_from_path, read_epub_image, read_epub_image_from_path,
    read_epub_image_head_from_path, EpubBlock, InlineRun, ParseError,
};

const SAMPLE: &[u8] = include_bytes!("../../verification/fixtures/sample.epub");
const FIXED_LAYOUT: &[u8] = include_bytes!("../../verification/fixtures/fixed-layout.epub");
const FIXED_LAYOUT_IMAGE: &[u8] = include_bytes!("../../verification/fixtures/fixed-layout-image.epub");
const COVER: &[u8] = include_bytes!("../../verification/fixtures/cover.epub");

fn paragraph_text(runs: &[InlineRun]) -> String {
    runs.iter().map(|r| r.text.as_str()).collect()
}

#[test]
fn parses_epub_into_chapters_with_blocks_and_styles() {
    let book = parse_epub(SAMPLE.to_vec()).unwrap();
    assert_eq!(book.title, "素页样例 EPUB");
    assert_eq!(book.chapters.len(), 2);
    assert_eq!(book.chapters[0].title, "第一章 晨光");
    assert_eq!(book.chapters[1].title, "第二章 夜读");

    let blocks = &book.chapters[0].blocks;
    assert_eq!(blocks.len(), 4, "blocks: {:?}", blocks);

    let EpubBlock::Paragraph { runs } = &blocks[0] else {
        panic!("first block should be a paragraph");
    };
    assert_eq!(
        paragraph_text(runs),
        "清晨的光落在书页上，加粗的句子、倾斜的字和带下划线的词都能看清。"
    );
    let bold: Vec<_> = runs.iter().filter(|r| r.bold).map(|r| r.text.as_str()).collect();
    let italic: Vec<_> = runs.iter().filter(|r| r.italic).map(|r| r.text.as_str()).collect();
    let underline: Vec<_> = runs
        .iter()
        .filter(|r| r.underline)
        .map(|r| r.text.as_str())
        .collect();
    assert_eq!(bold, vec!["加粗的句子"]);
    assert_eq!(italic, vec!["倾斜的字"]);
    assert_eq!(underline, vec!["带下划线的词"]);

    let EpubBlock::Paragraph { runs } = &blocks[1] else {
        panic!("second block should be a paragraph");
    };
    assert_eq!(
        paragraph_text(runs),
        "生僻字也能注音：漢字是书中常见的 ruby 写法。"
    );
    let ruby: Vec<_> = runs.iter().filter(|r| r.ruby.is_some()).collect();
    assert_eq!(ruby.len(), 1);
    assert_eq!(ruby[0].text, "漢字");
    assert_eq!(ruby[0].ruby.as_deref(), Some("hàn zì"));

    let EpubBlock::Image { src, alt } = &blocks[2] else {
        panic!("third block should be an image: {:?}", blocks[2]);
    };
    assert_eq!(src, "/OEBPS/images/pic.png");
    assert_eq!(alt, "晨光插图");

    let EpubBlock::Paragraph { runs } = &blocks[3] else {
        panic!("fourth block should be a paragraph");
    };
    assert_eq!(
        paragraph_text(runs),
        "图片下面还有一段正文，用来确认图文顺序：一页一句，翻页不丢字。"
    );

    // 第二章：strong/em 内联样式
    let blocks = &book.chapters[1].blocks;
    let EpubBlock::Paragraph { runs } = &blocks[0] else {
        panic!("ch2 first block should be a paragraph");
    };
    assert_eq!(
        paragraph_text(runs),
        "夜里的灯下，书页翻动的声音很轻。重点和强调都用内联样式标出。"
    );
    assert!(runs.iter().any(|r| r.text == "重点" && r.bold));
    assert!(runs.iter().any(|r| r.text == "强调" && r.italic));
}

#[test]
fn reads_epub_image_resource() {
    let book = parse_epub(SAMPLE.to_vec()).unwrap();
    let src = book.chapters[0]
        .blocks
        .iter()
        .find_map(|b| match b {
            EpubBlock::Image { src, .. } => Some(src.clone()),
            _ => None,
        })
        .unwrap();
    let bytes = read_epub_image(SAMPLE.to_vec(), src).unwrap();
    assert!(bytes.starts_with(b"\x89PNG"));
    assert!(matches!(
        read_epub_image(SAMPLE.to_vec(), "/OEBPS/images/nope.png".to_string()),
        Err(ParseError::ResourceNotFound)
    ));
}

#[test]
fn fixed_layout_text_epub_is_read_as_normal_flow() {
    // T31：固定版式不再拒绝；文字型固定版式按普通正文流解析。
    let book = parse_epub(FIXED_LAYOUT.to_vec()).unwrap();
    assert!(book.fixed_layout);
    assert_eq!(book.title, "固定版式样例");
    assert_eq!(book.chapters.len(), 2);
    assert_eq!(book.chapters[0].title, "第一章 晨光");
    assert_eq!(book.chapters[1].title, "第二章 夜读");
    let has_text = book.chapters[0]
        .blocks
        .iter()
        .any(|b| matches!(b, EpubBlock::Paragraph { .. }));
    assert!(has_text, "文字型固定版式应产出段落块");

    let sample = parse_epub(SAMPLE.to_vec()).unwrap();
    assert!(!sample.fixed_layout, "可重排 EPUB 不应被标成固定版式");
}

#[test]
fn fixed_layout_image_pages_become_one_image_per_spine_item() {
    let book = parse_epub(FIXED_LAYOUT_IMAGE.to_vec()).unwrap();
    assert!(book.fixed_layout);
    assert_eq!(book.title, "固定版式图册");
    assert_eq!(book.chapters.len(), 2, "书脊两项 = 两页");
    // 页名取 <title>（图册页面通常没有 h1）
    assert_eq!(book.chapters[0].title, "第一页 山川");
    assert_eq!(book.chapters[1].title, "第二页 星夜");
    // svg <image> 与 <img> 两页都只产出图片块
    assert_eq!(
        book.chapters[0].blocks,
        vec![EpubBlock::Image { src: "/OEBPS/images/page1.png".to_string(), alt: String::new() }]
    );
    assert_eq!(
        book.chapters[1].blocks,
        vec![EpubBlock::Image {
            src: "/OEBPS/images/page2.png".to_string(),
            alt: "第二页 星夜".to_string()
        }]
    );
    let png = read_epub_image(FIXED_LAYOUT_IMAGE.to_vec(), "/OEBPS/images/page1.png".to_string()).unwrap();
    assert!(png.starts_with(b"\x89PNG"));
}

#[test]
fn cover_href_prefers_cover_image_and_falls_back_to_none() {
    // EPUB2 <meta name="cover" content="cover-img"/> → manifest item
    let cover_path = concat!(env!("CARGO_MANIFEST_DIR"), "/../verification/fixtures/cover.epub");
    assert_eq!(
        epub_cover_href_from_path(cover_path.to_string()),
        Some("/OEBPS/images/cover.png".to_string())
    );
    let href = epub_cover_href_from_path(cover_path.to_string()).unwrap();
    let bytes = read_epub_image_from_path(cover_path.to_string(), href).unwrap();
    assert!(bytes.starts_with(b"\x89PNG"));

    // EPUB3 properties="cover-image"
    let image_path = concat!(env!("CARGO_MANIFEST_DIR"), "/../verification/fixtures/fixed-layout-image.epub");
    assert_eq!(
        epub_cover_href_from_path(image_path.to_string()),
        Some("/OEBPS/images/cover.png".to_string())
    );

    // 没有封面声明的书：书脊第一项是文字页 → None（不回退成插图）
    let sample_path = concat!(env!("CARGO_MANIFEST_DIR"), "/../verification/fixtures/sample.epub");
    assert_eq!(epub_cover_href_from_path(sample_path.to_string()), None);
    let fixed_path = concat!(env!("CARGO_MANIFEST_DIR"), "/../verification/fixtures/fixed-layout.epub");
    assert_eq!(epub_cover_href_from_path(fixed_path.to_string()), None);

    // 空路径 / 不存在 → None（封面是可选项，不让导入失败）
    assert_eq!(epub_cover_href_from_path(String::new()), None);
    assert_eq!(epub_cover_href_from_path("non-existent-path.epub".to_string()), None);
}

#[test]
fn rejects_empty_and_invalid_epub() {
    assert!(matches!(parse_epub(vec![]), Err(ParseError::Empty)));
    assert!(matches!(
        parse_epub(b"not an epub".to_vec()),
        Err(ParseError::InvalidEpub)
    ));
    assert!(matches!(
        parse_epub_from_path(String::new()),
        Err(ParseError::Empty)
    ));
    assert!(matches!(
        parse_epub_from_path("non-existent-path.epub".to_string()),
        Err(ParseError::InvalidEpub)
    ));
}

#[test]
fn parses_epub_from_file_path() {
    let path = concat!(env!("CARGO_MANIFEST_DIR"), "/../verification/fixtures/sample.epub");
    let book = parse_epub_from_path(path.to_string()).unwrap();
    assert_eq!(book.title, "素页样例 EPUB");
    assert_eq!(book.chapters.len(), 2);
    let src = book.chapters[0]
        .blocks
        .iter()
        .find_map(|b| match b {
            EpubBlock::Image { src, .. } => Some(src.clone()),
            _ => None,
        })
        .unwrap();
    let bytes = read_epub_image_from_path(path.to_string(), src).unwrap();
    assert!(bytes.starts_with(b"\x89PNG"));
}

#[test]
fn reads_image_head_from_path_capped_and_matches_full_bytes() {
    let path = concat!(env!("CARGO_MANIFEST_DIR"), "/../verification/fixtures/sample.epub");
    let book = parse_epub_from_path(path.to_string()).unwrap();
    let src = book.chapters[0]
        .blocks
        .iter()
        .find_map(|b| match b {
            EpubBlock::Image { src, .. } => Some(src.clone()),
            _ => None,
        })
        .unwrap();
    let full = read_epub_image_from_path(path.to_string(), src.clone()).unwrap();
    // 限长 256 字节：只拿前面一段，且与整图前缀逐字节一致
    let head = read_epub_image_head_from_path(path.to_string(), src.clone(), 256).unwrap();
    assert_eq!(head.len(), 256);
    assert_eq!(head, full[..256]);
    // PNG 签名 + IHDR 宽高（大端 u32）在头 24 字节内：BitmapFactory.inJustDecodeBounds 读这段就够
    assert!(head.starts_with(b"\x89PNG\r\n\x1a\n"));
    // 上限大于图片本身：拿完整字节
    let whole = read_epub_image_head_from_path(path.to_string(), src.clone(), 1_000_000).unwrap();
    assert_eq!(whole, full);
    // 资源不存在
    assert!(matches!(
        read_epub_image_head_from_path(path.to_string(), "/OEBPS/images/nope.png".to_string(), 256),
        Err(ParseError::ResourceNotFound)
    ));
    // 空路径
    assert!(matches!(
        read_epub_image_head_from_path(String::new(), src, 256),
        Err(ParseError::Empty)
    ));
}
