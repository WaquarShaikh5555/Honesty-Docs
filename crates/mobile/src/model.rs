//! The editor's document: a WordCraft [`Document`] plus the flat view the Android editor draws.
//!
//! The editor works on **linear paragraph paths**: a block at the body's top level has the
//! path `"17"`, and the paragraph at row 2, cell 1, block 0 of a table at `"3"` is `"3.2.1.0"`.
//! Keeping the path in the wire format (rather than an integer handle) means the app's own text
//! model can be rebuilt from a [`Model`] at any time and every request stays valid for as long
//! as the block it names exists.

use std::sync::Arc;

use serde_json::json;
use wordcraft_doc::block::{Block, Blocks};
use wordcraft_doc::document::Document;
use wordcraft_doc::numbering::{Counters, ListKind, NumFormat, Numbering};
use wordcraft_doc::para::{Paragraph, Run};
use wordcraft_doc::props::{Align, CharProps, LineSpacing, ParaProps, Rgb, TextColor, Underline, VertAlign};
use wordcraft_doc::{Path, SectionProps, StoryRef};

use crate::value::{Json, field, int_of, n, num_of, s, str_of, truth};

/// A new one-paragraph document's page, named as the setup panel names it.
pub const PAGE_SIZES: &[(&str, f32, f32)] = &[("letter", 612.0, 792.0), ("a4", 595.0, 842.0), ("legal", 612.0, 1008.0), ("a5", 420.0, 595.0)];

/// One model: the document, its undo history and where it came from.
pub struct Model {
    pub doc: Document,
    /// Whole-document undo steps, oldest first.
    history: Vec<Document>,
    /// Steps undone, for redo.
    redo: Vec<Document>,
    /// The file name this document was opened from or last saved as, if any.
    pub file_name: Option<String>,
}

/// How many undo steps the model keeps.
const MAX_HISTORY: usize = 48;

impl Model {
    /// A new one-paragraph document on the named page (`"letter"`, `"a4"`, `"legal"`, `"a5"`).
    pub fn new(size: &str) -> Model {
        let mut doc = Document::new();
        doc.last_section = page(size);
        Model { doc, history: Vec::new(), redo: Vec::new(), file_name: None }
    }

    pub fn from_document(mut doc: Document) -> Model {
        doc.ensure_nonempty();
        Model { doc, history: Vec::new(), redo: Vec::new(), file_name: None }
    }

    /// Remember the document before a change. Consecutive checkpoints with no change between
    /// them collapse, so the history has one step per edit the user made.
    pub fn checkpoint(&mut self) {
        if self.history.last().is_some_and(|h| h == &self.doc) {
            return;
        }
        self.history.push(self.doc.clone());
        if self.history.len() > MAX_HISTORY {
            self.history.remove(0);
        }
        self.redo.clear();
    }

    pub fn undo(&mut self) -> bool {
        match self.history.pop() {
            Some(d) => {
                self.redo.push(std::mem::replace(&mut self.doc, d));
                true
            }
            None => false,
        }
    }

    pub fn redo(&mut self) -> bool {
        match self.redo.pop() {
            Some(d) => {
                self.history.push(std::mem::replace(&mut self.doc, d));
                true
            }
            None => false,
        }
    }

    /// The wire view of the document: page setup, every block of the body, and counters.
    pub fn to_json(&self) -> Json {
        let sect = &self.doc.last_section;
        let mut out = json!({
            "page": {
                "size": page_name(sect.page_w, sect.page_h),
                "w": n(sect.page_w),
                "h": n(sect.page_h),
                "landscape": sect.landscape,
                "margins": [n(sect.margin_top), n(sect.margin_right), n(sect.margin_bottom), n(sect.margin_left)],
                "gutter": n(sect.gutter),
                "header": n(sect.header),
                "footer": n(sect.footer),
            },
            "title": self.doc.core.title,
            "author": self.doc.core.author,
            "words": self.doc.word_count(),
            "chars": self.doc.plain_text(StoryRef::Body).chars().count(),
            "fileName": self.file_name,
            "canUndo": !self.history.is_empty(),
            "canRedo": !self.redo.is_empty(),
            "blocks": Json::Array(self.doc.body.iter().enumerate().map(|(i, b)| block_json(&self.doc, b, &i.to_string())).collect()),
        });
        if let Some(o) = out.as_object_mut()
            && o.get("fileName").is_some_and(Json::is_null)
        {
            o.remove("fileName");
        }
        out
    }

    /// The plain text of the body, paragraphs on their own lines.
    pub fn plain_text(&self) -> String {
        self.doc.plain_text(StoryRef::Body)
    }

    /// Replace the page setup from a flat `page` object.
    pub fn set_page(&mut self, page: &Json) {
        let mut sect = self.doc.last_section.clone();
        if let Some(size) = str_of(page, "size") {
            let (_, w, h) = PAGE_SIZES.iter().find(|(id, _, _)| *id == size).copied().unwrap_or(PAGE_SIZES[0]);
            sect.page_w = w;
            sect.page_h = h;
            let landscape = truth(field(page, "landscape"));
            sect.landscape = landscape;
            if landscape {
                std::mem::swap(&mut sect.page_w, &mut sect.page_h);
            }
        }
        if let Some(Json::Array(m)) = field(page, "margins") {
            let v: Vec<f32> = m.iter().filter_map(|x| x.as_f64().map(|f| f as f32)).collect();
            if v.len() == 4 {
                sect.margin_top = v[0].max(0.0);
                sect.margin_right = v[1].max(0.0);
                sect.margin_bottom = v[2].max(0.0);
                sect.margin_left = v[3].max(0.0);
            }
        }
        self.doc.last_section = sect;
    }

    /// A paragraph by linear path.
    pub fn paragraph(&self, path: &str) -> Option<&Paragraph> {
        let p = parse_path(path)?;
        self.doc.para(StoryRef::Body, &p)
    }

    /// A mutable paragraph by linear path; `None` (not `Err`) when the path is stale, so a
    /// racing edit from a second document tab is dropped rather than failing the call.
    pub fn paragraph_mut(&mut self, path: &str) -> Option<&mut Paragraph> {
        let p = parse_path(path)?;
        self.doc.para_mut(StoryRef::Body, &p).ok()
    }

    /// Every linear paragraph path in document order.
    pub fn paragraph_paths(&self) -> Vec<String> {
        let mut out = Vec::new();
        for (i, b) in self.doc.body.iter().enumerate() {
            block_paths(b, &i.to_string(), &mut out);
        }
        out
    }

    /// Replace a paragraph's text layer with the app's formatted pieces.
    pub fn set_segments(&mut self, path: &str, segs: &[Seg]) -> bool {
        let Some(p) = self.paragraph_mut(path) else { return false };
        assign_segments(p, segs);
        true
    }

    /// The paragraph's formatted pieces from runs.
    pub fn segments(&self, path: &str) -> Vec<Seg> {
        self.paragraph(path).map(segs_of).unwrap_or_default()
    }
}

/// One formatted piece of a paragraph's text.
#[derive(Clone, Debug, PartialEq)]
pub struct Seg {
    pub text: String,
    pub props: CharProps,
}

/// Set a paragraph's text and runs from pieces, merging neighbours that format the same.
pub fn assign_segments(p: &mut Paragraph, segs: &[Seg]) {
    let mut text = String::new();
    let mut runs: Vec<Run> = Vec::new();
    for seg in segs {
        if seg.text.is_empty() {
            continue;
        }
        text.push_str(&seg.text);
        match runs.last_mut() {
            Some(r) if r.props == seg.props => r.len += seg.text.len(),
            _ => runs.push(Run { len: seg.text.len(), props: seg.props.clone() }),
        }
    }
    p.text = text;
    p.runs = runs;
    p.objects.clear();
    p.touch();
}

fn block_paths(b: &Block, prefix: &str, out: &mut Vec<String>) {
    match b {
        Block::Para(_) => out.push(prefix.to_string()),
        Block::Table(t) => {
            for (ri, row) in t.rows.iter().enumerate() {
                for (ci, cell) in row.cells.iter().enumerate() {
                    for (bi, b) in cell.blocks.iter().enumerate() {
                        block_paths(b, &format!("{prefix}.{ri}.{ci}.{bi}"), out);
                    }
                }
            }
        }
    }
}

/// Read a linear path: block index, then row, cell and block index per table level.
pub fn parse_path(text: &str) -> Option<Path> {
    if text.is_empty() {
        return None;
    }
    let parts: Vec<u32> = text.split('.').map(|p| p.parse().ok()).collect::<Option<Vec<u32>>>()?;
    (!parts.is_empty()).then_some(Path(parts))
}

/// The page size name for a width and height.
pub fn page_name(w: f32, h: f32) -> &'static str {
    let (short, long) = (w.min(h), w.max(h));
    let near = |a: f32, b: f32| (a - b).abs() < 3.0;
    PAGE_SIZES
        .iter()
        .find(|(_, pw, ph)| near(short, pw.min(*ph)) && near(long, pw.max(*ph)))
        .map(|(id, _, _)| *id)
        .unwrap_or("letter")
}

/// A page setup for a named size.
pub fn page(size: &str) -> SectionProps {
    let mut sect = SectionProps::default();
    if let Some((_, w, h)) = PAGE_SIZES.iter().find(|(id, _, _)| *id == size) {
        sect.page_w = *w;
        sect.page_h = *h;
    }
    sect
}

fn block_json(doc: &Document, b: &Arc<Block>, path: &str) -> Json {
    match b.as_ref() {
        Block::Para(p) => para_json(doc, p, path),
        Block::Table(t) => {
            let mut rows = Vec::new();
            for (ri, row) in t.rows.iter().enumerate() {
                let mut cells = Vec::new();
                for (ci, cell) in row.cells.iter().enumerate() {
                    let blocks = cell
                        .blocks
                        .iter()
                        .enumerate()
                        .map(|(bi, b)| block_json(doc, b, &format!("{path}.{ri}.{ci}.{bi}")))
                        .collect::<Vec<_>>();
                    cells.push(json!({
                        "span": cell.props.span,
                        "shading": cell.props.shading.map(|c| c.hex()),
                        "blocks": blocks,
                    }));
                }
                rows.push(json!({ "cells": cells, "header": row.props.header }));
            }
            let grid: f32 = t.grid.iter().sum();
            json!({
                "type": "table",
                "path": path,
                "grid": Json::Array(t.grid.iter().map(|w| n(*w)).collect()),
                "width": n(if grid > 0.0 { grid } else { doc.last_section.page_w - doc.last_section.margin_left - doc.last_section.margin_right }),
                "rows": rows,
            })
        }
    }
}

/// A paragraph's wire view: text, formatted items, resolved formatting and its list label.
pub fn para_json(doc: &Document, p: &Paragraph, path: &str) -> Json {
    let styles = &doc.styles;
    let style = p.props.style.clone().unwrap_or_else(|| "Normal".to_string());
    let rp = styles.resolve_para(&p.props);
    let mut items = Vec::new();
    for (range, props) in p.run_ranges() {
        let Some(text) = p.text.get(range) else { continue };
        if text.is_empty() {
            continue;
        }
        let rc = styles.resolve_char(p.props.style.as_deref(), props);
        let mut o = char_props_json(&rc);
        if let Some(o) = o.as_object_mut() {
            o.insert("text".into(), s(text));
            if let Some(ul) = props.underline.filter(|u| *u != Underline::Single && *u != Underline::None) {
                o.insert("ul".into(), s(underline_name(ul)));
            }
            if let Some(scale) = props.scale.filter(|x| (x - 100.0).abs() > 0.01) {
                o.insert("scale".into(), n(scale));
            }
        }
        items.push(o);
    }
    let mut para = serde_json::Map::new();
    para.insert("style".into(), s(style.clone()));
    para.insert("h".into(), Json::from(u64::from(heading_level(&style))));
    para.insert("a".into(), s(align_name(rp.align)));
    para.insert("li".into(), n(rp.indent_left));
    para.insert("ri".into(), n(rp.indent_right));
    para.insert("fi".into(), n(rp.indent_first));
    para.insert("sb".into(), n(rp.space_before));
    para.insert("sa".into(), n(rp.space_after));
    para.insert("ls".into(), n(match rp.line_spacing {
        LineSpacing::Multiple(m) => m,
        LineSpacing::AtLeast(_) | LineSpacing::Exactly(_) => 1.0,
    }));
    para.insert("break".into(), Json::Bool(rp.page_break_before));
    para.insert("keep".into(), Json::Bool(rp.keep_next));
    if let Some(shade) = rp.shading {
        para.insert("shade".into(), s(format!("#{}", shade.hex())));
    }
    match list_json(doc.numbering.as_ref(), rp.numbering, p) {
        Json::Null => {}
        list => {
            para.insert("list".into(), list);
        }
    }
    json!({
        "type": "para",
        "path": path,
        "text": p.text,
        "items": items,
        "p": para,
        "dir": direct_json(&p.props),
        "mark": char_props_json(&doc.styles.resolve_char(p.props.style.as_deref(), &p.mark)),
    })
}

/// The paragraph's own formatting (not inherited), for the panel's check marks.
fn direct_json(props: &ParaProps) -> Json {
    let mut m = serde_json::Map::new();
    if let Some(style) = &props.style {
        m.insert("style".into(), s(style));
    }
    if let Some(a) = props.align {
        m.insert("a".into(), s(align_name(a)));
    }
    for (key, v) in [("li", props.indent_left), ("ri", props.indent_right), ("fi", props.indent_first)] {
        if let Some(v) = v {
            m.insert(key.into(), n(v));
        }
    }
    if let Some(v) = props.space_before {
        m.insert("sb".into(), n(v));
    }
    if let Some(v) = props.space_after {
        m.insert("sa".into(), n(v));
    }
    if props.numbering.is_some() {
        m.insert("list".into(), Json::Bool(true));
    }
    if props.page_break_before == Some(true) {
        m.insert("break".into(), Json::Bool(true));
    }
    Json::Object(m)
}

/// The wire view of a resolved character format (`b`, `i`, `u`, `st`, `color`, `size`, `font`).
pub fn char_props_json(rc: &wordcraft_doc::resolve::ResolvedChar) -> Json {
    let mut o = serde_json::Map::new();
    o.insert("b".into(), Json::Bool(rc.bold));
    o.insert("i".into(), Json::Bool(rc.italic));
    o.insert("u".into(), Json::Bool(rc.underline != Underline::None));
    o.insert("st".into(), Json::Bool(rc.strike));
    o.insert("color".into(), s(match &rc.color {
        TextColor::Auto => "#000000".to_string(),
        TextColor::Rgb(c) => format!("#{}", c.hex()),
    }));
    if let Some(hl) = rc.highlight {
        o.insert("hl".into(), s(format!("#{}", hl.hex())));
    }
    o.insert("size".into(), n(rc.size));
    o.insert("font".into(), s(rc.font.clone()));
    if let Some(link) = &rc.link {
        o.insert("link".into(), s(link));
    }
    o.insert("va".into(), s(match rc.vert_align {
        VertAlign::Baseline => "base",
        VertAlign::Superscript => "sup",
        VertAlign::Subscript => "sub",
    }));
    Json::Object(o)
}

pub fn underline_name(u: Underline) -> &'static str {
    match u {
        Underline::None => "none",
        Underline::Single => "single",
        Underline::Words => "words",
        Underline::Double => "double",
        Underline::Thick => "thick",
        Underline::Dotted => "dotted",
        Underline::Dash => "dash",
        Underline::DotDash => "dotDash",
        Underline::DotDotDash => "dotDotDash",
        Underline::Wave => "wave",
        Underline::DoubleWave => "doubleWave",
    }
}

pub fn underline_from(name: &str) -> Underline {
    match name {
        "" | "none" | "false" => Underline::None,
        "words" => Underline::Words,
        "double" => Underline::Double,
        "thick" => Underline::Thick,
        "dotted" => Underline::Dotted,
        "dash" => Underline::Dash,
        "dotDash" => Underline::DotDash,
        "dotDotDash" => Underline::DotDotDash,
        "wave" => Underline::Wave,
        "doubleWave" => Underline::DoubleWave,
        _ => Underline::Single,
    }
}

/// The heading level a paragraph style stands for (0 = body text).
pub fn heading_level(style: &str) -> u8 {
    match style {
        "Heading1" | "Heading 1" => 1,
        "Heading2" | "Heading 2" => 2,
        "Heading3" | "Heading 3" => 3,
        s if s == "Heading4" || s == "Heading 4" => 4,
        s if s == "Heading5" || s == "Heading 5" => 5,
        s if s == "Heading6" || s == "Heading 6" => 6,
        _ => 0,
    }
}

/// The paragraph style id for a heading level (0 = Normal).
pub fn heading_style(level: u8) -> &'static str {
    match level {
        1 => "Heading1",
        2 => "Heading2",
        3 => "Heading3",
        4 => "Heading4",
        5 => "Heading5",
        _ => "Normal",
    }
}

pub fn align_name(a: Align) -> &'static str {
    match a {
        Align::Left => "left",
        Align::Center => "center",
        Align::Right => "right",
        Align::Justify => "justify",
        Align::Distribute => "distribute",
    }
}

pub fn align_from(name: &str) -> Option<Align> {
    Some(match name {
        "left" => Align::Left,
        "center" => Align::Center,
        "right" => Align::Right,
        "justify" => Align::Justify,
        "distribute" => Align::Distribute,
        _ => return None,
    })
}

fn list_json(numbering: &Numbering, nr: Option<wordcraft_doc::props::NumRef>, p: &Paragraph) -> Json {
    let Some(nr) = nr else {
        return match p.props.list_item {
            Some(level) => json!({ "kind": "bullet", "level": u32::from(level), "num": 0 }),
            None => Json::Null,
        };
    };
    let kind = numbering
        .num(nr.num)
        .and_then(|n| numbering.abstract_of(nr.num).map(|a| (n, a)))
        .and_then(|(n, a)| {
            n.level_overrides
                .iter()
                .find(|(l, _)| *l == nr.level)
                .map(|(_, l)| l.format)
                .or_else(|| a.levels.get(nr.level as usize).map(|l| l.format))
        })
        .map(list_kind_of)
        .unwrap_or("bullet");
    json!({ "kind": kind, "level": nr.level, "num": nr.num })
}

fn list_kind_of(f: NumFormat) -> &'static str {
    match f {
        NumFormat::Bullet => "bullet",
        NumFormat::UpperLetter => "upperLetter",
        NumFormat::LowerLetter => "lowerLetter",
        NumFormat::UpperRoman => "upperRoman",
        NumFormat::LowerRoman => "lowerRoman",
        _ => "decimal",
    }
}

/// Labels for every numbered paragraph, in document order (a second pass over the whole body,
/// so the list panel and Share as text can show "1." next to items).
pub fn list_labels(doc: &Document) -> std::collections::HashMap<String, String> {
    let mut counters = Counters::default();
    let mut out = std::collections::HashMap::new();
    for path in body_paths(doc) {
        let Some(p) = parse_path(&path).and_then(|p| doc.para(StoryRef::Body, &p)) else { continue };
        let nr = p
            .props
            .numbering
            .or_else(|| doc.styles.resolve_para(&p.props).numbering)
            .filter(|n| n.num != 0);
        if let Some(nr) = nr
            && let Some((label, _)) = counters.next_label_indexed(&doc.numbering.index(), nr.num, nr.level)
        {
            out.insert(path, label);
        }
    }
    out
}

/// Apply the paragraph properties patch the app sends (`{"a":"center","li":14,...}`).
pub fn apply_para_patch(props: &mut ParaProps, patch: &Json) {
    let Some(map) = patch.as_object() else { return };
    if let Some(style) = map.get("style").and_then(Json::as_str) {
        props.style = if style == "Normal" { None } else { Some(style.to_string()) };
    }
    if let Some(a) = map.get("a").and_then(Json::as_str) {
        props.align = align_from(a).filter(|a| *a != Align::Left);
    }
    for (key, target) in [("li", &mut props.indent_left), ("ri", &mut props.indent_right), ("fi", &mut props.indent_first)] {
        if let Some(v) = map.get(key).and_then(Json::as_f64) {
            *target = Some(v as f32);
        }
    }
    if let Some(v) = map.get("sb").and_then(Json::as_f64) {
        props.space_before = Some(v as f32);
    }
    if let Some(v) = map.get("sa").and_then(Json::as_f64) {
        props.space_after = Some(v as f32);
    }
    if let Some(v) = map.get("ls").and_then(Json::as_f64) {
        props.line_spacing = Some(LineSpacing::Multiple(v as f32));
    }
    match map.get("break").and_then(Json::as_bool) {
        Some(true) => props.page_break_before = Some(true),
        Some(false) => props.page_break_before = None,
        None => {}
    }
    match map.get("keep").and_then(Json::as_bool) {
        Some(true) => props.keep_next = Some(true),
        Some(false) => props.keep_next = None,
        None => {}
    }
    if let Some(v) = map.get("shade") {
        props.shading = v.as_str().and_then(Rgb::parse);
    }
}

/// A list kind from its wire name; `None` for a name this version doesn't know.
pub fn list_kind_from(name: &str) -> Option<ListKind> {
    Some(match name {
        "bullet" => ListKind::Bullet,
        "decimal" | "numbered" => ListKind::Numbered,
        "lowerLetter" => ListKind::LowerLetter,
        "upperLetter" => ListKind::UpperLetter,
        "lowerRoman" => ListKind::LowerRoman,
        "legal" => ListKind::Legal,
        other if other.chars().count() == 1 => ListKind::BulletChar(other.chars().next()?),
        _ => return None,
    })
}

/// Read a character formatting patch from the app (`{"b":true,"size":14}`).
/// The Word highlight colour nearest `hex` (the panel's swatches are the 16 Word colours).
pub fn highlight_near(hex: &str) -> wordcraft_doc::props::Highlight {
    let Some(rgb) = Rgb::parse(hex) else { return wordcraft_doc::props::Highlight::None };
    let mut best = wordcraft_doc::props::Highlight::None;
    let mut best_d = f32::MAX;
    for h in wordcraft_doc::props::Highlight::ALL {
        let Some(c) = h.rgb() else { continue };
        let d = (f32::from(c.0) - f32::from(rgb.0)).powi(2) + (f32::from(c.1) - f32::from(rgb.1)).powi(2) + (f32::from(c.2) - f32::from(rgb.2)).powi(2);
        if d < best_d {
            best_d = d;
            best = h;
        }
    }
    best
}

pub fn char_props_from_json(patch: &Json) -> CharProps {
    let mut cp = CharProps::default();
    let Some(map) = patch.as_object() else { return cp };
    if let Some(v) = map.get("b").and_then(Json::as_bool) {
        cp.bold = Some(v);
    }
    if let Some(v) = map.get("i").and_then(Json::as_bool) {
        cp.italic = Some(v);
    }
    if let Some(v) = map.get("st").and_then(Json::as_bool) {
        cp.strike = Some(v);
    }
    match map.get("u") {
        Some(Json::Bool(on)) => cp.underline = Some(if *on { Underline::Single } else { Underline::None }),
        Some(Json::String(name)) => cp.underline = Some(underline_from(name)),
        _ => {}
    }
    if let Some(v) = map.get("color").and_then(Json::as_str) {
        cp.color = Some(TextColor::parse(v).unwrap_or(TextColor::Auto));
    }
    match map.get("hl") {
        Some(Json::String(hex)) => cp.highlight = Some(highlight_near(hex)),
        Some(Json::Null) | Some(Json::Bool(false)) => cp.highlight = Some(wordcraft_doc::props::Highlight::None),
        _ => {}
    }
    if let Some(v) = map.get("size").and_then(Json::as_f64) {
        cp.size = Some(v as f32);
    }
    if let Some(v) = map.get("font").and_then(Json::as_str) {
        cp.font = Some(v.to_string());
    }
    if let Some(v) = map.get("va").and_then(Json::as_str) {
        cp.vert_align = Some(match v {
            "sup" => VertAlign::Superscript,
            "sub" => VertAlign::Subscript,
            _ => VertAlign::Baseline,
        });
    }
    if let Some(v) = map.get("scale").and_then(Json::as_f64) {
        cp.scale = Some(v as f32);
    }
    if let Some(v) = map.get("link").and_then(Json::as_str) {
        cp.link = Some(v.to_string());
    }
    cp
}

/// Split a paragraph into one [`Seg`] per run.
pub fn segs_of(p: &Paragraph) -> Vec<Seg> {
    let mut out = Vec::new();
    for (range, props) in p.run_ranges() {
        let Some(text) = p.text.get(range) else { continue };
        if text.is_empty() {
            continue;
        }
        out.push(Seg { text: text.to_string(), props: props.clone() });
    }
    out
}

/// A new paragraph with a style and text.
pub fn para_with(style: &str, text: &str) -> Paragraph {
    let mut p = Paragraph::with_text(text, CharProps::default());
    if style != "Normal" {
        p.props.style = Some(style.to_string());
    }
    p
}

/// All block paths of the body, in document order.
pub fn body_paths(doc: &Document) -> Vec<String> {
    let mut out = Vec::new();
    for (i, b) in doc.body.iter().enumerate() {
        block_paths(b, &i.to_string(), &mut out);
    }
    out
}

/// The visible text at a path.
pub fn text_of(doc: &Document, path: &str) -> Option<String> {
    let p = parse_path(path)?;
    doc.para(StoryRef::Body, &p).map(|x| x.text.clone())
}

/// The blocks of a table cell named by its outer path.
pub fn cell_blocks(doc: &Document, path: &str) -> Option<Blocks> {
    let p = parse_path(path)?;
    let n = p.0.len();
    if n < 2 {
        return None;
    }
    let block = doc.block(StoryRef::Body, &Path(p.0[..n - 1].to_vec()))?;
    match block {
        Block::Table(t) => {
            let row = *p.0.get(n - 2)? as usize;
            let cell = *p.0[n - 1] as usize;
            t.rows.get(row).and_then(|r| r.cells.get(cell)).map(|c| c.blocks.clone())
        }
        Block::Para(_) => None,
    }
}

/// The style names the Styles gallery offers, in gallery order.
pub fn gallery(doc: &Document) -> Vec<(String, String)> {
    let mut styles: Vec<(u32, String, String)> = doc
        .styles
        .styles
        .iter()
        .filter(|s| s.quick && !s.hidden && s.kind == wordcraft_doc::styles::StyleKind::Paragraph)
        .map(|s| (s.priority.unwrap_or(10_000), s.id.clone(), s.name.clone()))
        .collect();
    styles.sort_by(|a, b| a.0.cmp(&b.0).then(a.1.cmp(&b.1)));
    styles.into_iter().map(|(_, id, name)| (id, name)).collect()
}

/// The font families the app offers (its own text view draws the first four from bundled
/// faces, and the rest with the platform's substitution).
pub const FONTS: &[&str] = &[
    "Source Serif 4",
    "Source Sans 3",
    "Inter",
    "JetBrains Mono",
    "Georgia",
    "Times New Roman",
    "Arial",
    "Helvetica",
    "Courier New",
    "Verdana",
    "Trebuchet MS",
    "Garamond",
];

/// Font sizes the panel offers.
pub const SIZES: &[f32] = &[8.0, 9.0, 10.0, 10.5, 11.0, 12.0, 14.0, 16.0, 18.0, 20.0, 22.0, 24.0, 28.0, 32.0, 36.0, 40.0, 48.0, 54.0, 60.0, 72.0];

/// The app's catalog of styles, fonts, sizes, colours and page sizes, fetched once at start.
pub fn catalog_json(doc: &Document) -> Json {
    let styles: Vec<Json> = gallery(doc).into_iter().map(|(id, name)| json!({ "id": id, "name": name })).collect();
    json!({
        "styles": styles,
        "fonts": FONTS,
        "sizes": SIZES,
        "colors": ["#000000", "#434343", "#666666", "#999999", "#b7b7b7", "#cccccc", "#d9d9d9", "#efefef", "#f3f3f3", "#ffffff",
                   "#980000", "#ff0000", "#ff9900", "#ffff00", "#00ff00", "#00ffff", "#4a86e8", "#0000ff", "#9900ff", "#ff00ff",
                   "#e6b8af", "#f4cccc", "#fce5cd", "#fff2cc", "#d9ead3", "#d0e0e3", "#c9daf8", "#cfe2f3", "#d9d2e9", "#ead1dc",
                   "#1f3a5f", "#0f4761", "#2e75b6", "#1f4e79", "#385723", "#548235", "#7f6000", "#833c0b", "#632423", "#3b3838"],
        "highlights": ["#ffff00", "#00ff00", "#00ffff", "#ff00ff", "#0000ff", "#ff0000", "#000080", "#008080", "#008000", "#800080", "#800000", "#808000", "#808080", "#c0c0c0", "#000000", "#ffffff"],
        "listKinds": ["bullet", "decimal", "lowerLetter", "upperLetter", "lowerRoman", "legal"],
        "pages": PAGE_SIZES.iter().map(|(id, _, _)| *id).collect::<Vec<_>>(),
        "defaultPage": "letter",
    })
}

/// A `f32` field of an object, for the sibling modules.
pub fn points(v: &Json, name: &str) -> Option<f32> {
    num_of(v, name)
}

/// A whole-number field of an object, clamped to a list level (0..=8).
pub fn level_of(v: &Json, name: &str) -> u8 {
    int_of(v, name).unwrap_or(0).clamp(0, 8) as u8
}

/// The state the toolbar shows for a paragraph: resolved style, size, font, colour and the
/// paragraph's alignment, indents and list.
pub fn format_state_json(doc: &Document, style: &str, rp: &wordcraft_doc::resolve::ResolvedPara) -> Json {
    let rc = doc.styles.resolve_char(Some(style), &CharProps::default());
    let mut o = serde_json::Map::new();
    o.insert("style".into(), s(style));
    o.insert("font".into(), s(rc.font.clone()));
    o.insert("size".into(), n(rc.size));
    o.insert("b".into(), Json::Bool(rc.bold));
    o.insert("i".into(), Json::Bool(rc.italic));
    o.insert("u".into(), Json::Bool(rc.underline != Underline::None));
    o.insert("st".into(), Json::Bool(rc.strike));
    o.insert("color".into(), s(match &rc.color {
        TextColor::Auto => "#000000".to_string(),
        TextColor::Rgb(c) => format!("#{}", c.hex()),
    }));
    o.insert("a".into(), s(align_name(rp.align)));
    o.insert("li".into(), n(rp.indent_left));
    o.insert("list".into(), Json::Bool(rp.numbering.is_some()));
    Json::Object(o)
}
