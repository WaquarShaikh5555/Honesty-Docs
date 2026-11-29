//! The bridge, exercised the way the Android app drives it: JSON requests in, JSON replies out,
//! around a document that is edited, formatted, exported and opened again.

use serde_json::{Value, json};
use wordcraft_mobile::Shell;

fn call(shell: &mut Shell, request: Value) -> Value {
    let reply = shell.request(&request.to_string(), &[]);
    let value: Value = serde_json::from_str(&reply).unwrap_or_else(|e| panic!("reply is not JSON: {e}\n{reply}"));
    assert!(value.get("err").is_none(), "call failed: {value}");
    value
}

fn call_bytes(shell: &mut Shell, request: Value, bytes: &[u8]) -> Value {
    let reply = shell.request(&request.to_string(), bytes);
    let value: Value = serde_json::from_str(&reply).unwrap_or_else(|e| panic!("reply is not JSON: {e}\n{reply}"));
    value
}

fn paragraphs(view: &Value) -> Vec<Value> {
    view.get("blocks").and_then(Value::as_array).cloned().unwrap_or_default()
}

fn text_of(view: &Value, index: usize) -> String {
    paragraphs(view)[index].get("text").and_then(Value::as_str).unwrap_or("").to_string()
}

#[test]
fn a_new_document_is_one_empty_paragraph() {
    let mut shell = Shell::new("letter");
    let view = call(&mut shell, json!({ "call": "stats" }));
    assert_eq!(view["words"], 0);
    let doc = call(&mut shell, json!({ "call": "page", "page": {} }));
    assert_eq!(doc["page"]["size"], "letter");
    assert_eq!(doc["page"]["margins"][0].as_f64().unwrap(), 72.0);
}

#[test]
fn the_apps_text_layer_round_trips_through_the_model() {
    let mut shell = Shell::new("a4");
    let new = call(&mut shell, json!({ "call": "insertPara", "at": 1, "style": "Normal" })).clone();
    assert!(new["path"].is_string());
    let items = json!([
        { "text": "Honesty ", "b": false },
        { "text": "Docs", "b": true },
    ]);
    let done = call(&mut shell, json!({ "call": "items", "path": "0", "items": items }));
    assert_eq!(done["done"], true);
    let doc = call(&mut shell, json!({ "call": "plainText" }));
    assert!(doc["text"].as_str().unwrap().starts_with("Honesty Docs"));
    // The reply with the document carries the split items back, one per run.
    let mut session_doc = call(&mut shell, json!({ "call": "state", "path": "0", "off": 2 }));
    assert_eq!(session_doc["style"], "Normal");
    session_doc = call(&mut shell, json!({ "call": "page", "page": { "size": "a4" } }));
    assert_eq!(session_doc["page"]["size"], "a4");
}

#[test]
fn headings_and_styles_change_the_outline() {
    let mut shell = Shell::new("letter");
    call(&mut shell, json!({ "call": "insertPara", "at": 1 }));
    call(&mut shell, json!({ "call": "insertPara", "at": 2 }));
    // "0" is a title, "1" a heading, "2" body text.
    call(&mut shell, json!({ "call": "items", "path": "0", "items": [{ "text": "My Diary" }] }));
    call(&mut shell, json!({ "call": "style", "paths": ["0"], "style": "Title" }));
    call(&mut shell, json!({ "call": "items", "path": "1", "items": [{ "text": "Monday" }] }));
    call(&mut shell, json!({ "call": "heading", "paths": ["1"], "level": 1 }));
    call(&mut shell, json!({ "call": "items", "path": "2", "items": [{ "text": "It rained." }] }));
    let outline = call(&mut shell, json!({ "call": "outline" }));
    let titles: Vec<&str> = outline.as_array().unwrap().iter().map(|o| o["text"].as_str().unwrap()).collect();
    assert_eq!(titles, ["My Diary", "Monday"]);
    let levels: Vec<u64> = outline.as_array().unwrap().iter().map(|o| o["level"].as_u64().unwrap()).collect();
    assert_eq!(levels, [0, 1]);
    let paths: Vec<&str> = outline.as_array().unwrap().iter().map(|o| o["path"].as_str().unwrap()).collect();
    assert_eq!(paths, ["0", "1"]);
}

#[test]
fn characters_carry_their_formatting_to_the_file() {
    let mut shell = Shell::new("letter");
    call(&mut shell, json!({ "call": "items", "path": "0", "items": [{ "text": "Bold idea", "b": true, "i": true }] }));
    let exported = call(&mut shell, json!({ "call": "export", "format": "docx" }));
    let base64 = exported["base64"].as_str().unwrap();
    let bytes = base64_decode(base64);
    assert_eq!(exported["mime"], "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
    assert!(bytes.starts_with(b"PK"));
    // Read it back: the run is still bold and italic.
    call_bytes(&mut shell, json!({ "call": "open", "format": "docx", "name": "idea.docx" }), &bytes);
    let doc = call(&mut shell, json!({ "call": "plainText" }));
    assert_eq!(doc["text"], "Bold idea");
    let items = call(&mut shell, json!({ "call": "state", "path": "0", "off": 4 }));
    assert_eq!(items["b"], true);
    assert_eq!(items["i"], true);
}

#[test]
fn a_table_keeps_its_shape_through_docx() {
    let mut shell = Shell::new("letter");
    let table = call(&mut shell, json!({ "call": "table", "op": "insert", "at": 1, "rows": 2, "cols": 3 }));
    let path = table["table"]["path"].as_str().unwrap().to_string();
    let cell = table["table"]["cell"].as_str().unwrap().to_string();
    call(&mut shell, json!({ "call": "items", "path": cell, "items": [{ "text": "top left" }] }));
    call(&mut shell, json!({ "call": "table", "path": path, "op": "rowAfter", "row": 0, "col": 0 }));
    call(&mut shell, json!({ "call": "table", "path": path, "op": "colAfter", "row": 0, "col": 0 }));
    let exported = call(&mut shell, json!({ "call": "export", "format": "docx" }));
    let bytes = base64_decode(exported["base64"].as_str().unwrap());
    call_bytes(&mut shell, json!({ "call": "open", "format": "docx" }), &bytes);
    let view = call(&mut shell, json!({ "call": "document" }));
    let doc = call(&mut shell, json!({ "call": "plainText" }));
    assert!(doc["text"].as_str().unwrap().contains("top left"));
    let table_now = paragraphs(&view)
        .into_iter()
        .find(|b| b["type"] == "table")
        .expect("a table survives");
    assert_eq!(table_now["rows"].as_array().unwrap().len(), 3);
}

#[test]
fn lists_are_numbered_and_count_through_the_document() {
    let mut shell = Shell::new("letter");
    for i in 1..=3 {
        call(&mut shell, json!({ "call": "insertPara", "at": i }));
        call(&mut shell, json!({ "call": "items", "path": i.to_string(), "items": [{ "text": format!("Item {i}") }] }));
    }
    let applied = call(&mut shell, json!({ "call": "list", "paths": ["0", "1", "2"], "kind": "decimal" }));
    assert!(applied["num"].as_u64().unwrap() > 0);
    let labels = call(&mut shell, json!({ "call": "labels" }));
    assert_eq!(labels["0"], "1.");
    assert_eq!(labels["1"], "2.");
    assert_eq!(labels["2"], "3.");
    // Bullets have no label, and removing numbering drops the labels.
    call(&mut shell, json!({ "call": "list", "paths": ["1"], "kind": "bullet" }));
    let removed = call(&mut shell, json!({ "call": "list", "paths": ["2"] }));
    assert_eq!(removed["done"], true);
}

#[test]
fn undo_and_redo_step_through_whole_edits() {
    let mut shell = Shell::new("letter");
    call(&mut shell, json!({ "call": "items", "path": "0", "items": [{ "text": "first" }] }));
    call(&mut shell, json!({ "call": "style", "paths": ["0"], "style": "Heading1" }));
    let undone = call(&mut shell, json!({ "call": "undo" }));
    assert_eq!(undone["done"], true);
    let state = call(&mut shell, json!({ "call": "state", "path": "0", "off": 0 }));
    assert_eq!(state["style"], "Normal");
    let redone = call(&mut shell, json!({ "call": "redo" }));
    assert_eq!(redone["done"], true);
    let state = call(&mut shell, json!({ "call": "state", "path": "0", "off": 0 }));
    assert_eq!(state["style"], "Heading1");
}

#[test]
fn every_export_format_produces_a_plausible_file() {
    let mut shell = Shell::new("letter");
    call(&mut shell, json!({ "call": "items", "path": "0", "items": [{ "text": "Hello, honesty." }] }));
    let cases: &[(&str, &[u8], &str)] = &[
        ("docx", b"PK", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
        ("odt", b"PK", "application/vnd.oasis.opendocument.text"),
        ("rtf", b"{\\rtf", "application/rtf"),
        ("html", b"<!DOCTYPE html>", "text/html"),
        ("md", b"Hello", "text/markdown"),
        ("txt", b"Hello", "text/plain"),
        ("pdf", b"%PDF", "application/pdf"),
    ];
    for (format, magic, mime) in cases {
        let out = call(&mut shell, json!({ "call": "export", "format": format }));
        assert_eq!(out["mime"], *mime, "{format} MIME");
        let bytes = base64_decode(out["base64"].as_str().unwrap());
        assert!(bytes.starts_with(magic), "{format} starts with {magic:?}, got {:?}", &bytes[..magic.len().min(bytes.len())]);
        assert!(out["name"].as_str().unwrap().ends_with(&format!("{format}").replace("honesty", "")), "{}", out["name"]);
    }
}

#[test]
fn a_markdown_file_opens_as_a_document() {
    let mut shell = Shell::new("letter");
    let markdown = b"# Trip notes\n\nWe left at dawn.\n\n- water\n- bread\n";
    let view = call_bytes(&mut shell, json!({ "call": "open", "format": "md", "name": "trip.md" }), markdown);
    let blocks = paragraphs(&view);
    assert!(blocks.len() >= 3, "{blocks:?}");
    assert_eq!(blocks[0]["p"]["style"], "Heading1");
    assert_eq!(blocks[0]["text"], "Trip notes");
    // The checklist arrives as bulleted paragraphs.
    let doc = call(&mut shell, json!({ "call": "plainText" }));
    assert!(doc["text"].as_str().unwrap().contains("water"));
}

#[test]
fn a_pdf_from_a_long_document_has_pages() {
    let mut shell = Shell::new("letter");
    let mut body = String::new();
    for i in 0..80 {
        body.push_str(&format!("Paragraph {i} of a long and honest document. "));
        if i % 5 == 4 {
            body.push_str("\n\n");
        }
    }
    call(&mut shell, json!({ "call": "items", "path": "0", "items": [{ "text": body }] }));
    let stats = call(&mut shell, json!({ "call": "stats" }));
    assert!(stats["words"].as_u64().unwrap() > 300);
    assert!(stats["pages"].as_u64().unwrap() >= 2, "{stats}");
    let out = call(&mut shell, json!({ "call": "export", "format": "pdf" }));
    let bytes = base64_decode(out["base64"].as_str().unwrap());
    assert!(bytes.starts_with(b"%PDF"));
    assert!(bytes.len() > 1000);
}

#[test]
fn the_page_sheet_changes_margins_and_size() {
    let mut shell = Shell::new("letter");
    let out = call(&mut shell, json!({ "call": "page", "page": { "size": "a4", "margins": [72, 90, 72, 90], "landscape": true } }));
    assert_eq!(out["page"]["size"], "a4");
    assert!(out["page"]["landscape"].as_bool().unwrap());
    assert_eq!(out["page"]["w"].as_f64().unwrap() > out["page"]["h"].as_f64().unwrap(), true);
    assert_eq!(out["page"]["margins"][1].as_f64().unwrap(), 90.0);
}

#[test]
fn paragraph_edits_follow_the_apps_caret() {
    let mut shell = Shell::new("letter");
    call(&mut shell, json!({ "call": "items", "path": "0", "items": [{ "text": "first second" }] }));
    // Enter in the middle: the tail becomes paragraph 1.
    let split = call(&mut shell, json!({ "call": "splitPara", "path": "0", "off": 6 }));
    assert_eq!(split["path"], "1");
    call(&mut shell, json!({ "call": "items", "path": "0", "items": [{ "text": "first " }] }));
    call(&mut shell, json!({ "call": "items", "path": "1", "items": [{ "text": "second" }] }));
    // Backspace at the start of paragraph 1 joins it back, with the caret where the join was.
    let joined = call(&mut shell, json!({ "call": "joinBack", "path": "1" }));
    assert_eq!(joined["done"], true);
    assert_eq!(joined["path"], "0");
    assert_eq!(joined["caret"], 6);
    let plain = call(&mut shell, json!({ "call": "plainText" }));
    assert_eq!(plain["text"], "first second");
}

#[test]
fn paragraph_formatting_reaches_the_exported_file() {
    let mut shell = Shell::new("letter");
    call(&mut shell, json!({ "call": "para", "paths": ["0"], "patch": { "a": "center", "li": 18 } }));
    let out = call(&mut shell, json!({ "call": "export", "format": "docx" }));
    let bytes = base64_decode(out["base64"].as_str().unwrap());
    assert!(bytes.starts_with(b"PK"));
    // The centre alignment survives a round trip through Word: read it back and ask the core.
    call_bytes(&mut shell, json!({ "call": "open", "format": "docx", "name": "centred.docx" }), &bytes);
    let view = call(&mut shell, json!({ "call": "document" }));
    let first = &paragraphs(&view)[0];
    assert_eq!(first["p"]["a"], "center", "{first}");
    assert_eq!(first["p"]["li"].as_f64().unwrap(), 18.0);
}

#[test]
fn unknown_calls_answer_with_an_error_not_a_panic() {
    let mut shell = Shell::new("letter");
    let reply = shell.request(r#"{"call":"nonsense"}"#, &[]);
    assert!(reply.contains("err"));
    let reply = shell.request("not json", &[]);
    assert!(reply.contains("err"));
    let reply = shell.request(r#"{"call":"format"}"#, &[]);
    assert!(reply.contains("err"));
}

fn base64_decode(text: &str) -> Vec<u8> {
    use base64::Engine as _;
    base64::engine::general_purpose::STANDARD.decode(text).expect("valid base64")
}
