//! Saving and sharing: .docx, .odt, .rtf, .html, .md, .txt, PDF and the app's own JSON.

use wordcraft_doc::block::Block;
use wordcraft_doc::document::Document;
use wordcraft_doc::props::{Border, BorderStyle, Borders, Rgb};
use wordcraft_doc::{Path, StoryRef};

use crate::model::Model;

/// A file the app writes or shares.
pub struct Exported {
    /// The user-facing format name ("Word document").
    pub format: &'static str,
    /// The file name with the format's extension.
    pub name: String,
    /// The MIME type, for Android's share sheet and the Storage Access Framework.
    pub mime: &'static str,
    pub bytes: Vec<u8>,
}

/// Write `model` as `format` (`docx`, `odt`, `rtf`, `html`, `md`, `txt`, `pdf`, `json`).
pub fn export(model: &Model, format: &str) -> Result<Exported, String> {
    let doc = &model.doc;
    let name = crate::import::suggested_name(model.file_name.as_deref(), extension(format));
    let bytes = match format {
        "docx" => wordcraft_docx::write(doc).map_err(|e| e.to_string())?,
        "odt" => wordcraft_formats::export("odt", doc).ok_or("ODT export unavailable")?.map_err(|e| e)?,
        "rtf" => wordcraft_formats::export("rtf", doc).ok_or("RTF export unavailable")?.map_err(|e| e)?,
        "html" => {
            // A page of its own, pointing at the fonts the app itself uses.
            let page = wrap_html(&wordcraft_formats::html::export(doc), &doc.core.title);
            page.into_bytes()
        }
        "md" => wordcraft_formats::export("md", doc).ok_or("Markdown export unavailable")?.map_err(|e| e)?,
        "txt" => doc.plain_text(StoryRef::Body).into_bytes(),
        "pdf" => wordcraft_pdf::export(doc, &wordcraft_pdf::PdfOptions::default()).map_err(|e| e.to_string())?,
        "json" => serde_json::to_vec_pretty(doc).map_err(|e| e.to_string())?,
        other => return Err(format!("cannot export `{other}`")),
    };
    Ok(Exported { format: display_name(format), name, mime: mime(format), bytes })
}

/// A small, self-contained HTML page around the body HTML the formats crate writes.
fn wrap_html(body: &str, title: &str) -> String {
    let escaped = escape_html(title);
    format!(
        "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n\
         <meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n\
         <title>{escaped}</title>\n<style>\n\
         body {{ max-width: 46rem; margin: 2rem auto; padding: 0 1.25rem; \
         font: 17px/1.6 Georgia, 'Source Serif 4', serif; color: #1b1b1f; }}\n\
         h1, h2, h3 {{ font-family: 'Source Sans 3', system-ui, sans-serif; line-height: 1.25; }}\n\
         table {{ border-collapse: collapse; }}\n\
         td, th {{ border: 1px solid #d0d0d5; padding: 6px 10px; }}\n\
         img {{ max-width: 100%; height: auto; }}\n\
         blockquote {{ margin: 0; padding-left: 1rem; border-left: 3px solid #d0d0d5; color: #55555c; }}\n\
         </style>\n</head>\n<body>\n{body}\n</body>\n</html>\n"
    )
}

fn escape_html(text: &str) -> String {
    let mut out = String::with_capacity(text.len());
    for c in text.chars() {
        match c {
            '&' => out.push_str("&amp;"),
            '<' => out.push_str("&lt;"),
            '>' => out.push_str("&gt;"),
            '"' => out.push_str("&quot;"),
            _ => out.push(c),
        }
    }
    out
}

/// The file extension of a format.
pub fn extension(format: &str) -> &'static str {
    match format {
        "docx" => "docx",
        "odt" => "odt",
        "rtf" => "rtf",
        "html" => "html",
        "md" => "md",
        "pdf" => "pdf",
        "json" => "honesty.json",
        _ => "txt",
    }
}

/// The MIME type of a format, for the share sheet.
pub fn mime(format: &str) -> &'static str {
    match format {
        "docx" => "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "odt" => "application/vnd.oasis.opendocument.text",
        "rtf" => "application/rtf",
        "html" => "text/html",
        "md" => "text/markdown",
        "pdf" => "application/pdf",
        "json" => "application/json",
        _ => "text/plain",
    }
}

/// The user-facing name of a format.
pub fn display_name(format: &str) -> &'static str {
    match format {
        "docx" => "Word document",
        "odt" => "OpenDocument text",
        "rtf" => "Rich Text Format document",
        "html" => "Web page",
        "md" => "Markdown document",
        "pdf" => "PDF",
        "json" => "Honesty Docs document",
        _ => "Plain text",
    }
}

/// Every format the Save As sheet offers, in its order.
pub const FORMATS: &[(&str, &str, &str)] = &[
    ("docx", "Word document (.docx)", "The standard format: opens in Word, Docs and Pages"),
    ("pdf", "PDF (.pdf)", "Fixed layout, for printing and sharing as-is"),
    ("odt", "OpenDocument text (.odt)", "For LibreOffice and OpenOffice"),
    ("md", "Markdown (.md)", "For notes apps, GitHub and static sites"),
    ("html", "Web page (.html)", "For publishing anywhere"),
    ("rtf", "Rich Text Format (.rtf)", "Opens in almost every word processor"),
    ("txt", "Plain text (.txt)", "Text only, no formatting"),
];

/// The formats the Share sheet offers through the Rust engine (ordinary sharing uses
/// Android's own intents; these build the file first).
pub fn formats_json() -> serde_json::Value {
    serde_json::Value::Array(
        FORMATS
            .iter()
            .map(|(id, label, note)| serde_json::json!({ "id": id, "label": label, "note": note }))
            .collect(),
    )
}

/// Paragraph borders on a range of paragraphs (Format panel's Borders button).
pub fn set_borders(model: &mut Model, paths: &[String], kind: &str) -> bool {
    let border = wordcraft_doc::props::Border::single(0.75);
    let shading = None;
    for path in paths {
        let Some(p) = model.paragraph_mut(path) else { continue };
        p.props.borders = match kind {
            "none" => Some(Borders::box_(Border { style: BorderStyle::None, width: 0.0, color: None, space: 0.0 })),
            "box" => Some(Borders::box_(border.clone())),
            "all" => Some(Borders::all(border.clone())),
            _ => None,
        };
        p.props.shading = shading;
        p.touch();
    }
    true
}

/// Paragraph shading (the highlight-for-paragraphs button).
pub fn set_paragraph_shading(model: &mut Model, paths: &[String], color: Option<&str>) -> bool {
    let rgb: Option<Rgb> = color.and_then(Rgb::parse);
    for path in paths {
        let Some(p) = model.paragraph_mut(path) else { continue };
        p.props.shading = rgb;
        p.touch();
    }
    true
}

/// The blocks that a Markdown/plain-text paste should become, keeping the body's page.
pub fn from_text(text: &str) -> Document {
    Document::from_text(text)
}

/// A table's path helper kept for the app's cell lookups.
pub fn table_of(doc: &Document, path: &str) -> Option<Path> {
    let p = crate::model::parse_path(path)?;
    matches!(doc.block(StoryRef::Body, &p), Some(Block::Table(_))).then_some(p)
}
