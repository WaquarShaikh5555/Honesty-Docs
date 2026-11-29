//! Honesty Docs' document core: the Rust engine behind the Android word processor.
//!
//! The app's editor (Kotlin, Jetpack Compose) keeps each paragraph as an editable
//! `EditText`; this crate owns the Word-shaped document behind it: styles, numbering, tables,
//! page setup, character formats, and the file formats (.docx, .doc, .odt, .rtf, .md, .html,
//! .txt, PDF). Every request and reply is JSON, sent through one [`Shell`] held per open
//! document; the protocol is written down in `docs/mobile-bridge.md`.
//!
//! A shell is reached three ways: directly ([`Shell::request`], what the tests drive),
//! through the C functions in [`sys`], or — on Android — through the JNI functions in
//! `jni`, which is what `com.honesty.docs.core.Native` calls.
#![deny(clippy::unwrap_used, clippy::expect_used, clippy::panic, clippy::unimplemented, clippy::todo, clippy::unreachable)]
// The bridge needs `unsafe` for its FFI surface only (`sys`, and `jni` on Android); the
// document code never uses it.
#![deny(unsafe_op_in_unsafe_fn)]

pub mod sys;

#[cfg(target_os = "android")]
mod jni;

pub mod cmd;
mod doc;
mod export;
mod format;
mod import;
mod layout;
mod model;
mod value;

pub use model::Model;
pub use value::{Json, JsonError};

/// One open document and the requests it answers.
pub struct Shell {
    pub model: Model,
}

impl Shell {
    /// A shell on a new document with the named page size.
    pub fn new(page: &str) -> Shell {
        Shell { model: Model::new(page) }
    }

    /// A shell on an existing document (a test fixture, or a document restored from the
    /// app's recovery store).
    pub fn from_document(doc: wordcraft_doc::Document) -> Shell {
        Shell { model: Model::from_document(doc) }
    }

    /// Answer one request. `bytes` carries the file for `open`/`save`/`export`; every other
    /// call passes an empty slice. The reply is always a JSON object: `{"err": "..."}` when
    /// the call failed.
    pub fn request(&mut self, text: &str, bytes: &[u8]) -> String {
        let reply = match value::request(text) {
            Ok(request) => self.route(&request, bytes),
            Err(e) => error_json(e.as_str()),
        };
        reply.to_string()
    }

    fn route(&mut self, request: &Json, bytes: &[u8]) -> Json {
        let call = value::str_of(request, "call").unwrap_or("");
        match call {
            "open" => match cmd::open_call(bytes, request) {
                Ok(model) => {
                    self.model = model;
                    self.model.to_json()
                }
                Err(e) => error_json(e.as_str()),
            },
            "export" => match cmd::export_call(&self.model, request) {
                Ok(v) => v,
                Err(e) => error_json(e.as_str()),
            },
            "close" | "reset" => {
                let page = value::str_of(request, "page").unwrap_or("letter");
                self.model = Model::new(page);
                self.model.to_json()
            }
            _ => {
                let mut session = cmd::Session { model: &mut self.model, want_document: false };
                match cmd::apply_command(&mut session, request) {
                    Ok(v) => v,
                    Err(e) => error_json(e.as_str()),
                }
            }
        }
    }
}

fn error_json(message: &str) -> Json {
    Json::Object([("err".to_string(), Json::String(message.to_string()))].into_iter().collect())
}
