use encoding_rs::{GB18030, GBK};
use suye_core::{parse_txt, ParseError};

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
