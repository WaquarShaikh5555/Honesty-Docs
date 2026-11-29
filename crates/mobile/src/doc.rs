//! Document-level operations: page setup, properties, statistics and the structural edits the
//! app's list rebuilds go through (splitting, joining, inserting and merging paragraphs,
//! inserting and changing tables).

use serde_json::json;
use wordcraft_doc::block::Block;
use wordcraft_doc::para::Paragraph;
use wordcraft_doc::props::CharProps;
use wordcraft_doc::table::{Cell, Row, Table};
use wordcraft_doc::{Path, StoryRef, para_block};

use crate::model::{Model, heading_level, heading_style, list_kind_from, para_with};
use crate::value::{Json, field, int_of, level_of, num_of, s, str_of, truth};

/// The document's page setup as the wire format states it.
pub fn set_page(model: &mut Model, page: &Json) -> Json {
    model.set_page(page);
    model.to_json().get("page").cloned().unwrap_or(Json::Null)
}

/// Set the document's title and author (title page and export metadata).
pub fn set_properties(model: &mut Model, props: &Json) {
    if let Some(v) = str_of(props, "title") {
        model.doc.core.title = v.to_string();
    }
    if let Some(v) = str_of(props, "author") {
        model.doc.core.author = v.to_string();
    }
    if let Some(v) = str_of(props, "subject") {
        model.doc.core.subject = v.to_string();
    }
    if let Some(v) = str_of(props, "keywords") {
        model.doc.core.keywords = v.to_string();
    }
}

/// Statistics for the status bar ("312 words · 1,842 characters · 2 pages").
pub fn stats(model: &Model) -> Json {
    let doc = &model.doc;
    let text = doc.plain_text(StoryRef::Body);
    let chars = text.chars().count();
    let chars_no_spaces = text.chars().filter(|c| !c.is_whitespace()).count();
    json!({
        "words": doc.word_count(),
        "chars": chars,
        "charsNoSpaces": chars_no_spaces,
        "paragraphs": doc.paragraph_count(),
        "pages": pages(model),
        "readMinutes": std::cmp::max(1, doc.word_count() / 200),
        "canUndo": false,
    })
}

/// Page count, from the real pagination (PDF export reuses the same layout).
pub fn pages(model: &Model) -> usize {
    crate::layout::page_count(&model.doc)
}

/// Where a paragraph sits relative to its siblings, for the caret's "New paragraph" and Delete.
pub fn block_at(model: &Model, path: &str) -> Json {
    match crate::model::parse_path(path).and_then(|p| model.doc.block(StoryRef::Body, &p)) {
        Some(Block::Para(p)) => json!({ "type": "para", "text": p.text.len() }),
        Some(Block::Table(t)) => json!({ "type": "table", "rows": t.rows.len() }),
        None => Json::Null,
    }
}

fn container_len(model: &Model, path: &Path) -> Option<usize> {
    model.doc.container(StoryRef::Body, &Path(path.parent().to_vec())).map(Vec::len)
}

fn container_mut<'a>(model: &'a mut Model, path: &Path) -> Option<&'a mut wordcraft_doc::Blocks> {
    model.doc.container_mut(StoryRef::Body, &Path(path.parent().to_vec())).ok()
}

/// Insert a paragraph before block index `at` (`at == -1` appends). Returns the new path.
pub fn insert_para(model: &mut Model, at: i64, style: &str, text: &str, parent: Option<&str>) -> Option<String> {
    let prefix: Vec<u32> = match parent {
        Some(p) => crate::model::parse_path(p)?.0,
        None => Vec::new(),
    };
    let len = model.doc.container(StoryRef::Body, &Path(prefix.clone()))?.len();
    let index = if at < 0 { len } else { (at as usize).min(len) };
    let mut path = Path(prefix);
    path.0.push(u32::try_from(index).ok()?);
    let p = para_with(style, text);
    model.doc.insert_block(StoryRef::Body, &path, Block::Para(p)).ok()?;
    Some(path.0.iter().map(u32::to_string).collect::<Vec<_>>().join("."))
}

/// Split the paragraph at `path` at byte `off`; returns the new paragraph's path.
pub fn split_para(model: &mut Model, path: &str, off: usize) -> Option<String> {
    let p = crate::model::parse_path(path)?;
    let off = model.doc.para(StoryRef::Body, &p)?.clamp(off);
    let pos = wordcraft_doc::Pos { story: StoryRef::Body, path: p.clone(), off };
    let tail = model.doc.split_paragraph(&pos).ok()?;
    Some(tail.path.0.iter().map(u32::to_string).collect::<Vec<_>>().join("."))
}

/// Join paragraph `path` into the paragraph before it (`Backspace` at the paragraph start).
/// Returns the joined paragraph's path and the caret offset where the join happened.
pub fn join_back(model: &mut Model, path: &str) -> Option<Json> {
    let p = crate::model::parse_path(path)?;
    let prev = model.doc.prev_para(StoryRef::Body, &p)?;
    if prev.parent() != p.parent() {
        // The previous paragraph is outside this container (end of a cell or of the body):
        // nothing to join with.
        return None;
    }
    let tail = model.doc.para(StoryRef::Body, &p)?.clone();
    let head_len = model.doc.para(StoryRef::Body, &prev)?.len();
    {
        let head = model.doc.para_mut(StoryRef::Body, &prev).ok()?;
        head.append(tail);
    }
    model.doc.remove_block(StoryRef::Body, &p).ok()?;
    Some(json!({ "path": prev.0.iter().map(u32::to_string).collect::<Vec<_>>().join("."), "caret": head_len }))
}

/// Remove a block (an empty paragraph deleted at the start of a cell or of the body), unless
/// it is the document's only paragraph.
pub fn remove_para(model: &mut Model, path: &str) -> bool {
    let Some(p) = crate::model::parse_path(path) else { return false };
    let Some(len) = container_len(model, &p) else { return false };
    if len <= 1 {
        // Keep one paragraph in a cell and in the body, as Word does.
        if p.0.len() == 1 {
            return false;
        }
    }
    model.doc.remove_block(StoryRef::Body, &p).is_ok()
}

/// The paragraphs a table insert or delete works on, as the app's list sees them.
fn cell_len(t: &Table) -> usize {
    t.rows.iter().map(|r| r.cells.len()).max().unwrap_or(0)
}

/// Insert a table at body index `at`; returns its path and the path of its first cell's
/// paragraph.
pub fn insert_table(model: &mut Model, at: i64, rows: usize, cols: usize, parent: Option<&str>) -> Option<Json> {
    let (rows, cols) = (rows.clamp(1, 63), cols.clamp(1, 20));
    let prefix: Vec<u32> = match parent {
        Some(p) => crate::model::parse_path(p)?.0,
        None => Vec::new(),
    };
    let len = model.doc.container(StoryRef::Body, &Path(prefix.clone()))?.len();
    let index = if at < 0 { len } else { (at as usize).min(len) };
    let sect = model.doc.last_section.clone();
    let avail = sect.page_w - sect.margin_left - sect.margin_right;
    let width = avail.max(144.0) / cols as f32;
    let mut path = Path(prefix);
    path.0.push(u32::try_from(index).ok()?);
    let mut table = Table { grid: vec![width; cols], rows: Vec::new(), ..Default::default() };
    for _ in 0..rows {
        let cells = (0..cols).map(|_| Cell::empty()).collect();
        table.rows.push(Row { cells, ..Default::default() });
    }
    model.doc.insert_block(StoryRef::Body, &path, Block::Table(table)).ok()?;
    let base = path.0.iter().map(u32::to_string).collect::<Vec<_>>().join(".");
    Some(json!({ "path": base, "cell": format!("{base}.0.0.0") }))
}

/// A table by path.
fn table_mut<'a>(model: &'a mut Model, path: &str) -> Option<&'a mut Table> {
    let p = crate::model::parse_path(path)?;
    match model.doc.block_mut(StoryRef::Body, &p)? {
        Block::Table(t) => Some(t),
        Block::Para(_) => None,
    }
}

/// Operations on the table at `path` (from the table toolbar).
pub fn table_op(model: &mut Model, path: &str, row: usize, col: usize, op: &str) -> Option<Json> {
    let cols = {
        let t = table_mut(model, path)?;
        cell_len(t)
    };
    match op {
        "rowAfter" | "rowBefore" => {
            let t = table_mut(model, path)?;
            let at = if op == "rowAfter" { (row + 1).min(t.rows.len()) } else { row.min(t.rows.len()) };
            let cells = (0..cols).map(|_| Cell::empty()).collect();
            t.rows.insert(at, Row { cells, ..Default::default() });
            Some(json!({ "row": at, "col": col }))
        }
        "colAfter" | "colBefore" => {
            let t = table_mut(model, path)?;
            let at = if op == "colAfter" { (col + 1).min(cols) } else { col.min(cols) };
            let width = t.grid.get(col).copied().unwrap_or(96.0);
            for r in &mut t.rows {
                if at <= r.cells.len() {
                    r.cells.insert(at, Cell::empty());
                } else {
                    r.cells.push(Cell::empty());
                }
            }
            if at <= t.grid.len() {
                t.grid.insert(at, width);
            }
            Some(json!({ "row": row, "col": at }))
        }
        "deleteRow" => {
            let t = table_mut(model, path)?;
            if t.rows.len() <= 1 {
                return None;
            }
            if row < t.rows.len() {
                t.rows.remove(row);
            }
            Some(json!({ "row": row.min(t.rows.len().saturating_sub(1)), "col": col }))
        }
        "deleteCol" => {
            let t = table_mut(model, path)?;
            if cols <= 1 {
                return None;
            }
            for r in &mut t.rows {
                if col < r.cells.len() {
                    r.cells.remove(col);
                }
            }
            if col < t.grid.len() {
                t.grid.remove(col);
            }
            Some(json!({ "row": row, "col": col.min(cols.saturating_sub(2)) }))
        }
        "header" => {
            let t = table_mut(model, path)?;
            let Some(r) = t.rows.get_mut(row) else { return None };
            r.props.header = !r.props.header;
            Some(json!({ "header": r.props.header }))
        }
        "shade" => None,
        _ => None,
    }
}

/// Shade the cell at `row`/`col` of the table at `path` (`null` clears it).
pub fn shade_cell(model: &mut Model, path: &str, row: usize, col: usize, color: Option<&str>) -> bool {
    let Some(t) = table_mut(model, path) else { return false };
    let Some(r) = t.rows.get_mut(row) else { return false };
    let Some(c) = r.cells.get_mut(col) else { return false };
    c.props.shading = color.and_then(wordcraft_doc::props::Rgb::parse);
    true
}

/// The words of the paragraph at `path` and of the selection, for the status bar.
pub fn selection_words(model: &Model, paths: &[String]) -> Json {
    let mut words = 0;
    let mut chars = 0;
    for path in paths {
        if let Some(p) = model.paragraph(path) {
            words += wordcraft_doc::count_words(&p.text);
            chars += p.text.chars().count();
        }
    }
    json!({ "words": words, "chars": chars })
}

/// A paragraph style id for a heading level, for the heading buttons.
pub fn set_heading(model: &mut Model, path: &str, level: u8) -> bool {
    if level > 6 {
        return false;
    }
    let Some(p) = model.paragraph_mut(path) else { return false };
    let style = heading_style(level);
    p.props.style = if style == "Normal" { None } else { Some(style.to_string()) };
    p.touch();
    heading_level(style) == level
}

/// Apply a list kind to paragraphs: 0 starts a new list, or an existing list id continues it;
/// a `null` kind removes numbering.
pub fn apply_list(model: &mut Model, paths: &[String], kind: Option<&str>, level: u8, num: u32) -> Option<u32> {
    let num = match kind {
        Some(kind) => {
            let list = list_kind_from(kind)?;
            if num != 0 && model.doc.numbering.num(num).is_some() {
                num
            } else {
                let mut numbering = (*model.doc.numbering).clone();
                let id = numbering.add_list(list);
                model.doc.numbering = std::sync::Arc::new(numbering);
                id
            }
        }
        None => 0,
    };
    for path in paths {
        let Some(p) = model.paragraph_mut(path) else { continue };
        if kind.is_some() {
            p.props.numbering = Some(wordcraft_doc::props::NumRef { num, level: level.min(8) });
            p.props.list_item = Some(level.min(8));
        } else {
            // Explicitly off: numbering 0 removes numbering an inherited style sets.
            p.props.numbering = Some(wordcraft_doc::props::NumRef { num: 0, level: 0 });
            p.props.list_item = None;
        }
        p.touch();
    }
    Some(num)
}

/// Set a paragraph's indent level inside a list (Tab / Shift+Tab on a list item).
pub fn set_list_level(model: &mut Model, path: &str, delta: i8) -> Option<u8> {
    let p = model.paragraph_mut(path)?;
    let nr = p.props.numbering.or_else(|| model.doc.styles.resolve_para(&p.props).numbering)?;
    if nr.num == 0 {
        return None;
    }
    let level = (i16::from(nr.level) + i16::from(delta)).clamp(0, 8) as u8;
    p.props.numbering = Some(wordcraft_doc::props::NumRef { num: nr.num, level });
    p.props.list_item = Some(level);
    p.touch();
    Some(level)
}

/// A paragraph's plain text and formatting, for the document outline.
pub fn outline(model: &Model) -> Json {
    let mut items = Vec::new();
    for path in model.paragraph_paths() {
        let Some(p) = model.paragraph(path) else { continue };
        let style = p.props.style.clone().unwrap_or_else(|| "Normal".to_string());
        let level = heading_level(&style);
        let muted = style == "Title";
        if level == 0 && !muted {
            continue;
        }
        if !muted && p.text.trim().is_empty() {
            continue;
        }
        items.push(json!({
            "path": path,
            "level": level,
            "title": style,
            "text": p.text.trim(),
        }));
    }
    Json::Array(items)
}

/// The page setup panel's current values.
pub fn page_info(model: &Model) -> Json {
    let sect = &model.doc.last_section;
    json!({
        "size": crate::model::page_name(sect.page_w, sect.page_h),
        "w": sect.page_w,
        "h": sect.page_h,
        "landscape": sect.landscape,
        "margins": [sect.margin_top, sect.margin_right, sect.margin_bottom, sect.margin_left],
        "gutter": sect.gutter,
    })
}

/// Read the common fields of a paragraph patch that a structural edit needs.
pub fn style_of(patch: &Json) -> String {
    str_of(patch, "style").unwrap_or("Normal").to_string()
}

/// A patch from the wire for a paragraph's direct properties.
pub fn apply_patch(model: &mut Model, paths: &[String], patch: &Json) -> bool {
    let mut any = false;
    for path in paths {
        if let Some(p) = model.paragraph_mut(path) {
            crate::model::apply_para_patch(&mut p.props, patch);
            p.touch();
            any = true;
        }
    }
    any
}

/// The character formatting of a paragraph's first run (what the cursor at offset 0 inherits).
pub fn run_props_at(p: &Paragraph, off: usize) -> CharProps {
    p.props_at(p.clamp(off)).clone()
}

/// Keep a table's rows `cols` wide (after a paste or import wrote a ragged grid).
pub fn fill_ragged(t: &mut Table) {
    let cols = cell_len(t);
    for r in &mut t.rows {
        while r.cells.len() < cols {
            r.cells.push(Cell::empty());
        }
    }
    if t.grid.len() < cols {
        let width = t.grid.last().copied().unwrap_or(96.0);
        while t.grid.len() < cols {
            t.grid.push(width);
        }
    }
}

/// Cell shading for the table panel.
pub fn cell_shading(model: &Model, path: &str, row: usize, col: usize) -> Option<String> {
    let p = crate::model::parse_path(path)?;
    let Some(Block::Table(t)) = model.doc.block(StoryRef::Body, &p) else { return None };
    let c = t.rows.get(row)?.cells.get(col)?;
    Some(c.props.shading.map(|c| format!("#{}", c.hex())).unwrap_or_default())
}

/// `field`, `num_of`, `int_of`, `truth`, `level_of` and `s` are used above; keep the imports
/// honest for the smaller helpers the sibling modules borrow from here.
#[allow(dead_code)]
fn _helpers(v: &Json) {
    let _ = (field(v, "x"), num_of(v, "x"), int_of(v, "x"), truth(None), level_of(v, "level"), s(""));
}
