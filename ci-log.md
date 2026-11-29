status=101
```
error[E0428]: the name `export_call` is defined multiple times
   --> crates/mobile/src/cmd.rs:312:1
    |
241 | pub fn export_call(model: &Model, p: &Json) -> Result<Json, String> {
    | ------------------------------------------------------------------- previous definition of the value `export_call` here
...
312 | pub fn export_call(model: &Model, p: &Json) -> Result<Json, String> {
    | ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^ `export_call` redefined here
    |
    = note: `export_call` must be defined only once in the value namespace of this module

error[E0428]: the name `open_call` is defined multiple times
   --> crates/mobile/src/cmd.rs:327:1
    |
256 | pub fn open_call(bytes: &[u8], p: &Json) -> Result<Json, String> {
    | ---------------------------------------------------------------- previous definition of the value `open_call` here
...
327 | pub fn open_call(bytes: &[u8], p: &Json) -> Result<Json, String> {
    | ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^ `open_call` redefined here
    |
    = note: `open_call` must be defined only once in the value namespace of this module

error[E0428]: the name `sniff` is defined multiple times
   --> crates/mobile/src/cmd.rs:340:1
    |
269 | fn sniff(bytes: &[u8]) -> Option<&'static str> {
    | ---------------------------------------------- previous definition of the value `sniff` here
...
340 | fn sniff(bytes: &[u8]) -> Option<&'static str> {
    | ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^ `sniff` redefined here
    |
    = note: `sniff` must be defined only once in the value namespace of this module

error[E0428]: the name `contains` is defined multiple times
   --> crates/mobile/src/cmd.rs:378:1
    |
307 | fn contains(hay: &[u8], needle: &[u8]) -> bool {
    | ---------------------------------------------- previous definition of the value `contains` here
...
378 | fn contains(hay: &[u8], needle: &[u8]) -> bool {
    | ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^ `contains` redefined here
    |
    = note: `contains` must be defined only once in the value namespace of this module

error[E0432]: unresolved import `wordcraft_doc::DocLayout`
 --> crates/mobile/src/layout.rs:6:21
  |
6 | use wordcraft_doc::{DocLayout, Document};
  |                     ^^^^^^^^^ no `DocLayout` in the root
  |
help: a similar name exists in the module
  |
6 - use wordcraft_doc::{DocLayout, Document};
6 + use wordcraft_doc::{OdfLayout, Document};
  |

error[E0433]: cannot find module or crate `wordcraft_layout` in this scope
  --> crates/mobile/src/layout.rs:11:40
   |
11 |     wordcraft_layout::layout(doc, &mut wordcraft_layout::LayoutCache::new(), &wordcraft_layout::LayoutOptions::default())
   |                                        ^^^^^^^^^^^^^^^^ use of unresolved module or unlinked crate `wordcraft_layout`
   |
help: there is a crate or module with a similar name
   |
11 -     wordcraft_layout::layout(doc, &mut wordcraft_layout::LayoutCache::new(), &wordcraft_layout::LayoutOptions::default())
11 +     wordcraft_layout::layout(doc, &mut wordcraft_doc::LayoutCache::new(), &wordcraft_layout::LayoutOptions::default())
   |

error[E0433]: cannot find module or crate `wordcraft_layout` in this scope
  --> crates/mobile/src/layout.rs:11:79
   |
11 |     wordcraft_layout::layout(doc, &mut wordcraft_layout::LayoutCache::new(), &wordcraft_layout::LayoutOptions::default())
   |                                                                               ^^^^^^^^^^^^^^^^ use of unresolved module or unlinked crate `wordcraft_layout`
   |
help: there is a crate or module with a similar name
   |
11 -     wordcraft_layout::layout(doc, &mut wordcraft_layout::LayoutCache::new(), &wordcraft_layout::LayoutOptions::default())
11 +     wordcraft_layout::layout(doc, &mut wordcraft_layout::LayoutCache::new(), &wordcraft_doc::LayoutOptions::default())
   |

error[E0425]: cannot find type `CharProps` in this scope
   --> crates/mobile/src/cmd.rs:383:35
    |
383 | pub fn char_props_of(p: &Json) -> CharProps {
    |                                   ^^^^^^^^^ not found in this scope

error[E0425]: cannot find function `char_props_from_json` in this scope
   --> crates/mobile/src/cmd.rs:384:5
    |
384 |     char_props_from_json(p)
    |     ^^^^^^^^^^^^^^^^^^^^ not found in this scope
    |
help: consider importing this function
    |
  8 + use crate::model::char_props_from_json;
    |

error[E0425]: cannot find function `num_of` in this scope
   --> crates/mobile/src/cmd.rs:389:5
    |
389 |     num_of(p, name)
    |     ^^^^^^ not found in this scope
    |
help: consider importing this function
    |
  8 + use crate::value::num_of;
    |

error[E0599]: no method named `into_raw` found for reference `&'static CStr` in the current scope
   --> crates/mobile/src/sys.rs:123:63
    |
123 |         Err(_) => c"{\"err\":\"reply contained a NUL byte\"}".into_raw(),
    |                                                               ^^^^^^^^
    |
    = help: items from traits can only be used if the trait is in scope
help: trait `CartablePointerLike` which provides `into_raw` is implemented but not in scope; perhaps you want to import it
    |
 14 + use yoke::cartable_ptr::CartablePointerLike;
    |
help: there is a method `into` with a similar name
    |
123 -         Err(_) => c"{\"err\":\"reply contained a NUL byte\"}".into_raw(),
123 +         Err(_) => c"{\"err\":\"reply contained a NUL byte\"}".into(),
    |

error[E0609]: no field `author` on type `CoreProps`
  --> crates/mobile/src/doc.rs:27:24
   |
27 |         model.doc.core.author = v.to_string();
   |                        ^^^^^^ unknown field
   |
   = note: available fields are: `title`, `subject`, `creator`, `keywords`, `description` ... and 5 others

error[E0599]: no method named `block_mut` found for struct `wordcraft_doc::Document` in the current scope
   --> crates/mobile/src/doc.rs:167:21
    |
167 |     match model.doc.block_mut(StoryRef::Body, &p)? {
    |                     ^^^^^^^^^
    |
help: there is a method `block` with a similar name
    |
167 -     match model.doc.block_mut(StoryRef::Body, &p)? {
167 +     match model.doc.block(StoryRef::Body, &p)? {
    |

error[E0308]: mismatched types
   --> crates/mobile/src/doc.rs:168:33
    |
168 |         Block::Table(t) => Some(t),
    |                            ---- ^ expected `&mut Table`, found `Table`
    |                            |
    |                            arguments to this enum variant are incorrect
    |
help: the type constructed contains `wordcraft_doc::Table` due to the type of the argument passed
   --> crates/mobile/src/doc.rs:168:28
    |
168 |         Block::Table(t) => Some(t),
    |                            ^^^^^-^
    |                                 |
    |                                 this argument influences the type of `Some`
note: tuple variant defined here
   --> /rustc/20ddd01716a87c0fcf06ae4752d85a4abc15bcdf/library/core/src/option.rs:606:4
help: consider mutably borrowing here
    |
168 |         Block::Table(t) => Some(&mut t),
    |                                 ++++

error[E0308]: mismatched types
   --> crates/mobile/src/doc.rs:323:39
    |
323 |         let Some(p) = model.paragraph(path) else { continue };
    |                             --------- ^^^^ expected `&str`, found `String`
    |                             |
    |                             arguments to this method are incorrect
    |
note: method defined here
   --> crates/mobile/src/model.rs:147:12
    |
147 |     pub fn paragraph(&self, path: &str) -> Option<&Paragraph> {
    |            ^^^^^^^^^        ----------
help: consider borrowing here
    |
323 |         let Some(p) = model.paragraph(&path) else { continue };
    |                                       +

error[E0433]: cannot find module or crate `wordcraft_layout` in this scope
  --> crates/mobile/src/layout.rs:11:5
   |
11 |     wordcraft_layout::layout(doc, &mut wordcraft_layout::LayoutCache::new(), &wordcraft_layout::LayoutOptions::default())
   |     ^^^^^^^^^^^^^^^^ use of unresolved module or unlinked crate `wordcraft_layout`
   |
help: there is a crate or module with a similar name
   |
11 -     wordcraft_layout::layout(doc, &mut wordcraft_layout::LayoutCache::new(), &wordcraft_layout::LayoutOptions::default())
11 +     wordcraft_doc::layout(doc, &mut wordcraft_layout::LayoutCache::new(), &wordcraft_layout::LayoutOptions::default())
   |

error[E0425]: cannot find function `fonts_ready` in this scope
  --> crates/mobile/src/layout.rs:16:8
   |
16 |     if fonts_ready() {
   |        ^^^^^^^^^^^ not found in this scope

error[E0609]: no field `author` on type `CoreProps`
   --> crates/mobile/src/model.rs:100:37
    |
100 |             "author": self.doc.core.author,
    |                                     ^^^^^^ unknown field
    |
    = note: available fields are: `title`, `subject`, `creator`, `keywords`, `description` ... and 5 others

error[E0614]: type `u32` cannot be dereferenced
   --> crates/mobile/src/model.rs:698:24
    |
698 |             let cell = *p.0[n - 1] as usize;
    |                        ^^^^^^^^^^^ can't be dereferenced

error[E0308]: mismatched types
  --> crates/mobile/src/lib.rs:67:34
   |
67 |                     self.model = model;
   |                     ----------   ^^^^^ expected `Model`, found `Value`
   |                     |
   |                     expected due to the type of this binding

error[E0502]: cannot borrow `model.doc.styles` as immutable because it is also borrowed as mutable
   --> crates/mobile/src/doc.rs:308:40
    |
307 |     let p = model.paragraph_mut(path)?;
    |             ----- mutable borrow occurs here
308 |     let nr = p.props.numbering.or_else(|| model.doc.styles.resolve_para(&p.props).numbering)?;
    |                                        ^^ ----------------               ------- mutable borrow later captured here by closure
    |                                        |  |
    |                                        |  second borrow occurs due to use of `model.doc.styles` in closure
    |                                        immutable borrow occurs here

Some errors have detailed explanations: E0308, E0425, E0428, E0432, E0433, E0502, E0599, E0609, E0614.
For more information about an error, try `rustc --explain E0308`.
error: could not compile `wordcraft-mobile` (lib) due to 21 previous errors; 3 warnings emitted

--- tail ---

error[E0308]: mismatched types
  --> crates/mobile/src/lib.rs:67:34
   |
67 |                     self.model = model;
   |                     ----------   ^^^^^ expected `Model`, found `Value`
   |                     |
   |                     expected due to the type of this binding

error[E0502]: cannot borrow `model.doc.styles` as immutable because it is also borrowed as mutable
   --> crates/mobile/src/doc.rs:308:40
    |
307 |     let p = model.paragraph_mut(path)?;
    |             ----- mutable borrow occurs here
308 |     let nr = p.props.numbering.or_else(|| model.doc.styles.resolve_para(&p.props).numbering)?;
    |                                        ^^ ----------------               ------- mutable borrow later captured here by closure
    |                                        |  |
    |                                        |  second borrow occurs due to use of `model.doc.styles` in closure
    |                                        immutable borrow occurs here

Some errors have detailed explanations: E0308, E0425, E0428, E0432, E0433, E0502, E0599, E0609, E0614.
For more information about an error, try `rustc --explain E0308`.
warning: `wordcraft-mobile` (lib) generated 3 warnings
error: could not compile `wordcraft-mobile` (lib) due to 21 previous errors; 3 warnings emitted
warning: build failed, waiting for other jobs to finish...
```
