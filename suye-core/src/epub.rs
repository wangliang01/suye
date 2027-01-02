use std::io::Cursor;

use ego_tree::NodeRef;
use rbook::Epub;
use scraper::node::Node;
use scraper::Html;

use crate::ParseError;

/// 一段带内联样式的文字；`ruby` 是注音（HTML `<ruby>` 的 `<rt>`），无注音时为 None。
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct InlineRun {
    pub text: String,
    pub bold: bool,
    pub italic: bool,
    pub underline: bool,
    pub ruby: Option<String>,
}

#[derive(Debug, Clone, PartialEq, uniffi::Enum)]
pub enum EpubBlock {
    /// 一个段落（由内联 run 组成）。
    Paragraph { runs: Vec<InlineRun> },
    /// 一张插图；`src` 是相对 OPF 目录的 zip 内路径，可用 `read_epub_image` 取字节。
    Image { src: String, alt: String },
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct EpubChapter {
    pub title: String,
    pub blocks: Vec<EpubBlock>,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct EpubBook {
    pub title: String,
    pub chapters: Vec<EpubChapter>,
    /// 固定版式（pre-paginated，T31）：书脊每一项是一页；纯图片页由 Kotlin 侧整页显示、不加章首标题。
    pub fixed_layout: bool,
}

/// 解析 EPUB：spine 顺序的每个 XHTML 章节 → 段落/图片块（粗体/斜体/下划线/ruby 内联样式）。
/// 复杂 CSS 忽略（只保留上述内联语义）；固定版式（pre-paginated，T31）不再拒绝：按书脊顺序
/// 每项一页解析，整页是图的页只产出图片块（标题退化为 `<title>` 或「第 N 页」），文字页按普通正文流。
#[uniffi::export]
pub fn parse_epub(bytes: Vec<u8>) -> Result<EpubBook, ParseError> {
    if bytes.is_empty() {
        return Err(ParseError::Empty);
    }
    let epub = Epub::read(Cursor::new(bytes)).map_err(|_| ParseError::InvalidEpub)?;
    parse_epub_instance(&epub)
}

/// 基于文件路径解析 EPUB：只读取 zip 目录与各章节 XHTML，大图不读入内存。
#[uniffi::export]
pub fn parse_epub_from_path(path: String) -> Result<EpubBook, ParseError> {
    if path.trim().is_empty() {
        return Err(ParseError::Empty);
    }
    let epub = Epub::open(&path).map_err(|_| ParseError::InvalidEpub)?;
    parse_epub_instance(&epub)
}

/// 读取 EPUB 内的一张资源（图片）。`href` 为 `parse_epub` 输出的 `src`（相对 OPF 目录）。
#[uniffi::export]
pub fn read_epub_image(bytes: Vec<u8>, href: String) -> Result<Vec<u8>, ParseError> {
    if bytes.is_empty() {
        return Err(ParseError::Empty);
    }
    let epub = Epub::read(Cursor::new(bytes)).map_err(|_| ParseError::InvalidEpub)?;
    epub.read_resource_bytes(href.as_str())
        .map_err(|_| ParseError::ResourceNotFound)
}

/// 基于文件路径按需读取 EPUB 内的单张图片：只解压指定图片 entry，避免整包读入内存。
#[uniffi::export]
pub fn read_epub_image_from_path(path: String, href: String) -> Result<Vec<u8>, ParseError> {
    if path.trim().is_empty() {
        return Err(ParseError::Empty);
    }
    let epub = Epub::open(&path).map_err(|_| ParseError::InvalidEpub)?;
    epub.read_resource_bytes(href.as_str())
        .map_err(|_| ParseError::ResourceNotFound)
}

/// EPUB 内嵌封面图片的 zip 内路径（T31），可直接交给 `read_epub_image_from_path`；没有封面返回 None。
/// 顺序：manifest `properties="cover-image"`（EPUB3）→ `<meta name="cover" content="id">`（EPUB2，rbook 的
/// `cover_image()` 两者都认）→ 兜底看书脊第一项：若是纯图片页就取它的第一张图。
#[uniffi::export]
pub fn epub_cover_href_from_path(path: String) -> Option<String> {
    if path.trim().is_empty() {
        return None;
    }
    let epub = Epub::open(&path).ok()?;
    cover_href(&epub)
}

fn cover_href(epub: &Epub) -> Option<String> {
    if let Some(entry) = epub.manifest().cover_image() {
        let href = entry.href().to_string();
        if !href.is_empty() {
            return Some(href);
        }
    }
    let content = epub.reader().next()?.ok()?;
    let href = content.manifest_entry().href().to_string();
    let chapter = parse_chapter(content.content(), &href, 1, false);
    if !chapter.blocks.is_empty() && chapter.blocks.iter().all(|b| matches!(b, EpubBlock::Image { .. })) {
        if let EpubBlock::Image { src, .. } = &chapter.blocks[0] {
            return Some(src.clone());
        }
    }
    None
}

/// 只读 EPUB 内图片的前 `max_bytes` 字节（T28 P0-2）：排版只需要宽高，JPEG 的 SOF / PNG 的 IHDR
/// 都在文件头几十字节内，Kotlin 用 `BitmapFactory.inJustDecodeBounds` 解这段就够，不必解压整张 1.5MB 的图。
/// 用限长 writer：rbook 的 `copy_resource` 写满后返回 Err 中止，已写入的字节保留。
/// 图片本身不超过 `max_bytes` 时返回完整字节。
#[uniffi::export]
pub fn read_epub_image_head_from_path(
    path: String,
    href: String,
    max_bytes: u32,
) -> Result<Vec<u8>, ParseError> {
    if path.trim().is_empty() {
        return Err(ParseError::Empty);
    }
    let epub = Epub::open(&path).map_err(|_| ParseError::InvalidEpub)?;
    let mut head = HeadWriter::new(max_bytes as usize);
    let _ = epub.copy_resource(href.as_str(), &mut head);
    let bytes = head.into_bytes();
    if bytes.is_empty() {
        return Err(ParseError::ResourceNotFound);
    }
    Ok(bytes)
}

/// 限长写入器：最多收 `limit` 字节，超出后返回 io::Error 让 `copy_resource` 停下。
struct HeadWriter {
    buf: Vec<u8>,
    limit: usize,
}

impl HeadWriter {
    fn new(limit: usize) -> Self {
        HeadWriter {
            buf: Vec::with_capacity(limit.min(64 * 1024)),
            limit,
        }
    }

    fn into_bytes(self) -> Vec<u8> {
        self.buf
    }
}

impl std::io::Write for HeadWriter {
    fn write(&mut self, data: &[u8]) -> std::io::Result<usize> {
        let room = self.limit.saturating_sub(self.buf.len());
        if room == 0 {
            return Err(std::io::Error::new(std::io::ErrorKind::Other, "head limit reached"));
        }
        let take = room.min(data.len());
        self.buf.extend_from_slice(&data[..take]);
        if take < data.len() {
            return Err(std::io::Error::new(std::io::ErrorKind::Other, "head limit reached"));
        }
        Ok(take)
    }

    fn flush(&mut self) -> std::io::Result<()> {
        Ok(())
    }
}

fn parse_epub_instance(epub: &Epub) -> Result<EpubBook, ParseError> {
    let fixed_layout = is_fixed_layout(epub);
    let title = epub
        .metadata()
        .title()
        .map(|t| t.value().trim().to_string())
        .unwrap_or_default();
    let mut chapters = Vec::new();
    let mut index = 0usize;
    for item in epub.reader() {
        let content = item.map_err(|_| ParseError::InvalidEpub)?;
        let entry = content.manifest_entry();
        if !entry.media_type().to_ascii_lowercase().contains("html") {
            continue;
        }
        index += 1;
        let href = entry.href().to_string();
        let chapter = parse_chapter(content.content(), &href, index, fixed_layout);
        if chapter.blocks.is_empty() && chapter.title.is_empty() {
            continue;
        }
        chapters.push(chapter);
    }
    if chapters.is_empty() {
        return Err(ParseError::InvalidEpub);
    }
    Ok(EpubBook { title, chapters, fixed_layout })
}

fn is_fixed_layout(epub: &Epub) -> bool {
    let Ok(container) = epub.read_resource_str("/META-INF/container.xml") else {
        return false;
    };
    let doc = Html::parse_document(&container);
    let opf = doc.tree.root().descendants().find_map(|node| match node.value() {
        Node::Element(el) if el.name().eq_ignore_ascii_case("rootfile") => {
            el.attr("full-path").map(|s| s.to_string())
        }
        _ => None,
    });
    let Some(opf) = opf else {
        return false;
    };
    let path = format!("/{}", opf.trim_start_matches('/'));
    let Ok(text) = epub.read_resource_str(path.as_str()) else {
        return false;
    };
    let lower = text.to_ascii_lowercase();
    lower.contains("pre-paginated") || lower.contains("fixed-layout")
}

#[derive(Clone, Copy, Default)]
struct InlineStyle {
    bold: bool,
    italic: bool,
    underline: bool,
}

struct ChapterCtx {
    dir: Vec<String>,
    absolute: bool,
    title: Option<String>,
    blocks: Vec<EpubBlock>,
    runs: Vec<InlineRun>,
}

impl ChapterCtx {
    fn push_run(&mut self, text: String, style: InlineStyle, ruby: Option<String>) {
        if let Some(last) = self.runs.last_mut() {
            if last.ruby.is_none()
                && ruby.is_none()
                && last.bold == style.bold
                && last.italic == style.italic
                && last.underline == style.underline
            {
                last.text.push_str(&text);
                return;
            }
        }
        self.runs.push(InlineRun {
            text,
            bold: style.bold,
            italic: style.italic,
            underline: style.underline,
            ruby,
        });
    }

    fn flush_paragraph(&mut self) {
        if self.runs.is_empty() {
            return;
        }
        if let Some(first) = self.runs.first_mut() {
            let trimmed = first.text.trim_start_matches(is_ascii_space).to_string();
            first.text = trimmed;
        }
        if let Some(last) = self.runs.last_mut() {
            let trimmed = last.text.trim_end_matches(is_ascii_space).to_string();
            last.text = trimmed;
        }
        let runs: Vec<InlineRun> = std::mem::take(&mut self.runs)
            .into_iter()
            .filter(|r| !r.text.is_empty() || r.ruby.is_some())
            .collect();
        if !runs.is_empty() {
            self.blocks.push(EpubBlock::Paragraph { runs });
        }
    }
}

fn is_ascii_space(c: char) -> bool {
    c.is_ascii_whitespace()
}

fn parse_chapter(html: &str, href: &str, index: usize, fixed_layout: bool) -> EpubChapter {
    let doc = Html::parse_document(html);
    let mut ctx = ChapterCtx {
        dir: dir_segments(href),
        absolute: href.starts_with('/'),
        title: None,
        blocks: Vec::new(),
        runs: Vec::new(),
    };
    let body = doc
        .tree
        .root()
        .descendants()
        .find(|n| is_element(*n, "body"));
    let scope = body.unwrap_or_else(|| doc.tree.root());
    for child in scope.children() {
        walk(child, &mut ctx, InlineStyle::default());
    }
    ctx.flush_paragraph();
    // 固定版式（T31）：优先用 <title> 当页名（图册页通常没有 h1），再退回「第 N 页」。
    let doc_title = if fixed_layout && ctx.title.is_none() {
        doc.tree
            .root()
            .descendants()
            .find(|n| is_element(*n, "title"))
            .map(|n| collapse_ws(&text_content(n)).trim().to_string())
            .filter(|t| !t.is_empty())
    } else {
        None
    };
    let title = ctx
        .title
        .filter(|t| !t.is_empty())
        .or(doc_title)
        .unwrap_or_else(|| {
            if fixed_layout {
                format!("第{}页", index)
            } else {
                format!("第{}节", index)
            }
        });
    // 章节标题元素本身也是正文首段（常见于 EPUB），与标题重复时去掉首段，避免阅读页标题出现两次。
    let mut blocks = ctx.blocks;
    if let Some(EpubBlock::Paragraph { runs }) = blocks.first() {
        let text: String = runs.iter().map(|r| r.text.as_str()).collect();
        if text.trim() == title || collapse_ws(&text).trim() == title {
            blocks.remove(0);
        }
    }
    EpubChapter { title, blocks }
}

fn is_element(node: NodeRef<'_, Node>, name: &str) -> bool {
    matches!(node.value(), Node::Element(el) if el.name().eq_ignore_ascii_case(name))
}

fn walk(node: NodeRef<'_, Node>, ctx: &mut ChapterCtx, style: InlineStyle) {
    match node.value() {
        Node::Text(text) => {
            // 有些公版 EPUB 把整章按固定宽度硬换行塞进一个 <p>/文本节点：按 TXT 的硬换行规则拆回段落。
            if text.contains('\n') {
                if let Some(paragraphs) = crate::hard_wrapped_paragraphs(text) {
                    ctx.flush_paragraph();
                    for p in paragraphs {
                        ctx.blocks.push(EpubBlock::Paragraph {
                            runs: vec![InlineRun {
                                text: p,
                                bold: style.bold,
                                italic: style.italic,
                                underline: style.underline,
                                ruby: None,
                            }],
                        });
                    }
                    return;
                }
            }
            let collapsed = collapse_ws(text);
            if !collapsed.is_empty() {
                ctx.push_run(collapsed, style, None);
            }
        }
        Node::Element(el) => {
            let name = el.name().to_ascii_lowercase();
            match name.as_str() {
                "script" | "style" | "head" | "meta" | "link" | "title" | "rp" | "rt" => {}
                "br" => ctx.push_run("\n".to_string(), style, None),
                "img" | "image" => {
                    // `<img src>` 与 SVG `<image href / xlink:href>`（scraper 的 attrs() 按本地名给出，xlink:href 的本地名是 href）。
                    let src = el
                        .attr("src")
                        .or_else(|| el.attrs().find(|(name, _)| name.eq_ignore_ascii_case("href")).map(|(_, value)| value));
                    if let Some(src) = src {
                        if let Some(resolved) = resolve_src(&ctx.dir, src, ctx.absolute) {
                            let alt = el.attr("alt").unwrap_or("").to_string();
                            ctx.flush_paragraph();
                            ctx.blocks.push(EpubBlock::Image { src: resolved, alt });
                        }
                    }
                }
                "ruby" => {
                    let (base, annotation) = ruby_parts(node);
                    let base = collapse_ws(&base);
                    if !base.is_empty() {
                        let annotation = collapse_ws(&annotation);
                        let ruby = if annotation.is_empty() { None } else { Some(annotation) };
                        ctx.push_run(base, style, ruby);
                    }
                }
                "b" | "strong" => walk_children(node, ctx, InlineStyle { bold: true, ..style }),
                "i" | "em" => walk_children(node, ctx, InlineStyle { italic: true, ..style }),
                "u" | "ins" => walk_children(node, ctx, InlineStyle { underline: true, ..style }),
                _ if is_block(&name) => {
                    ctx.flush_paragraph();
                    if is_heading(&name) && ctx.title.is_none() {
                        let text = collapse_ws(&text_content(node)).trim().to_string();
                        if !text.is_empty() {
                            ctx.title = Some(text);
                        }
                    }
                    walk_children(node, ctx, style);
                    ctx.flush_paragraph();
                }
                _ => walk_children(node, ctx, style),
            }
        }
        _ => {}
    }
}

fn walk_children(node: NodeRef<'_, Node>, ctx: &mut ChapterCtx, style: InlineStyle) {
    for child in node.children() {
        walk(child, ctx, style);
    }
}

fn is_block(name: &str) -> bool {
    matches!(
        name,
        "p" | "div"
            | "section"
            | "article"
            | "header"
            | "footer"
            | "aside"
            | "main"
            | "nav"
            | "blockquote"
            | "pre"
            | "li"
            | "ul"
            | "ol"
            | "dl"
            | "dt"
            | "dd"
            | "figure"
            | "figcaption"
            | "hr"
            | "table"
            | "tr"
            | "td"
            | "th"
            | "h1"
            | "h2"
            | "h3"
            | "h4"
            | "h5"
            | "h6"
    )
}

fn is_heading(name: &str) -> bool {
    matches!(name, "h1" | "h2" | "h3" | "h4" | "h5" | "h6")
}

/// `<ruby>漢字<rt>hàn zì</rt></ruby>` → ("漢字", "hàn zì")。
fn ruby_parts(node: NodeRef<'_, Node>) -> (String, String) {
    let mut base = String::new();
    let mut annotation = String::new();
    for child in node.children() {
        match child.value() {
            Node::Text(text) => base.push_str(text),
            Node::Element(el) => match el.name().to_ascii_lowercase().as_str() {
                "rt" => annotation.push_str(&text_content(child)),
                "rtc" => {
                    for d in child.descendants() {
                        if is_element(d, "rt") {
                            annotation.push_str(&text_content(d));
                        }
                    }
                }
                "rp" => {}
                _ => base.push_str(&text_content(child)),
            },
            _ => {}
        }
    }
    (base, annotation)
}

fn text_content(node: NodeRef<'_, Node>) -> String {
    let mut out = String::new();
    for d in node.descendants() {
        if let Node::Text(text) = d.value() {
            out.push_str(text);
        }
    }
    out
}

/// HTML 空白折叠：仅折叠 ASCII 空白（保留全角空格缩进）。
fn collapse_ws(s: &str) -> String {
    let mut out = String::new();
    let mut last_space = false;
    for c in s.chars() {
        if c.is_ascii_whitespace() {
            if !last_space {
                out.push(' ');
                last_space = true;
            }
        } else {
            out.push(c);
            last_space = false;
        }
    }
    out
}

fn dir_segments(href: &str) -> Vec<String> {
    let path = href.split(['#', '?']).next().unwrap_or(href);
    let mut segs: Vec<String> = path.split('/').map(|s| s.to_string()).collect();
    segs.pop();
    segs
}

/// 把章节内的相对图片地址（如 `../images/pic.png`）解析成 zip 内路径；
/// 章节 href 为绝对路径（`/OEBPS/...`，rbook 风格）时结果也带前导 `/`，可直接交给 `read_resource_bytes`。
fn resolve_src(dir: &[String], src: &str, absolute: bool) -> Option<String> {
    let src = src.trim();
    if src.is_empty()
        || src.starts_with("data:")
        || src.starts_with("http:")
        || src.starts_with("https:")
        || src.starts_with("//")
    {
        return None;
    }
    let path = src.split(['#', '?']).next().unwrap_or(src);
    let mut segs: Vec<String> = if path.starts_with('/') {
        Vec::new()
    } else {
        dir.iter().filter(|s| !s.is_empty()).cloned().collect()
    };
    for part in path.split('/') {
        match part {
            "" | "." => {}
            ".." => {
                segs.pop();
            }
            p => segs.push(p.to_string()),
        }
    }
    if segs.is_empty() {
        None
    } else if absolute {
        Some(format!("/{}", segs.join("/")))
    } else {
        Some(segs.join("/"))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn hard_wrapped_text_node_in_single_p_is_split_into_paragraphs() {
        let html = "<html><body><h1>第一回 開始</h1><p>　　滾滾長江東逝水，浪花淘盡\n英雄。是非成敗轉頭空。\n　　話說天下大勢，分久\n必合，合久必分。\n　　白髮漁樵江渚上，慣看\n秋月春風。</p></body></html>";
        let chapter = parse_chapter(html, "ch1.xhtml", 1, false);
        let texts: Vec<String> = chapter
            .blocks
            .iter()
            .map(|b| match b {
                EpubBlock::Paragraph { runs } => runs.iter().map(|r| r.text.as_str()).collect(),
                _ => String::new(),
            })
            .collect();
        assert_eq!(
            texts,
            vec![
                "滾滾長江東逝水，浪花淘盡英雄。是非成敗轉頭空。",
                "話說天下大勢，分久必合，合久必分。",
                "白髮漁樵江渚上，慣看秋月春風。",
            ]
        );
    }

    #[test]
    fn svg_image_is_parsed_as_image_block() {
        let html = r#"<html><body><div><svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 1029"><image height="1029" width="720" xlink:href="../Images/cover.jpeg"/></svg></div><div><svg xmlns="http://www.w3.org/2000/svg"><image href="../Images/plain.png"/></svg></div></body></html>"#;
        let chapter = parse_chapter(html, "/OEBPS/Text/cover_page.xhtml", 1, false);
        assert_eq!(
            chapter.blocks,
            vec![
                EpubBlock::Image { src: "/OEBPS/Images/cover.jpeg".to_string(), alt: String::new() },
                EpubBlock::Image { src: "/OEBPS/Images/plain.png".to_string(), alt: String::new() },
            ]
        );
    }

    #[test]
    fn fixed_layout_page_without_title_falls_back_to_page_number() {
        let html = r#"<html xmlns="http://www.w3.org/1999/xhtml"><head><title>  </title></head><body><div><img src="../images/p.png"/></div></body></html>"#;
        let chapter = parse_chapter(html, "/OEBPS/text/p.xhtml", 3, true);
        assert_eq!(chapter.title, "第3页");
        assert_eq!(
            chapter.blocks,
            vec![EpubBlock::Image { src: "/OEBPS/images/p.png".to_string(), alt: String::new() }]
        );
        // 可重排 EPUB 的默认标题仍是「第N节」
        let flow = parse_chapter("<html><body><p>正文。</p></body></html>", "c.xhtml", 2, false);
        assert_eq!(flow.title, "第2节");
    }

    #[test]
    fn pretty_printed_html_paragraphs_stay_single_blocks() {
        let html = "<html><body><p>\n  清晨的光落在书页上，\n  加粗的句子也能看清。\n</p></body></html>";
        let chapter = parse_chapter(html, "ch1.xhtml", 1, false);
        assert_eq!(chapter.blocks.len(), 1);
        let EpubBlock::Paragraph { runs } = &chapter.blocks[0] else {
            panic!("should be a paragraph");
        };
        let text: String = runs.iter().map(|r| r.text.as_str()).collect();
        assert!(text.contains("清晨的光落在书页上， 加粗的句子也能看清。") || text.contains("清晨的光落在书页上，加粗的句子也能看清。"), "text: {text}");
    }
}
