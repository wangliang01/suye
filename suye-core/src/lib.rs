uniffi::setup_scaffolding!();

mod epub;

pub use epub::{parse_epub, read_epub_image, EpubBlock, EpubBook, EpubChapter, InlineRun};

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
#[uniffi::export]
pub fn parse_txt(bytes: Vec<u8>) -> Result<Vec<Chapter>, ParseError> {
    if bytes.is_empty() {
        return Err(ParseError::Empty);
    }
    let text = decode_text(&bytes);
    let normalized = text.replace("\r\n", "\n").replace('\r', "\n");

    let mut chapters: Vec<Chapter> = Vec::new();
    let mut current_title: Option<String> = None;
    let mut current_paragraphs: Vec<Paragraph> = Vec::new();
    let mut preface: Vec<Paragraph> = Vec::new();

    for line in normalized.split('\n') {
        let line = line.trim();
        if line.is_empty() {
            continue;
        }
        if is_chapter_title(line) {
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
            current_title = Some(line.to_string());
        } else if current_title.is_some() {
            current_paragraphs.push(Paragraph {
                text: line.to_string(),
            });
        } else {
            preface.push(Paragraph {
                text: line.to_string(),
            });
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
