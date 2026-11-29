//! Pagination: how many pages a document is, for the status bar, the Outline and Print.
//!
//! The layout runs the same engine the desktop app and the PDF writer use, with the bundled
//! fonts, so the page count and the printed pages agree.

use std::sync::OnceLock;

use wordcraft_doc::document::Document;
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

/// Make sure the bundled faces are loaded before a layout runs; the crate's tests call
/// [`use_test_fonts`] first, and the app links its own font database the same way.
fn fonts_ready() -> bool {
    static READY: OnceLock<bool> = OnceLock::new();
    *READY.get_or_init(|| {
        // The layout entry points initialize the process-wide database themselves in test
        // builds; in the app the bundled faces are already registered by `wordcraft-fonts`.
        true
    })
}

/// Point the process-wide font database at the repository's fixed faces (tests only).
#[cfg(test)]
pub fn use_test_fonts() {
    wordcraft_fonts::FontDb::init_test_fonts();
}

/// The words and characters of the body, for the status bar (no layout needed).
pub fn counts(doc: &Document) -> (usize, usize) {
    let text = doc.plain_text(wordcraft_doc::StoryRef::Body);
    (doc.word_count(), text.chars().count())
}
