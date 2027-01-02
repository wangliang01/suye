use std::hash::Hash;

use encoding_rs::{GB18030, GBK};
use suye_core::{parse_txt, parse_txt_chapter_from_path, parse_txt_index, parse_txt_index_from_path, ParseError};

const SAMPLE: &str = include_str!("../../verification/fixtures/sample.txt");

#[test]
fn parses_utf8_sample_into_three_chapters() {
    let chapters = parse_txt(SAMPLE.as_bytes().to_vec()).unwrap();
    assert_eq!(chapters.len(), 3);
    assert_eq!(chapters[0].title, "第一章 清晨");
    assert_eq!(chapters[1].title, "第二章 午后");
    assert_eq!(chapters[2].title, "第三章 夜晚");
    assert_eq!(chapters[0].paragraphs.len(), 8);
    assert!(chapters[0].paragraphs[0].text.starts_with("清晨的阳光照进窗台"));
    assert_eq!(chapters[1].paragraphs.len(), 5);
    assert_eq!(chapters[2].paragraphs.len(), 3);
    assert!(chapters[2].paragraphs[1].text.contains("不需要弹窗、广告和登录"));
}

#[test]
fn parses_gbk_encoded_txt() {
    let (bytes, _, _) = GBK.encode(SAMPLE);
    let chapters = parse_txt(bytes.into_owned()).unwrap();
    assert_eq!(chapters.len(), 3);
    assert_eq!(chapters[1].title, "第二章 午后");
    assert!(chapters[1].paragraphs[0].text.starts_with("午后的风"));
}

#[test]
fn parses_gb18030_encoded_txt() {
    let (bytes, _, _) = GB18030.encode(SAMPLE);
    let chapters = parse_txt(bytes.into_owned()).unwrap();
    assert_eq!(chapters.len(), 3);
    assert_eq!(chapters[2].title, "第三章 夜晚");
}

#[test]
fn txt_without_chapter_titles_becomes_single_chapter() {
    let chapters = parse_txt("你好，世界。\n这是第二段。".as_bytes().to_vec()).unwrap();
    assert_eq!(chapters.len(), 1);
    assert_eq!(chapters[0].title, "正文");
    assert_eq!(chapters[0].paragraphs.len(), 2);
}

#[test]
fn text_before_first_chapter_becomes_preface() {
    let chapters = parse_txt("序言部分。\n第一章 开始\n正文一。".as_bytes().to_vec()).unwrap();
    assert_eq!(chapters.len(), 2);
    assert_eq!(chapters[0].title, "前言");
    assert_eq!(chapters[0].paragraphs[0].text, "序言部分。");
    assert_eq!(chapters[1].title, "第一章 开始");
}

#[test]
fn empty_input_is_an_error() {
    assert!(matches!(parse_txt(vec![]), Err(ParseError::Empty)));
}

#[test]
fn hard_wrapped_txt_with_indent_markers_merges_continuation_lines() {
    let text = "第一回 开始\n\n　　滚滚长江东逝水，浪花淘尽\n英雄。是非成败转头空。\n\n　　话说天下大势，分久\n必合，合久必分。\n";
    let chapters = parse_txt(text.as_bytes().to_vec()).unwrap();
    assert_eq!(chapters.len(), 1);
    assert_eq!(chapters[0].paragraphs.len(), 2);
    assert_eq!(
        chapters[0].paragraphs[0].text,
        "滚滚长江东逝水，浪花淘尽英雄。是非成败转头空。"
    );
    assert_eq!(chapters[0].paragraphs[1].text, "话说天下大势，分久必合，合久必分。");
}

#[test]
fn a_few_indented_lines_in_plain_txt_do_not_trigger_merging() {
    let text = "　　一\n　　二\n三\n四\n五\n六\n七\n八\n九\n十\n十一\n";
    let chapters = parse_txt(text.as_bytes().to_vec()).unwrap();
    assert_eq!(chapters[0].paragraphs.len(), 11);
}

#[test]
fn hard_wrapped_txt_without_indent_markers_merges_by_blank_lines() {
    let text = "第一回 开始\n\n\
汧國夫人李娃，長安之倡女也。節行瑰奇，有足稱者。故監察御史向行簡\n\
為傳述。天寶中，有常州刺史滎陽公者，略其名氏，不書，時望甚崇，家徒\n\
甚慇。\n\
\n\
另一段第一行很長很長很長很長很長很長很長很長很長很長很長很長很長很長\n\
結束了。\n";
    let chapters = parse_txt(text.as_bytes().to_vec()).unwrap();
    assert_eq!(chapters.len(), 1);
    assert_eq!(chapters[0].paragraphs.len(), 2);
    assert_eq!(
        chapters[0].paragraphs[0].text,
        "汧國夫人李娃，長安之倡女也。節行瑰奇，有足稱者。故監察御史向行簡為傳述。天寶中，有常州刺史滎陽公者，略其名氏，不書，時望甚崇，家徒甚慇。"
    );
    assert!(chapters[0].paragraphs[1].text.ends_with("結束了。"));
}

/// 懒解析与全量解析逐章相等（标题、正文字符数、段落文本全部一致）。
fn assert_lazy_matches_full(bytes: Vec<u8>) {
    let full = parse_txt(bytes.clone()).unwrap();
    let index = parse_txt_index(bytes.clone()).unwrap();
    assert_eq!(index.chapters.len(), full.len());
    for (i, ch) in full.iter().enumerate() {
        let c = &index.chapters[i];
        assert_eq!(c.title, ch.title, "chapter {i} title");
        let expected_chars: i32 = ch.paragraphs.iter().map(|p| p.text.encode_utf16().count() as i32).sum();
        assert_eq!(c.char_count, expected_chars, "chapter {i} char_count");
    }
    // 真实懒路径（生产用）：落盘后走路径 API（与索引同源的规范化文本，含 Gutenberg 剥离）。
    let mut hasher = std::collections::hash_map::DefaultHasher::new();
    bytes.hash(&mut hasher);
    let path = std::env::temp_dir().join(format!("suye-lazy-match-{:x}.txt", std::hash::Hasher::finish(&hasher)));
    std::fs::write(&path, &bytes).unwrap();
    let p = path.to_string_lossy().into_owned();
    let path_index = parse_txt_index_from_path(p.clone()).unwrap();
    assert_eq!(path_index.chapters.len(), full.len());
    for (i, ch) in full.iter().enumerate() {
        let lazy = parse_txt_chapter_from_path(p.clone(), i as u32).unwrap();
        assert_eq!(lazy, *ch, "chapter {i} content (path)");
    }
    let _ = std::fs::remove_file(&path);
}

#[test]
fn lazy_index_matches_full_parse_on_sample_and_edge_cases() {
    assert_lazy_matches_full(SAMPLE.as_bytes().to_vec());
    assert_lazy_matches_full(GBK.encode(SAMPLE).0.into_owned());
    assert_lazy_matches_full(GB18030.encode(SAMPLE).0.into_owned());
    assert_lazy_matches_full(
        "第一回 开始\n\n　　滚滚长江东逝水，浪花淘尽\n英雄。是非成败转头空。\n\n　　话说天下大势，分久\n必合，合久必分。\n"
            .as_bytes().to_vec(),
    );
    assert_lazy_matches_full("序言部分。\n第一章 开始\n正文一。\n第二章 继续\n正文二。\n".as_bytes().to_vec());
    assert_lazy_matches_full("没有章节标题的一行。\r\n第二行。\r\n".as_bytes().to_vec());
}

#[test]
fn special_chapter_titles_split_chapters() {
    // T31：「楔子 / 序 / 后记 / 尾声」这类独立标题词（整行 ≤ 20 字）单独成章。
    let text = "楔子\n很久以前。\n\n第一章 开始\n正文一。\n\n序\n作者的话。\n\n后记\n写完了。\n\n尾声\n结束。\n\n番外 一\n补记。\n";
    let chapters = parse_txt(text.as_bytes().to_vec()).unwrap();
    let titles: Vec<&str> = chapters.iter().map(|c| c.title.as_str()).collect();
    assert_eq!(titles, vec!["楔子", "第一章 开始", "序", "后记", "尾声", "番外 一"]);
    assert_eq!(chapters[0].paragraphs[0].text, "很久以前。");
    assert_eq!(chapters[1].paragraphs[0].text, "正文一。");
    assert_eq!(chapters[2].paragraphs[0].text, "作者的话。");
    assert_lazy_matches_full(text.as_bytes().to_vec());
}

#[test]
fn gutenberg_license_header_and_footer_are_stripped() {
    let text = "The Project Gutenberg eBook of 测试\n\nTitle: 测试\n\n\
*** START OF THE PROJECT GUTENBERG EBOOK 测试 ***\n\n\
第一章 开始\n正文第一段。\n\n正文第二段。\n\n\
*** END OF THE PROJECT GUTENBERG EBOOK 测试 ***\n\n\
Updated editions will replace the previous one.\n";
    let chapters = parse_txt(text.as_bytes().to_vec()).unwrap();
    assert_eq!(chapters.len(), 1);
    assert_eq!(chapters[0].title, "第一章 开始");
    assert_eq!(chapters[0].paragraphs.len(), 2);
    assert_eq!(chapters[0].paragraphs[0].text, "正文第一段。");
    assert_eq!(chapters[0].paragraphs[1].text, "正文第二段。");
    assert_lazy_matches_full(text.as_bytes().to_vec());
}

fn sentence_stream() -> String {
    // 每句 33 字（32 字 + 句号），8 句共 264 字：按 120 字目标推断成 2 段，每段 4 句 132 字。
    let base = "天地玄黃宇宙洪荒日月盈昃辰宿列張寒來暑往秋收冬藏閏餘成歲律呂調陽";
    let sentence = format!("{base}。");
    (0..8).map(|_| sentence.clone()).collect()
}

fn hard_wrap_chars(text: &str, width: usize) -> String {
    let chars: Vec<char> = text.chars().collect();
    chars
        .chunks(width)
        .map(|c| c.iter().collect::<String>())
        .collect::<Vec<_>>()
        .join("\n")
}

#[test]
fn blankless_hard_wrapped_text_infers_paragraphs_by_sentence_end() {
    // T31：《李娃传》这类没有缩进标记、正文也没有空行的硬换行文本 → 按句末标点拆句，再并成约 120 字一段。
    let stream = sentence_stream();
    let text = hard_wrap_chars(&stream, 15);
    let chapters = parse_txt(text.as_bytes().to_vec()).unwrap();
    assert_eq!(chapters.len(), 1);
    assert_eq!(chapters[0].title, "正文");
    let paragraphs: Vec<&str> = chapters[0].paragraphs.iter().map(|p| p.text.as_str()).collect();
    assert_eq!(paragraphs.len(), 2, "paragraphs: {paragraphs:?}");
    assert_eq!(paragraphs.concat(), stream, "只改段落边界，不增删字符");
    assert!(paragraphs.iter().all(|p| p.ends_with('。')));
    assert_eq!(paragraphs[0].chars().count(), 132);
    assert_eq!(paragraphs[1].chars().count(), 132);
    assert_lazy_matches_full(text.into_bytes());
}

#[test]
fn blankless_hard_wrapped_text_with_blank_lines_still_splits_by_blank_line() {
    // 有空行可当段落分隔时不走句末推断。
    let a = "天地玄黃宇宙洪荒日月盈昃辰宿列張寒來暑往秋收冬藏\n閏餘成歲律呂調陽。";
    let b = "雲騰致雨露結為霜金生麗水玉出崑岡劍號巨闕珠稱夜光\n果珍李柰菜重芥薑。";
    let text = format!("{a}\n\n{b}\n");
    let chapters = parse_txt(text.into_bytes()).unwrap();
    assert_eq!(chapters.len(), 1);
    assert_eq!(chapters[0].paragraphs.len(), 2);
    assert!(chapters[0].paragraphs[0].text.ends_with("律呂調陽。"));
    assert!(chapters[0].paragraphs[1].text.starts_with("雲騰致雨"));
}

#[test]
fn lazy_index_errors_on_empty() {
    assert!(matches!(parse_txt_index(vec![]), Err(ParseError::Empty)));
}

#[test]
fn lazy_path_index_and_chapter_read() {
    let path = std::env::temp_dir().join("suye-lazy-test.txt");
    let p = path.to_string_lossy().into_owned();
    // GBK 硬换行样本：路径版必须与全量 parse_txt 逐章逐段相等（覆盖编码识别与版面模式）
    let gbk = GBK.encode(SAMPLE).0.into_owned();
    std::fs::write(&path, &gbk).unwrap();
    let full = parse_txt(gbk).unwrap();
    let index = parse_txt_index_from_path(p.clone()).unwrap();
    assert_eq!(index.chapters.len(), full.len());
    for (i, f) in full.iter().enumerate() {
        let c = parse_txt_chapter_from_path(p.clone(), i as u32).unwrap();
        assert_eq!(c, *f, "chapter {i}");
    }
    // 越界章号
    assert!(matches!(parse_txt_chapter_from_path(p.clone(), 99), Err(ParseError::Empty)));
    // 源文件被改写（大小变化）后索引重建
    std::fs::write(&path, "第一章 新\n新的正文。\n").unwrap();
    let index2 = parse_txt_index_from_path(p.clone()).unwrap();
    assert_eq!(index2.chapters.len(), 1);
    assert_eq!(index2.chapters[0].title, "第一章 新");
    assert_eq!(parse_txt_chapter_from_path(p.clone(), 0).unwrap().paragraphs[0].text, "新的正文。");
    let _ = std::fs::remove_file(&path);
}
