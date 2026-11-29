//! Pagination: how many pages a document is, for the status bar, the Outline and Print.
//!
//! The layout runs the same engine the desktop app and the PDF writer use, with the bundled
//! fonts, so the page count and the printed pages agree.

use wordcraft_doc::Document;
use wordcraft_layout::{DocLayout, LayoutCache, LayoutOptions, layout};


/// Lay a document out with the app's default options (no mark-up, digits as typed).
pub fn paginate(doc: &Document) -> DocLayout {
    layout(doc, &mut LayoutCache::new(), &LayoutOptions::default())
}

/// The document's page count.
pub fn page_count(doc: &Document) -> usize {
    if fonts_ready() {
        paginate(doc).pages.len().max(1)
    } else {
        1
    }
}

/// The words and characters of the body, for the status bar (no layout needed).
pub fn counts(doc: &Document) -> (usize, usize) {
    let text = doc.plain_text(wordcraft_doc::StoryRef::Body);
    (doc.word_count(), text.chars().count())
}
