//! The bridge's entry points: one `apply` request per user action, plus the file calls.
//!
//! Every request is a JSON object with a `call` name (see `docs/mobile-bridge.md`). The app
//! keeps one [`Model`] per open document and sends edits as commands; each command answers with
//! what changed (`{"done": true, "paths": [...]}` or a fresh document view), so the app never
//! has to guess what a Word feature did to the paragraph tree.

use serde_json::json;

use crate::export;
use crate::format;
use crate::import;
use crate::model::{Model, catalog_json};
use crate::value::{Json, field, int_of, level_of, str_of, truth};

/// What a request needs from the session: the model and whether the caller wants the whole
/// document back with the reply.
pub struct Session<'a> {
    pub model: &'a mut Model,
    pub want_document: bool,
}

/// Apply a command to the model; `reply` is the result value the app reads.
pub fn apply_command(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let call = str_of(p, "call").unwrap_or("").to_string();
    let checkpoint = matches!(
        call.as_str(),
        "format"
            | "para"
            | "style"
            | "list"
            | "clear"
            | "insertPara"
            | "deletePara"
            | "splitPara"
            | "joinBack"
            | "table"
            | "page"
            | "shadeCell"
            | "borders"
            | "items"
            | "heading"
    );
    if checkpoint {
        session.model.checkpoint();
    }
    let result = match call.as_str() {
        "format" => cmd_format(session, p),
        "para" => cmd_para(session, p),
        "style" => cmd_style(session, p),
        "list" => cmd_list(session, p),
        "clear" => cmd_clear(session, p),
        "state" => cmd_state(session, p),
        "insertPara" => cmd_insert_para(session, p),
        "deletePara" => cmd_delete_para(session, p),
        "splitPara" => cmd_split_para(session, p),
        "joinBack" => cmd_join_back(session, p),
        "table" => cmd_table(session, p),
        "page" => cmd_page(session, p),
        "shadeCell" => cmd_shade_cell(session, p),
        "borders" => cmd_borders(session, p),
        "items" => cmd_items(session, p),
        "heading" => cmd_heading(session, p),
        "undo" => Ok(json!({ "done": session.model.undo(), "undo": true })),
        "redo" => Ok(json!({ "done": session.model.redo(), "redo": true })),
        "setPage" => {
            session.model.set_page(p);
            Ok(json!({ "done": true, "page": crate::doc::page_info(session.model) }))
        }
        "stats" => Ok(crate::doc::stats(session.model)),
        "outline" => {
            Ok(crate::doc::outline(session.model))
        }
        "labels" => Ok(Json::Object(crate::model::list_labels(&session.model.doc).into_iter().map(|(k, v)| (k, Json::String(v))).collect())),
        "catalog" => Ok(catalog_json(&session.model.doc)),
        "properties" => {
            crate::doc::set_properties(session.model, p);
            Ok(json!({ "done": true }))
        }
        "plainText" => Ok(json!({ "text": session.model.plain_text() })),
        other => Err(format!("unknown call `{other}`")),
    };
    let mut reply = result?;
    if let Some(o) = reply.as_object_mut() {
        if session.want_document || p.get("withDocument").is_some_and(|v| truth(Some(v))) {
            o.insert("document".into(), session.model.to_json());
        }
        if checkpoint {
            o.insert("canUndo".into(), Json::Bool(true));
        }
    }
    Ok(reply)
}

fn paths(p: &Json) -> Vec<String> {
    crate::value::strings_of(p, "paths")
}

fn cmd_format(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let Some(from) = field(p, "from") else { return Err("missing `from`".into()) };
    let Some(to) = field(p, "to") else { return Err("missing `to`".into()) };
    let Some(patch) = field(p, "patch") else { return Err("missing `patch`".into()) };
    let done = format::char_patch(session.model, from, to, patch);
    Ok(json!({ "done": done }))
}

fn cmd_para(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let Some(patch) = field(p, "patch") else { return Err("missing `patch`".into()) };
    let done = format::par_patch(session.model, &paths(p), patch);
    Ok(json!({ "done": done }))
}

fn cmd_style(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let Some(style) = str_of(p, "style") else { return Err("missing `style`".into()) };
    let done = format::par_patch(session.model, &paths(p), &json!({ "style": style }));
    Ok(json!({ "done": done, "style": style }))
}

fn cmd_list(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let list = paths(p);
    let kind = str_of(p, "kind");
    let level = level_of(p, "level");
    let num = int_of(p, "num").unwrap_or(0).max(0) as u32;
    let id = crate::doc::apply_list(session.model, &list, kind, level, num);
    Ok(json!({ "done": id.is_some(), "num": id.unwrap_or(0) }))
}

fn cmd_clear(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let done = format::clear(session.model, &paths(p));
    Ok(json!({ "done": done }))
}

fn cmd_state(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let path = str_of(p, "path").ok_or("missing `path`")?;
    let off = int_of(p, "off").unwrap_or(0).max(0) as usize;
    let start = int_of(p, "start").map(|v| v.max(0) as usize);
    let end = int_of(p, "end").map(|v| v.max(0) as usize);
    Ok(format::state_at(session.model, path, off, start, end))
}

fn cmd_insert_para(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let at = int_of(p, "at").unwrap_or(-1);
    let style = str_of(p, "style").unwrap_or("Normal");
    let text = str_of(p, "text").unwrap_or("");
    let path = crate::doc::insert_para(session.model, at, style, text, str_of(p, "parent"))
        .ok_or("cannot insert a paragraph there")?;
    Ok(json!({ "done": true, "path": path }))
}

fn cmd_delete_para(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let path = str_of(p, "path").ok_or("missing `path`")?;
    Ok(json!({ "done": crate::doc::remove_para(session.model, path) }))
}

fn cmd_split_para(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let path = str_of(p, "path").ok_or("missing `path`")?;
    let off = int_of(p, "off").unwrap_or(0).max(0) as usize;
    let new = crate::doc::split_para(session.model, path, off).ok_or("cannot split there")?;
    Ok(json!({ "done": true, "path": new }))
}

fn cmd_join_back(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let path = str_of(p, "path").ok_or("missing `path`")?;
    match crate::doc::join_back(session.model, path) {
        Some(v) => Ok(v),
        None => Ok(json!({ "done": false })),
    }
}

fn cmd_table(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let op = str_of(p, "op").unwrap_or("");
    if op == "insert" {
        let at = int_of(p, "at").unwrap_or(-1);
        let rows = int_of(p, "rows").unwrap_or(3).max(1) as usize;
        let cols = int_of(p, "cols").unwrap_or(3).max(1) as usize;
        let v = crate::doc::insert_table(session.model, at, rows, cols, str_of(p, "parent")).ok_or("cannot insert a table there")?;
        return Ok(json!({ "done": true, "table": v }));
    }
    let path = str_of(p, "path").ok_or("missing `path`")?;
    let row = int_of(p, "row").unwrap_or(0).max(0) as usize;
    let col = int_of(p, "col").unwrap_or(0).max(0) as usize;
    match crate::doc::table_op(session.model, path, row, col, op) {
        Some(v) => Ok(json!({ "done": true, "cell": v })),
        None => Ok(json!({ "done": false })),
    }
}

fn cmd_page(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let page = field(p, "page").cloned().unwrap_or(Json::Null);
    session.model.set_page(&page);
    Ok(json!({ "done": true, "page": crate::doc::page_info(session.model) }))
}

fn cmd_shade_cell(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let path = str_of(p, "path").ok_or("missing `path`")?;
    let row = int_of(p, "row").unwrap_or(0).max(0) as usize;
    let col = int_of(p, "col").unwrap_or(0).max(0) as usize;
    let color = str_of(p, "color");
    Ok(json!({ "done": crate::doc::shade_cell(session.model, path, row, col, color) }))
}

fn cmd_borders(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let kind = str_of(p, "kind").unwrap_or("box");
    let done = export::set_borders(session.model, &paths(p), kind);
    if let Some(color) = str_of(p, "shade") {
        export::set_paragraph_shading(session.model, &paths(p), Some(color));
    }
    Ok(json!({ "done": done }))
}

fn cmd_items(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let path = str_of(p, "path").ok_or("missing `path`")?;
    let Some(items) = field(p, "items") else { return Err("missing `items`".into()) };
    Ok(json!({ "done": format::set_items(session.model, path, items) }))
}

fn cmd_heading(session: &mut Session<'_>, p: &Json) -> Result<Json, String> {
    let level = level_of(p, "level");
    let mut done = true;
    for path in paths(p) {
        done &= crate::doc::set_heading(session.model, &path, level);
    }
    Ok(json!({ "done": done }))
}
