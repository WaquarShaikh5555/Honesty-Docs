//! JNI entry points for `com.honesty.docs.core.Native`.
//!
//! Each function takes the shell's pointer as a `long`, the request as a Java `String` and,
//! where needed, the file bytes as a `ByteArray`, and returns a Java `String`. The Kotlin side
//! only ever sees strings, so a failure is a JSON reply with an `err` field rather than a Java
//! exception thrown across the boundary.
//!
//! This module is the crate's second (and last) `unsafe` surface; every function follows the
//! same shape: validate the pointer, read the arguments, call the safe [`Shell`] API, release.

// FFI: this module is the crate's only `unsafe` surface (the workspace forbids it
// everywhere else), so it opts out of the lint locally.
#![allow(unsafe_code)]

use jni::JNIEnv;
use jni::objects::{JByteArray, JClass, JString};
use jni::sys::{jlong, jstring};

use crate::Shell;

/// A failed call, as the JSON reply the app shows in its diagnostics.
fn err(message: &str) -> String {
    format!("{{\"err\":{}}}", serde_json::Value::String(message.to_string()))
}

fn shell_from(pointer: jlong) -> Option<&'static mut Shell> {
    if pointer == 0 {
        return None;
    }
    // SAFETY: the Kotlin side only ever hands back a pointer `nativeNew`/`nativeRestore`
    // returned and hasn't freed yet (the docs on `Native` say so, and the handles live exactly
    // as long as the session that owns them).
    unsafe { ((pointer as usize) as *mut Shell).as_mut() }
}

fn java_string(env: &mut JNIEnv<'_>, value: String) -> jstring {
    match env.new_string(value) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

fn read_string(env: &mut JNIEnv<'_>, value: &JString<'_>) -> Result<String, String> {
    env.get_string(value).map(|s| s.into()).map_err(|e| err(&format!("bad Java string: {e}")))
}

/// New shell: returns the pointer (0 when the page name can't be read).
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_honesty_docs_core_Native_nativeNew(mut env: JNIEnv<'_>, _class: JClass<'_>, page: JString<'_>) -> jlong {
    let page = read_string(&mut env, &page).unwrap_or_else(|_| "letter".to_string());
    Box::into_raw(Box::new(Shell::new(&page))) as usize as jlong
}

/// Restore a shell from the app's own document JSON.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_honesty_docs_core_Native_nativeRestore(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    json: JString<'_>,
) -> jlong {
    let text = read_string(&mut env, &json).unwrap_or_default();
    let doc = serde_json::from_str::<wordcraft_doc::Document>(&text).unwrap_or_default();
    Box::into_raw(Box::new(Shell::from_document(doc))) as usize as jlong
}

/// Send a request without file bytes.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_honesty_docs_core_Native_nativeRequest(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    shell: jlong,
    request: JString<'_>,
) -> jstring {
    let Some(shell) = shell_from(shell) else { return java_string(&mut env, err("null shell")) };
    let Ok(text) = read_string(&mut env, &request) else {
        return java_string(&mut env, err("bad request string"));
    };
    java_string(&mut env, shell.request(&text, &[]))
}

/// Send a request carrying file bytes (`open`, `export`).
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_honesty_docs_core_Native_nativeRequestBytes(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    shell: jlong,
    request: JString<'_>,
    data: JByteArray<'_>,
) -> jstring {
    let Some(shell) = shell_from(shell) else { return java_string(&mut env, err("null shell")) };
    let Ok(text) = read_string(&mut env, &request) else {
        return java_string(&mut env, err("bad request string"));
    };
    let bytes = match env.convert_byte_array(&data) {
        Ok(b) => b,
        Err(e) => return java_string(&mut env, err(&format!("bad byte array: {e}"))),
    };
    java_string(&mut env, shell.request(&text, &bytes))
}

/// The whole document as the app's own JSON (the recovery store).
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_honesty_docs_core_Native_nativeDocument(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    shell: jlong,
) -> jstring {
    let Some(shell) = shell_from(shell) else { return java_string(&mut env, err("null shell")) };
    let doc = serde_json::to_string(&shell.model.doc).unwrap_or_else(|_| "{}".to_string());
    java_string(&mut env, doc)
}

/// Free a shell.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_honesty_docs_core_Native_nativeFree(_env: JNIEnv<'_>, _class: JClass<'_>, shell: jlong) {
    if shell == 0 {
        return;
    }
    // SAFETY: the Kotlin side frees each handle once, after which it never uses it again.
    unsafe {
        drop(Box::from_raw((shell as usize) as *mut Shell));
    }
}

/// The engine's version, so the app's About sheet and crash reports can name it.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_honesty_docs_core_Native_nativeVersion(mut env: JNIEnv<'_>, _class: JClass<'_>) -> jstring {
    java_string(&mut env, env!("CARGO_PKG_VERSION").to_string())
}
