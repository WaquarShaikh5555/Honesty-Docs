//! Flat JSON values: the wire format between this crate and the Android app.
//!
//! A document is an object; a block is `{"h": heading, "b": bold, "runs": [...], "items":
//! [...], "table": {...}}` (see `docs/mobile-bridge.md` for the full protocol). Keeping the
//! wire format to these small values means the Kotlin side can keep its own text model and
//! never sees a Rust type.

use std::fmt;

/// The JSON value type the bridge speaks.
pub type Json = serde_json::Value;

/// A malformed request or a refused edit, with the call and a message for the log.
#[derive(Debug)]
pub struct JsonError {
    /// The entry point that refused (e.g. `"apply"`, `"export"`).
    pub call: &'static str,
    /// What was wrong, in English: shown in the app's diagnostics, never to the user.
    pub message: String,
}

impl JsonError {
    pub fn new(call: &'static str, message: impl Into<String>) -> JsonError {
        JsonError { call, message: message.into() }
    }

    pub fn missing(call: &'static str, field: &str) -> JsonError {
        JsonError::new(call, format!("missing `{field}`"))
    }
}

impl fmt::Display for JsonError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        write!(f, "{}: {}", self.call, self.message)
    }
}

impl std::error::Error for JsonError {}

/// Build an object value from pairs.
pub fn obj<S: Into<String>>(pairs: impl IntoIterator<Item = (S, Json)>) -> Json {
    let mut m = serde_json::Map::new();
    for (k, v) in pairs {
        m.insert(k.into(), v);
    }
    Json::Object(m)
}

/// A JSON string.
pub fn s(v: impl AsRef<str>) -> Json {
    Json::String(v.as_ref().to_string())
}

/// A JSON number from an `f32` (`null` when not finite, so the document stays serializable).
pub fn n(v: f32) -> Json {
    if v.is_finite() {
        // Points are short decimals; two places keeps the wire small without visible rounding.
        let r = (v * 100.0).round() / 100.0;
        Json::from(r as f64)
    } else {
        Json::Null
    }
}

/// A JSON number from a `u32`.
pub fn un(v: u32) -> Json {
    Json::from(u64::from(v))
}

/// A JSON array of the numbers in `v`.
pub fn ns(v: &[f32]) -> Json {
    Json::Array(v.iter().map(|x| n(*x)).collect())
}

/// A JSON array from an iterator of values.
pub fn arr(v: impl IntoIterator<Item = Json>) -> Json {
    Json::Array(v.into_iter().collect())
}

/// `true` only for an explicit JSON `true`; missing and other values are `false`.
pub fn truth(v: Option<&Json>) -> bool {
    matches!(v, Some(Json::Bool(true)))
}

/// A field of an object, by name.
pub fn field<'a>(v: &'a Json, name: &str) -> Option<&'a Json> {
    v.as_object()?.get(name)
}

/// A string field of an object, by name.
pub fn str_of<'a>(v: &'a Json, name: &str) -> Option<&'a str> {
    field(v, name)?.as_str()
}

/// A number field of an object as `f32`.
pub fn num_of(v: &Json, name: &str) -> Option<f32> {
    field(v, name)?
        .as_f64()
        .and_then(|x| if x.is_finite() { Some(x as f32) } else { None })
}

/// An integer field of an object (`f64` values that are whole numbers count).
pub fn int_of(v: &Json, name: &str) -> Option<i64> {
    let x = field(v, name)?;
    if let Some(i) = x.as_i64() {
        return Some(i);
    }
    let f = x.as_f64()?;
    if f.is_finite() && f.fract() == 0.0 { Some(f as i64) } else { None }
}

/// An `f64` field as a Unicode scalar value.
pub fn char_of(v: &Json, name: &str) -> Option<char> {
    let code = int_of(v, name)?;
    u32::try_from(code).ok().and_then(char::from_u32)
}

/// A whole-number field clamped to a list level (0..=8).
pub fn level_of(v: &Json, name: &str) -> u8 {
    int_of(v, name).unwrap_or(0).clamp(0, 8) as u8
}

/// An array of strings as `String`s.
pub fn strings_of(v: &Json, name: &str) -> Vec<String> {
    match field(v, name) {
        Some(Json::Array(items)) => items.iter().filter_map(|x| x.as_str().map(str::to_string)).collect(),
        _ => Vec::new(),
    }
}

/// Decode a request after checking it is an object.
pub fn request(text: &str) -> Result<Json, String> {
    if text.trim().is_empty() {
        return Err("empty request".to_string());
    }
    let v = serde_json::from_str::<Json>(text).map_err(|e| format!("bad JSON: {e}"))?;
    if !v.is_object() {
        return Err("a request must be a JSON object".to_string());
    }
    Ok(v)
}
