//! The C entry points: a shell is created, asked one JSON request at a time, and freed.
//!
//! Kotlin reaches these through its own JNI class, but keeping a plain C surface means the
//! crate can also be loaded by any host (a test harness, a future desktop shell) and checked
//! with a C compiler.
//!
//! The only `unsafe` in this crate lives here, in four small functions with a `// SAFETY:`
//! comment each.

// FFI: this module is the crate's only `unsafe` surface (the workspace forbids it
// everywhere else), so it opts out of the lint locally.
#![allow(unsafe_code)]

use std::ffi::{CStr, CString, c_char};

use crate::Shell;

/// Create a shell on a new document. `page` is `letter`, `a4`, `legal` or `a5` (NULL = letter).
///
/// # Safety
/// `page` must be null or a valid NUL-terminated C string.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn hc_new(page: *const c_char) -> *mut Shell {
    // SAFETY: the caller guarantees `page` is null or a valid NUL-terminated string.
    let page = if page.is_null() {
        "letter".to_string()
    } else {
        unsafe { CStr::from_ptr(page) }.to_string_lossy().into_owned()
    };
    Box::into_raw(Box::new(Shell::new(&page)))
}

/// A shell on a document restored from the app's own JSON (the recovery store).
///
/// # Safety
/// `json` must be null or point at `len` readable bytes.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn hc_from_json(json: *const u8, len: usize) -> *mut Shell {
    // SAFETY: the caller guarantees `json` points at `len` readable bytes (or is null).
    let bytes: &[u8] = if json.is_null() || len == 0 {
        &[]
    } else {
        unsafe { std::slice::from_raw_parts(json, len) }
    };
    let doc = serde_json::from_slice::<wordcraft_doc::Document>(bytes).unwrap_or_default();
    Box::into_raw(Box::new(Shell::from_document(doc)))
}

/// Send one request. `input` is a NUL-terminated UTF-8 JSON object naming the call;
/// `data`/`len` carry the file for `open` and `export`, and may be null/0 otherwise.
/// The reply is a NUL-terminated UTF-8 JSON object the caller frees with [`hc_free`].
///
/// # Safety
/// `shell` must come from [`hc_new`]/[`hc_from_json`], `input` must be null or a valid
/// NUL-terminated C string, and `data` must be null or point at `len` readable bytes.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn hc_request(shell: *mut Shell, input: *const c_char, data: *const u8, len: usize) -> *mut c_char {
    let Some(shell) = (unsafe { shell.as_mut() }) else {
        return to_c(r#"{"err":"null shell"}"#.to_string());
    };
    // SAFETY: the caller guarantees `input` is null or a valid NUL-terminated string.
    let text = if input.is_null() {
        String::new()
    } else {
        unsafe { CStr::from_ptr(input) }.to_string_lossy().into_owned()
    };
    // SAFETY: the caller guarantees `data` points at `len` readable bytes (or is null).
    let bytes: &[u8] = if data.is_null() || len == 0 {
        &[]
    } else {
        unsafe { std::slice::from_raw_parts(data, len) }
    };
    to_c(shell.request(&text, bytes))
}

/// Retrieve what the app still holds in the document but doesn't edit on screen: the whole
/// document JSON, for the recovery store and for `export` of the app's own format.
///
/// # Safety
/// `shell` must come from [`hc_new`]/[`hc_from_json`].
#[unsafe(no_mangle)]
pub unsafe extern "C" fn hc_document(shell: *mut Shell) -> *mut c_char {
    let Some(shell) = (unsafe { shell.as_mut() }) else {
        return to_c(r#"{"err":"null shell"}"#.to_string());
    };
    let doc = serde_json::to_string(&shell.model.doc).unwrap_or_else(|_| "{}".to_string());
    to_c(doc)
}

/// Free a shell.
///
/// # Safety
/// `shell` must be null or a pointer from [`hc_new`]/[`hc_from_json`], freed once.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn hc_free_shell(shell: *mut Shell) {
    if shell.is_null() {
        return;
    }
    // SAFETY: `shell` came from `Box::into_raw` above and is freed once.
    unsafe {
        drop(Box::from_raw(shell));
    }
}

/// Free a string [`hc_request`] / [`hc_document`] returned.
///
/// # Safety
/// `p` must be null or a pointer from this library, freed once.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn hc_free(p: *mut c_char) {
    if p.is_null() {
        return;
    }
    // SAFETY: `p` came from `CString::into_raw` in `to_c` and is freed once.
    unsafe {
        drop(CString::from_raw(p));
    }
}

fn to_c(text: String) -> *mut c_char {
    match CString::new(text) {
        Ok(c) => c.into_raw(),
        Err(_) => CString::new("{\"err\":\"reply contained a NUL byte\"}").unwrap_or_default().into_raw(),
    }
}
