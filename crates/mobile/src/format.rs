//! Character and paragraph formatting on a selection.
//!
//! The app tracks the selection as (paragraph path, byte offset) pairs and sends every change
//! as a character patch (`{"b":true}`, `{"size":14}`) or a paragraph patch (`{"a":"center"}`).
//! Formatting is Word's: applying bold to a range sets bold on all of it, then the toolbar shows
//! bold pressed when the whole selection has it.

use wordcraft_doc::para::Run;
use wordcraft_doc::props::{CharProps, ParaProps, Underline};

use crate::model::{Model, apply_para_patch, char_props_from_json};
use crate::value::Json;

/// One end of the selection.
pub struct Caret<'a> {
    pub path: &'a str,
    pub off: usize,
}

/// Apply a character patch to the selection, or to the caret's stored formatting when the
/// selection is empty (so the next typed text is bold, as in Word).
pub fn char_patch(model: &mut Model, from: &Json, to: &Json, patch: &Json) -> bool {
    let (Some(sa), Some(sb)) = (caret_of(from), caret_of(to)) else { return false };
    let patch = char_props_from_json(patch);
    if patch == CharProps::default() {
        return false;
    }
    if sa.path == sb.path {
        let Some(p) = model.paragraph_mut(sa.path) else { return false };
        let (a, b) = (sa.off.min(sb.off), sa.off.max(sb.off));
        if a == b {
            // No text selected: remember the formatting on the paragraph mark, which Word uses
            // for the next typed characters (the app carries the toggle itself, this keeps the
            // document consistent when it is saved before typing).
            overlay_into(&mut p.mark, &patch);
            return true;
        }
        let _ = p.format(a, b, &|cp: &mut CharProps| overlay_into(cp, &patch));
        return true;
    }
    // A selection across paragraphs: apply the patch from the caret to each paragraph's end,
    // to every paragraph between whole, and from the start to the second caret.
    let paths = model.paragraph_paths();
    let (Some(ia), Some(ib)) = (paths.iter().position(|p| p == sa.path), paths.iter().position(|p| p == sb.path)) else {
        return false;
    };
    let (lo, hi) = (ia.min(ib), ia.max(ib));
    for (index, path) in paths.iter().enumerate().take(hi + 1).skip(lo) {
        let Some(p) = model.paragraph_mut(path) else { continue };
        let (a, b) = if index == ia && index == ib {
            (sa.off.min(sb.off), sa.off.max(sb.off))
        } else if index == ia {
            (sa.off, p.text.len())
        } else if index == ib {
            (sa.off.min(sb.off).min(p.text.len()), p.text.len())
        } else {
            (0, p.text.len())
        };
        let (start, end) = if ia <= ib { (a, b) } else { (b, a) };
        if start < end {
            let _ = p.format(start, end, &|cp: &mut CharProps| overlay_into(cp, &patch));
        }
    }
    true
}

fn caret_of(v: &Json) -> Option<Caret<'_>> {
    Some(Caret { path: v.get("path")?.as_str()?, off: v.get("off")?.as_u64()? as usize })
}

/// Set every field the patch sets.
fn overlay_into(cp: &mut CharProps, patch: &CharProps) {
    if patch.bold.is_some() {
        cp.bold = patch.bold;
    }
    if patch.italic.is_some() {
        cp.italic = patch.italic;
    }
    if patch.underline.is_some() {
        cp.underline = patch.underline;
    }
    if patch.strike.is_some() {
        cp.strike = patch.strike;
    }
    if patch.color.is_some() {
        cp.color = patch.color.clone();
    }
    if patch.highlight.is_some() {
        cp.highlight = patch.highlight;
    }
    if patch.size.is_some() {
        cp.size = patch.size;
    }
    if patch.font.is_some() {
        cp.font = patch.font.clone();
    }
    if patch.vert_align.is_some() {
        cp.vert_align = patch.vert_align;
    }
    if patch.scale.is_some() {
        cp.scale = patch.scale;
    }
    if patch.link.is_some() {
        cp.link = patch.link.clone();
    }
    if patch.shading.is_some() {
        cp.shading = patch.shading;
    }
    if patch.caps.is_some() {
        cp.caps = patch.caps;
    }
    if patch.small_caps.is_some() {
        cp.small_caps = patch.small_caps;
    }
    if patch.spacing.is_some() {
        cp.spacing = patch.spacing;
    }
    if patch.position.is_some() {
        cp.position = patch.position;
    }
}

/// Apply a paragraph patch to every paragraph in a selection.
pub fn par_patch(model: &mut Model, paths: &[String], patch: &Json) -> bool {
    let mut any = false;
    for path in paths {
        if let Some(p) = model.paragraph_mut(path) {
            apply_para_patch(&mut p.props, patch);
            p.touch();
            any = true;
        }
    }
    any
}

/// The formatting state at a caret, for the toolbar's pressed states.
pub fn state_at(model: &Model, path: &str, off: usize, start: Option<usize>, end: Option<usize>) -> Json {
    let Some(p) = model.paragraph(path) else { return Json::Null };
    let style = p.props.style.clone().unwrap_or_else(|| "Normal".to_string());
    let rp = model.doc.styles.resolve_para(&p.props);
    let (a, b) = match (start, end) {
        (Some(a), Some(b)) if a < b => (p.clamp(a), p.clamp(b)),
        _ => {
            // At a caret: the character before it, as Word shows.
            let off = p.clamp(off);
            (off.saturating_sub(1).min(p.text.len()), off)
        }
    };
    let mut bold = true;
    let mut italic = true;
    let mut underline = true;
    let mut strike = true;
    let mut any = false;
    for (range, props) in p.run_ranges() {
        if range.start >= b || range.end <= a {
            continue;
        }
        let rc = model.doc.styles.resolve_char(p.props.style.as_deref(), props);
        any = true;
        bold &= rc.bold;
        italic &= rc.italic;
        underline &= rc.underline != Underline::None;
        strike &= rc.strike;
        let _ = (a, b, range);
    }
    if !any {
        // Empty paragraph: the mark's formatting.
        let rc = model.doc.styles.resolve_char(p.props.style.as_deref(), &p.mark);
        bold = rc.bold;
        italic = rc.italic;
        underline = rc.underline != Underline::None;
        strike = rc.strike;
    }
    let mut out = crate::model::format_state_json(&model.doc, &style, &rp);
    if let Some(o) = out.as_object_mut() {
        o.insert("b".into(), Json::Bool(bold));
        o.insert("i".into(), Json::Bool(italic));
        o.insert("u".into(), Json::Bool(underline));
        o.insert("st".into(), Json::Bool(strike));
    }
    out
}

/// Set the runs of a paragraph from the app's JSON items (a paste with formatting).
pub fn set_items(model: &mut Model, path: &str, items: &Json) -> bool {
    let Some(p) = model.paragraph_mut(path) else { return false };
    let Some(items) = items.as_array() else { return false };
    let mut text = String::new();
    let mut runs: Vec<Run> = Vec::new();
    for item in items {
        let Some(t) = item.get("text").and_then(Json::as_str) else { continue };
        if t.is_empty() {
            continue;
        }
        text.push_str(t);
        let props = char_props_from_json(item);
        match runs.last_mut() {
            Some(r) if r.props == props => r.len += t.len(),
            _ => runs.push(Run { len: t.len(), props }),
        }
    }
    if text.is_empty() {
        return false;
    }
    p.text = text;
    p.runs = runs;
    p.objects.clear();
    p.touch();
    true
}

/// A clear-formatting command for a selection: drop direct run and paragraph formatting.
pub fn clear(model: &mut Model, paths: &[String]) -> bool {
    for path in paths {
        let Some(p) = model.paragraph_mut(path) else { continue };
        for r in &mut p.runs {
            r.props = CharProps::default();
        }
        p.props = ParaProps::default();
        p.mark = CharProps::default();
        p.touch();
    }
    true
}
