uniffi::setup_scaffolding!();

use std::sync::Mutex;

mod epub;

pub use epub::{
    epub_cover_href_from_path, parse_epub, parse_epub_from_path, read_epub_image, read_epub_image_from_path,
    read_epub_image_head_from_path, EpubBlock, EpubBook, EpubChapter, InlineRun,
};

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct Paragraph {
    pub text: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct Chapter {
    pub title: String,
    pub paragraphs: Vec<Paragraph>,
}

/// TXT 章节索引（T28 懒解析）：只记章节位置与正文字符数，不产出段落文本。
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct TxtChapterIndex {
    pub title: String,
    /// 本章正文字符数（段落文本长度之和，与分页 startOffset 同口径）。
    pub char_count: i32,
    /// 本章在规范化文本里的字节范围（半开区间）。
    pub start: u64,
    pub end: u64,
}

/// TXT 全书索引：章节标题、正文字符数、字节范围。不含正文，跨 FFI 只有几 KB。
#[derive(Debug, PartialEq, uniffi::Record)]
pub struct TxtIndex {
    pub chapters: Vec<TxtChapterIndex>,
}

#[derive(Debug, PartialEq, uniffi::Error)]
pub enum ParseError {
    Empty,
    InvalidEpub,
    ResourceNotFound,
    Io,
}

impl std::fmt::Display for ParseError {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        match self {
            ParseError::Empty => write!(f, "input is empty"),
            ParseError::InvalidEpub => write!(f, "invalid or unreadable EPUB"),
            ParseError::ResourceNotFound => write!(f, "EPUB resource not found"),
            ParseError::Io => write!(f, "file could not be read"),
        }
    }
}

impl std::error::Error for ParseError {}

/// 解析 TXT 字节流：编码识别（UTF-8/UTF-16 BOM/GBK/GB18030 等）→ 章节切分 → 段落。
/// 章节标题匹配行首「第<数字>章/回/节/卷」；首个标题前的内容归入「前言」；
/// 没有任何章节标题时整本作为「正文」一章。
///
/// 段落：多数 TXT 一行就是一段。有些公版书 TXT（如 Project Gutenberg）按固定宽度硬换行，
/// 大量「上一行话没说完」的续行（不缩进、紧跟在不以句末标点结尾的长行之后）据此识别；
/// 有缩进标记（全角空格「　　」/两个以上半角空格/制表符，至少 2 行）时按缩进分段：
/// 缩进行或空行后的行另起一段；没有缩进标记时按空行分段。其余行并回上一段（中英文之间补一个空格）。
#[uniffi::export]
pub fn parse_txt(bytes: Vec<u8>) -> Result<Vec<Chapter>, ParseError> {
    let (normalized, layout, chapters) = scan_txt(&bytes)?;
    Ok(chapters
        .iter()
        .map(|c| parse_chapter_text(&normalized, layout, c))
        .collect())
}

/// 只建索引（内存字节）：解码 + 规范化换行 + 章节扫描，不产出段落文本。
#[uniffi::export]
pub fn parse_txt_index(bytes: Vec<u8>) -> Result<TxtIndex, ParseError> {
    let (_normalized, _layout, chapters) = scan_txt(&bytes)?;
    Ok(TxtIndex { chapters })
}

/// 基于文件路径建索引（T28）：只读一次源文件，解码与扫描结果留在进程内缓存里，
/// 之后 `parse_txt_chapter_from_path` 按章切片解析、不再读盘。源文件变了（路径/大小/修改时间任一不同）会重建。
#[uniffi::export]
pub fn parse_txt_index_from_path(path: String) -> Result<TxtIndex, ParseError> {
    let mut guard = TXT_CACHE.lock().map_err(|_| ParseError::Io)?;
    let cache = load_txt_cache(&path, &mut guard)?;
    Ok(TxtIndex {
        chapters: cache.chapters.clone(),
    })
}

/// 解析索引里的第 `index` 章（0 起）：缓存命中时只在规范化文本上切片，不读盘、不重新扫描全书。
#[uniffi::export]
pub fn parse_txt_chapter_from_path(path: String, index: u32) -> Result<Chapter, ParseError> {
    let mut guard = TXT_CACHE.lock().map_err(|_| ParseError::Io)?;
    let cache = load_txt_cache(&path, &mut guard)?;
    let chapter = cache
        .chapters
        .get(index as usize)
        .ok_or(ParseError::Empty)?;
    Ok(parse_chapter_text(&cache.normalized, cache.layout, chapter))
}

/// 解析内存里的规范化文本与章节范围（测试与旧调用方用；每次调用都会重新判断版面模式）。
#[uniffi::export]
pub fn parse_txt_chapter(
    normalized: String,
    title: String,
    start: u64,
    end: u64,
) -> Result<Chapter, ParseError> {
    let layout = detect_layout(&normalized);
    let chapter = TxtChapterIndex {
        title,
        char_count: 0,
        start,
        end,
    };
    let chapter = parse_chapter_text(&normalized, layout, &chapter);
    if chapter.paragraphs.is_empty() && chapter.title.is_empty() {
        return Err(ParseError::Empty);
    }
    Ok(chapter)
}

/// 进程内 TXT 解析缓存：最近一次建索引的文件（规范化全文 + 版面模式 + 章节索引）。
/// 只留一本，避免同时打开多本大书时内存累积；文件变化由 (路径, 大小, 修改时间) 识别。
struct TxtCache {
    path: String,
    len: u64,
    mtime: u64,
    normalized: String,
    layout: TxtLayout,
    chapters: Vec<TxtChapterIndex>,
}

static TXT_CACHE: Mutex<Option<TxtCache>> = Mutex::new(None);

fn load_txt_cache<'a>(
    path: &str,
    slot: &'a mut Option<TxtCache>,
) -> Result<&'a TxtCache, ParseError> {
    let meta = std::fs::metadata(path).map_err(|_| ParseError::Io)?;
    let len = meta.len();
    let mtime = meta
        .modified()
        .ok()
        .and_then(|t| t.duration_since(std::time::UNIX_EPOCH).ok())
        .map(|d| d.as_secs())
        .unwrap_or(0);
    let hit = matches!(slot.as_ref(), Some(c) if c.path == path && c.len == len && c.mtime == mtime);
    if !hit {
        let bytes = std::fs::read(path).map_err(|_| ParseError::Io)?;
        let (normalized, layout, chapters) = scan_txt(&bytes)?;
        *slot = Some(TxtCache {
            path: path.to_string(),
            len,
            mtime,
            normalized,
            layout,
            chapters,
        });
    }
    Ok(slot.as_ref().expect("cache filled above"))
}

struct OpenChapter {
    title: String,
    start: usize,
    has_content: bool,
    chars: i64,
    last_char: Option<char>,
}

/// 解码 → 规范化换行 → 版面模式 → 章节字节范围与正文字符数（UTF-16 码元数，与 Kotlin 分页 startOffset 同口径）。
fn scan_txt(bytes: &[u8]) -> Result<(String, TxtLayout, Vec<TxtChapterIndex>), ParseError> {
    if bytes.is_empty() {
        return Err(ParseError::Empty);
    }
    let text = decode_text(bytes);
    let normalized = text.replace("\r\n", "\n").replace('\r', "\n");
    let normalized = strip_gutenberg_boilerplate(normalized);
    let layout = detect_layout(&normalized);

    let mut chapters: Vec<TxtChapterIndex> = Vec::new();
    let mut open: Option<OpenChapter> = None;
    let mut preface: Option<OpenChapter> = None;
    let mut preface_end = 0usize;
    let mut prev_blank = true;
    let mut offset = 0usize;

    for line in normalized.split('\n') {
        let line_start = offset;
        offset += line.len() + 1;
        let trimmed = line.trim();
        if trimmed.is_empty() {
            prev_blank = true;
            continue;
        }
        let starts_new = match layout {
            TxtLayout::LinePerParagraph => true,
            TxtLayout::HardWrapIndent => is_indented(line) || prev_blank,
            TxtLayout::HardWrapBlank => prev_blank,
        };
        prev_blank = false;
        if is_chapter_title(trimmed) {
            if let Some(cur) = open.take() {
                chapters.push(TxtChapterIndex {
                    title: cur.title,
                    char_count: cur.chars as i32,
                    start: cur.start as u64,
                    end: line_start as u64,
                });
            } else if let Some(pre) = preface.take() {
                chapters.push(TxtChapterIndex {
                    title: "前言".to_string(),
                    char_count: pre.chars as i32,
                    start: pre.start as u64,
                    end: preface_end as u64,
                });
            }
            open = Some(OpenChapter {
                title: trimmed.to_string(),
                start: line_start,
                has_content: false,
                chars: 0,
                last_char: None,
            });
            continue;
        }
        let target = match open.as_mut() {
            Some(t) => t,
            None => preface.get_or_insert_with(|| OpenChapter {
                title: String::new(),
                start: line_start,
                has_content: false,
                chars: 0,
                last_char: None,
            }),
        };
        let tlen = trimmed.encode_utf16().count() as i64;
        let new_para = starts_new || !target.has_content;
        let needs_space = !new_para
            && target.last_char.is_some_and(|c| c.is_ascii_alphanumeric())
            && trimmed.chars().next().is_some_and(|c| c.is_ascii_alphanumeric());
        target.chars += tlen + if needs_space { 1 } else { 0 };
        target.has_content = true;
        target.last_char = trimmed.chars().last();
        if open.is_none() {
            preface_end = line_start + line.len();
        }
    }
    if let Some(cur) = open.take() {
        chapters.push(TxtChapterIndex {
            title: cur.title,
            char_count: cur.chars as i32,
            start: cur.start as u64,
            end: normalized.len() as u64,
        });
    } else if let Some(pre) = preface.take() {
        chapters.push(TxtChapterIndex {
            title: "正文".to_string(),
            char_count: pre.chars as i32,
            start: pre.start as u64,
            end: preface_end as u64,
        });
    }
    if chapters.is_empty() {
        return Err(ParseError::Empty);
    }
    Ok((normalized, layout, chapters))
}

/// 解析一章：与旧 `parse_txt` 的单章循环完全相同的段落规则；唯一例外是 HardWrapBlank 下
/// 正文行之间完全没有空行（如 Gutenberg《李娃传》）时按句末标点推断段落（T31）。
fn parse_chapter_text(normalized: &str, layout: TxtLayout, chapter: &TxtChapterIndex) -> Chapter {
    let s = usize::try_from(chapter.start).unwrap_or(usize::MAX).min(normalized.len());
    let e = usize::try_from(chapter.end).unwrap_or(usize::MAX).min(normalized.len());
    if s >= e || !normalized.is_char_boundary(s) || !normalized.is_char_boundary(e) {
        return Chapter {
            title: chapter.title.clone(),
            paragraphs: Vec::new(),
        };
    }
    let slice = &normalized[s..e];
    if layout == TxtLayout::HardWrapBlank {
        // 正文行之间没有空行可当段落分隔（标题行后的空行不算），退回按句末标点推断段落。
        let mut stream = String::new();
        let mut saw_blank_between_content = false;
        let mut prev_content = false;
        let mut blank_after_content = false;
        for line in slice.split('\n') {
            let trimmed = line.trim();
            if trimmed.is_empty() {
                if prev_content {
                    blank_after_content = true;
                }
                continue;
            }
            if is_chapter_title(trimmed) {
                continue;
            }
            if blank_after_content {
                saw_blank_between_content = true;
            }
            prev_content = true;
            blank_after_content = false;
            if stream.is_empty() {
                stream.push_str(trimmed);
            } else {
                append_continuation(&mut stream, trimmed);
            }
        }
        if !saw_blank_between_content {
            let paragraphs = sentence_paragraphs(&stream)
                .into_iter()
                .map(|text| Paragraph { text })
                .collect();
            return Chapter {
                title: chapter.title.clone(),
                paragraphs,
            };
        }
    }
    let mut paragraphs: Vec<Paragraph> = Vec::new();
    let mut prev_blank = true;
    {
        for line in slice.split('\n') {
            let trimmed = line.trim();
            if trimmed.is_empty() {
                prev_blank = true;
                continue;
            }
            let starts_new_paragraph = match layout {
                TxtLayout::LinePerParagraph => true,
                TxtLayout::HardWrapIndent => is_indented(line) || prev_blank,
                TxtLayout::HardWrapBlank => prev_blank,
            };
            prev_blank = false;
            if is_chapter_title(trimmed) {
                continue;
            }
            if starts_new_paragraph || paragraphs.is_empty() {
                paragraphs.push(Paragraph {
                    text: trimmed.to_string(),
                });
            } else if let Some(last) = paragraphs.last_mut() {
                append_continuation(&mut last.text, trimmed);
            }
        }
    }
    Chapter {
        title: chapter.title.clone(),
        paragraphs,
    }
}

fn decode_text(bytes: &[u8]) -> String {
    if let Some(rest) = bytes.strip_prefix(&[0xEF, 0xBB, 0xBF]) {
        return String::from_utf8_lossy(rest).into_owned();
    }
    if let Some(rest) = bytes.strip_prefix(&[0xFF, 0xFE]) {
        let (s, _, _) = encoding_rs::UTF_16LE.decode(rest);
        return s.into_owned();
    }
    if let Some(rest) = bytes.strip_prefix(&[0xFE, 0xFF]) {
        let (s, _, _) = encoding_rs::UTF_16BE.decode(rest);
        return s.into_owned();
    }
    if let Ok(s) = std::str::from_utf8(bytes) {
        return s.to_string();
    }
    let mut detector = chardetng::EncodingDetector::new(chardetng::Iso2022JpDetection::Deny);
    detector.feed(bytes, true);
    let encoding = detector.guess(None, chardetng::Utf8Detection::Allow);
    let (s, _, _) = encoding.decode(bytes);
    s.into_owned()
}

/// 把续行并回上一段：中英文交界（两边都是 ASCII 字母数字）补一个空格，其余直接相接。
fn append_continuation(last: &mut String, trimmed: &str) {
    let needs_space = last.chars().last().is_some_and(|c| c.is_ascii_alphanumeric())
        && trimmed.chars().next().is_some_and(|c| c.is_ascii_alphanumeric());
    if needs_space {
        last.push(' ');
    }
    last.push_str(trimmed);
}

/// 剥掉 Project Gutenberg 的许可头尾（T31）：`*** START OF ... GUTENBERG EBOOK ... ***` 那一行之后
/// 到 `*** END OF ... GUTENBERG EBOOK ... ***` 那一行之前才是正文。没找到 START 行时原样返回。
fn strip_gutenberg_boilerplate(normalized: String) -> String {
    fn is_marker(upper: &str, kind: &str) -> bool {
        upper.contains(&format!("*** START OF THE PROJECT GUTENBERG {kind}"))
            || upper.contains(&format!("*** START OF THIS PROJECT GUTENBERG {kind}"))
            || upper.contains(&format!("***START OF THE PROJECT GUTENBERG {kind}"))
            || upper.contains(&format!("***START OF THIS PROJECT GUTENBERG {kind}"))
    }
    let mut start_byte = None;
    let mut end_byte = normalized.len();
    let mut offset = 0usize;
    for line in normalized.split('\n') {
        let line_start = offset;
        let line_end = line_start + line.len();
        offset = line_end + 1;
        let upper = line.to_ascii_uppercase();
        match start_byte {
            None => {
                if is_marker(&upper, "EBOOK") {
                    start_byte = Some((line_end + 1).min(normalized.len()));
                }
            }
            Some(_) => {
                let end_marker = upper.replace("*** END OF", "*** START OF")
                    .replace("***END OF", "***START OF");
                if end_marker != upper && is_marker(&end_marker, "EBOOK") {
                    end_byte = line_start;
                    break;
                }
            }
        }
    }
    match start_byte {
        Some(start) if start <= end_byte => normalized[start..end_byte].to_string(),
        _ => normalized,
    }
}

/// 正文行之间是否出现过空行分段（标题行前后的空行由调用方先剔除或跳过）。
fn has_blank_paragraph_breaks(text: &str) -> bool {
    let mut prev_content = false;
    let mut blank_after_content = false;
    for line in text.lines() {
        if line.trim().is_empty() {
            if prev_content {
                blank_after_content = true;
            }
            continue;
        }
        if blank_after_content {
            return true;
        }
        prev_content = true;
        blank_after_content = false;
    }
    false
}

/// 把硬换行的若干行直接拼成一条正文流（与逐段合并用同一套中英文补空格规则）。
fn join_hard_wrapped_lines<'a>(lines: impl Iterator<Item = &'a str>) -> String {
    let mut stream = String::new();
    for line in lines {
        let trimmed = line.trim();
        if trimmed.is_empty() {
            continue;
        }
        if stream.is_empty() {
            stream.push_str(trimmed);
        } else {
            append_continuation(&mut stream, trimmed);
        }
    }
    stream
}

/// 按句末标点推断段落时，相邻句子合并到的目标段长（约 5–6 行正文）。
const SENTENCE_PARAGRAPH_TARGET_CHARS: usize = 120;

/// 句末标点（句号/感叹/问号/省略号/英文句点；兼容区的「﹖」「﹗」「．」「｡」同义，公版书里常见）。
fn is_sentence_end(c: char) -> bool {
    matches!(c, '。' | '！' | '？' | '!' | '?' | '…' | '.' | '．' | '﹖' | '﹗' | '｡')
}

/// 句末标点后紧跟的闭合引号 / 括号仍属于这一句（`。”`、`！」`、`.)`）。
fn is_sentence_tail(c: char) -> bool {
    matches!(
        c,
        '。' | '！' | '？' | '!' | '?' | '…' | '.' | '．' | '﹖' | '﹗' | '”' | '’' | '」' | '』' | '"'
            | '\'' | '）' | ')'
    )
}

/// 硬换行且全文没有段落边界（无缩进、正文无空行）时，按句末标点拆句，再把相邻句子并到约
/// [SENTENCE_PARAGRAPH_TARGET_CHARS] 字一段（T31，《李娃传》这类 Gutenberg 古典文本）。
/// 只改段落边界，不增删任何字符：各段首尾相接 == 原文拼接流。
fn sentence_paragraphs(text: &str) -> Vec<String> {
    let mut out: Vec<String> = Vec::new();
    let mut cur = String::new();
    let mut cur_chars = 0usize;
    let push = |sentence: &str, cur: &mut String, cur_chars: &mut usize, out: &mut Vec<String>| {
        if sentence.is_empty() {
            return;
        }
        cur.push_str(sentence);
        *cur_chars += sentence.chars().count();
        if *cur_chars >= SENTENCE_PARAGRAPH_TARGET_CHARS {
            out.push(std::mem::take(cur));
            *cur_chars = 0;
        }
    };
    let chars: Vec<(usize, char)> = text.char_indices().collect();
    let mut start = 0usize;
    let mut i = 0usize;
    while i < chars.len() {
        let is_end = is_sentence_end(chars[i].1)
            // 小数 / 版本号里的点（3.5）不算句末
            && !(chars[i].1 == '.'
                && i + 1 < chars.len()
                && chars[i + 1].1.is_ascii_digit());
        if is_end {
            let mut j = i + 1;
            while j < chars.len() && is_sentence_tail(chars[j].1) {
                j += 1;
            }
            let end = if j < chars.len() { chars[j].0 } else { text.len() };
            push(&text[start..end], &mut cur, &mut cur_chars, &mut out);
            start = end;
            i = j;
        } else {
            i += 1;
        }
    }
    if start < text.len() {
        push(&text[start..], &mut cur, &mut cur_chars, &mut out);
    }
    if !cur.is_empty() {
        out.push(cur);
    }
    out
}

#[derive(Clone, Copy, PartialEq, Debug)]
pub(crate) enum TxtLayout {
    /// 一行一段（多数 TXT）。
    LinePerParagraph,
    /// 硬换行 + 段首缩进标记：缩进行或空行后的行另起一段。
    HardWrapIndent,
    /// 硬换行、没有缩进标记：空行分段。
    HardWrapBlank,
}

/// 硬换行文本 → 合并续行后的段落列表；不是硬换行文本时返回 None（调用方按原样处理）。
/// EPUB 解析复用它：有些公版 EPUB（如 Project Gutenberg）把整章硬换行塞进一个 `<p>` 里。
pub(crate) fn hard_wrapped_paragraphs(text: &str) -> Option<Vec<String>> {
    let layout = detect_layout(text);
    if layout == TxtLayout::LinePerParagraph {
        return None;
    }
    if layout == TxtLayout::HardWrapBlank && !has_blank_paragraph_breaks(text) {
        let stream = join_hard_wrapped_lines(text.lines());
        let out = sentence_paragraphs(&stream);
        return if out.is_empty() { None } else { Some(out) };
    }
    let mut out: Vec<String> = Vec::new();
    let mut prev_blank = true;
    for line in text.lines() {
        let trimmed = line.trim();
        if trimmed.is_empty() {
            prev_blank = true;
            continue;
        }
        let starts_new = match layout {
            TxtLayout::LinePerParagraph => true,
            TxtLayout::HardWrapIndent => is_indented(line) || prev_blank,
            TxtLayout::HardWrapBlank => prev_blank,
        };
        prev_blank = false;
        if starts_new || out.is_empty() {
            out.push(trimmed.to_string());
        } else if let Some(last) = out.last_mut() {
            append_continuation(last, trimmed);
        }
    }
    if out.is_empty() {
        None
    } else {
        Some(out)
    }
}

/// 行首是否带缩进标记（全角空格、两个以上半角空格或制表符）。
fn is_indented(line: &str) -> bool {
    line.starts_with('\u{3000}') || line.starts_with("  ") || line.starts_with('\t')
}

/// 行尾是否为句末标点（硬换行文本里，话没说完的行不会以这些字符结尾）。
fn is_terminal_punctuation(c: char) -> bool {
    matches!(
        c,
        '。' | '！' | '？' | '!' | '?' | '…' | '”' | '’' | '」' | '』' | '"' | '\'' | '）' | ')'
            | '．' | '.' | '：' | ':' | '；' | ';'
    )
}

/// 判断 TXT 的换行布局。硬换行文本的特征：大量非缩进行紧跟在「不以句末标点结尾的长行（≥8 字）」
/// 之后，是上一行的续行。续行占非空行 ≥30%（且至少 4 行）即判为硬换行；
/// 常见公版书实测 69%–95%，一行一段的 TXT 为 0%–1%。
pub(crate) fn detect_layout(text: &str) -> TxtLayout {
    let mut non_empty = 0usize;
    let mut indented = 0usize;
    let mut continuation = 0usize;
    let mut prev_non_blank = false;
    let mut prev_terminal = true;
    let mut prev_len = 0usize;
    for line in text.lines() {
        let trimmed = line.trim();
        if trimmed.is_empty() {
            prev_non_blank = false;
            continue;
        }
        non_empty += 1;
        let ind = is_indented(line);
        if ind {
            indented += 1;
        }
        if prev_non_blank && !prev_terminal && !ind && prev_len >= 8 {
            continuation += 1;
        }
        prev_non_blank = true;
        prev_terminal = trimmed.chars().last().is_some_and(is_terminal_punctuation);
        prev_len = trimmed.chars().count();
    }
    if non_empty >= 4 && continuation * 10 >= non_empty * 3 {
        if indented >= 2 {
            TxtLayout::HardWrapIndent
        } else {
            TxtLayout::HardWrapBlank
        }
    } else {
        TxtLayout::LinePerParagraph
    }
}

/// 非「第 X 章」形式的独立标题词（T31）：整行就是这个词，或词后跟空白 / 分隔符再接副标题。
const SPECIAL_CHAPTER_TITLES: [&str; 14] = [
    "楔子", "序", "序言", "自序", "序章", "引子", "引言", "前言", "后记", "尾声", "跋", "番外", "番外篇", "附录",
];

fn is_chapter_title(line: &str) -> bool {
    if line.chars().count() > 40 {
        return false;
    }
    is_numbered_chapter_title(line) || is_special_chapter_title(line)
}

/// 独立标题词（T31）：整行 ≤ 20 字、不以句末标点收尾；「序言部分。」这类正文句子不算。
fn is_special_chapter_title(line: &str) -> bool {
    let count = line.chars().count();
    if count == 0 || count > 20 {
        return false;
    }
    if line
        .chars()
        .last()
        .is_some_and(|c| matches!(c, '。' | '！' | '？' | '!' | '?' | '.' | '，' | ',' | '；' | ';' | '：' | ':'))
    {
        return false;
    }
    for kw in SPECIAL_CHAPTER_TITLES {
        if let Some(rest) = line.strip_prefix(kw) {
            if rest.is_empty() {
                return true;
            }
            if let Some(first) = rest.chars().next() {
                if first.is_whitespace() || matches!(first, '：' | ':' | '、' | '．' | '.' | '-' | '—' | '·' | '•') {
                    return true;
                }
            }
        }
    }
    false
}

fn is_numbered_chapter_title(line: &str) -> bool {
    let mut chars = line.chars();
    if chars.next() != Some('第') {
        return false;
    }
    let mut count = 0;
    for c in chars {
        count += 1;
        if matches!(c, '章' | '回' | '节' | '卷') {
            return count >= 2;
        }
        let numeric = c.is_ascii_digit()
            || matches!(
                c,
                '零' | '一' | '二' | '三' | '四' | '五' | '六' | '七' | '八' | '九' | '十' | '百' | '千'
                    | '万' | '两' | '〇'
            );
        if !numeric || count > 10 {
            return false;
        }
    }
    false
}
