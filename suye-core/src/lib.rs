uniffi::setup_scaffolding!();

mod epub;

pub use epub::{
    parse_epub, parse_epub_from_path, read_epub_image, read_epub_image_from_path, EpubBlock,
    EpubBook, EpubChapter, InlineRun,
};

#[derive(Debug, uniffi::Record)]
pub struct Paragraph {
    pub text: String,
}

#[derive(Debug, uniffi::Record)]
pub struct Chapter {
    pub title: String,
    pub paragraphs: Vec<Paragraph>,
}

#[derive(Debug, PartialEq, uniffi::Error)]
pub enum ParseError {
    Empty,
    InvalidEpub,
    UnsupportedFixedLayout,
    ResourceNotFound,
}

impl std::fmt::Display for ParseError {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        match self {
            ParseError::Empty => write!(f, "input is empty"),
            ParseError::InvalidEpub => write!(f, "invalid or unreadable EPUB"),
            ParseError::UnsupportedFixedLayout => write!(f, "fixed-layout EPUB is not supported"),
            ParseError::ResourceNotFound => write!(f, "EPUB resource not found"),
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
    if bytes.is_empty() {
        return Err(ParseError::Empty);
    }
    let text = decode_text(&bytes);
    let normalized = text.replace("\r\n", "\n").replace('\r', "\n");
    let layout = detect_layout(&normalized);

    let mut chapters: Vec<Chapter> = Vec::new();
    let mut current_title: Option<String> = None;
    let mut current_paragraphs: Vec<Paragraph> = Vec::new();
    let mut preface: Vec<Paragraph> = Vec::new();
    let mut prev_blank = true;

    for line in normalized.split('\n') {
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
            if let Some(title) = current_title.take() {
                chapters.push(Chapter {
                    title,
                    paragraphs: std::mem::take(&mut current_paragraphs),
                });
            } else if !preface.is_empty() {
                chapters.push(Chapter {
                    title: "前言".to_string(),
                    paragraphs: std::mem::take(&mut preface),
                });
            }
            current_title = Some(trimmed.to_string());
            continue;
        }
        let paragraphs = if current_title.is_some() {
            &mut current_paragraphs
        } else {
            &mut preface
        };
        if starts_new_paragraph || paragraphs.is_empty() {
            paragraphs.push(Paragraph {
                text: trimmed.to_string(),
            });
        } else if let Some(last) = paragraphs.last_mut() {
            append_continuation(&mut last.text, trimmed);
        }
    }

    if let Some(title) = current_title {
        chapters.push(Chapter {
            title,
            paragraphs: current_paragraphs,
        });
    } else if !preface.is_empty() {
        chapters.push(Chapter {
            title: "正文".to_string(),
            paragraphs: preface,
        });
    }

    if chapters.is_empty() {
        return Err(ParseError::Empty);
    }
    Ok(chapters)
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

/// 硬换行文本 → 合并续行后的段落列表；不是硬换行文本时返回 None（调用方按原样处理）。
/// EPUB 解析复用它：有些公版 EPUB（如 Project Gutenberg）把整章硬换行塞进一个 `<p>` 里。
pub(crate) fn hard_wrapped_paragraphs(text: &str) -> Option<Vec<String>> {
    let layout = detect_layout(text);
    if layout == TxtLayout::LinePerParagraph {
        return None;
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

#[derive(Clone, Copy, PartialEq, Debug)]
pub(crate) enum TxtLayout {
    /// 一行一段（多数 TXT）。
    LinePerParagraph,
    /// 硬换行 + 段首缩进标记：缩进行或空行后的行另起一段。
    HardWrapIndent,
    /// 硬换行、没有缩进标记：空行分段。
    HardWrapBlank,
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

fn is_chapter_title(line: &str) -> bool {
    if line.chars().count() > 40 {
        return false;
    }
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
