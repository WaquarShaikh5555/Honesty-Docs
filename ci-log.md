status=101
```
error[E0432]: unresolved import `wordcraft_layout`
 --> crates/mobile/src/layout.rs:9:5
  |
9 | use wordcraft_layout::{DocLayout, LayoutCache, LayoutOptions, layout};
  |     ^^^^^^^^^^^^^^^^ use of unresolved module or unlinked crate `wordcraft_layout`
  |
help: there is a crate or module with a similar name
  |
9 - use wordcraft_layout::{DocLayout, LayoutCache, LayoutOptions, layout};
9 + use wordcraft_doc::{DocLayout, LayoutCache, LayoutOptions, layout};
  |

error[E0432]: unresolved import `crate::value::level_of`
  --> crates/mobile/src/cmd.rs:15:41
   |
15 | use crate::value::{Json, field, int_of, level_of, num_of, s, str_of, truth};
   |                                         ^^^^^^^^ no `level_of` in `value`

error[E0432]: unresolved import `crate::value::level_of`
  --> crates/mobile/src/doc.rs:13:41
   |
13 | use crate::value::{Json, field, int_of, level_of, num_of, s, str_of, truth};
   |                                         ^^^^^^^^ no `level_of` in `value`

error[E0106]: missing lifetime specifier
  --> crates/mobile/src/value.rs:91:47
   |
91 | pub fn str_of(v: &Json, name: &str) -> Option<&str> {
   |                  -----        ----            ^ expected named lifetime parameter
   |
   = help: this function's return type contains a borrowed value, but the signature does not say whether it is borrowed from `v` or `name`
help: consider introducing a named lifetime parameter
   |
91 | pub fn str_of<'a>(v: &'a Json, name: &'a str) -> Option<&'a str> {
   |              ++++     ++              ++                 ++

error[E0603]: module `block` is private
  --> crates/mobile/src/doc.rs:6:20
   |
 6 | use wordcraft_doc::block::Block;
   |                    ^^^^^  ----- enum `Block` is not publicly re-exported
   |                    |
   |                    private module
   |
note: the module `block` is defined here
  --> crates/doc/src/lib.rs:76:1
   |
76 | mod block;
   | ^^^^^^^^^

error[E0603]: module `block` is private
  --> crates/mobile/src/export.rs:3:20
   |
 3 | use wordcraft_doc::block::Block;
   |                    ^^^^^  ----- enum `Block` is not publicly re-exported
   |                    |
   |                    private module
   |
note: the module `block` is defined here
  --> crates/doc/src/lib.rs:76:1
   |
76 | mod block;
   | ^^^^^^^^^

error[E0603]: module `document` is private
  --> crates/mobile/src/export.rs:4:20
   |
 4 | use wordcraft_doc::document::Document;
   |                    ^^^^^^^^ private module
   |
note: the module `document` is defined here
  --> crates/doc/src/lib.rs:78:1
   |
78 | mod document;
   | ^^^^^^^^^^^^

error[E0603]: module `document` is private
  --> crates/mobile/src/import.rs:10:20
   |
10 | use wordcraft_doc::document::Document;
   |                    ^^^^^^^^ private module
   |
note: the module `document` is defined here
  --> crates/doc/src/lib.rs:78:1
   |
78 | mod document;
   | ^^^^^^^^^^^^

error[E0603]: module `document` is private
  --> crates/mobile/src/layout.rs:8:20
   |
 8 | use wordcraft_doc::document::Document;
   |                    ^^^^^^^^ private module
   |
note: the module `document` is defined here
  --> crates/doc/src/lib.rs:78:1
   |
78 | mod document;
   | ^^^^^^^^^^^^

error[E0603]: module `block` is private
  --> crates/mobile/src/model.rs:12:20
   |
12 | use wordcraft_doc::block::{Block, Blocks};
   |                    ^^^^^   ----- enum `Block` is not publicly re-exported
   |                    |
   |                    private module
   |
note: the module `block` is defined here
  --> crates/doc/src/lib.rs:76:1
   |
76 | mod block;
   | ^^^^^^^^^

error[E0603]: module `block` is private
  --> crates/mobile/src/model.rs:12:20
   |
12 | use wordcraft_doc::block::{Block, Blocks};
   |                    ^^^^^          ------ type alias `Blocks` is not publicly re-exported
   |                    |
   |                    private module
   |
note: the module `block` is defined here
  --> crates/doc/src/lib.rs:76:1
   |
76 | mod block;
   | ^^^^^^^^^

error[E0603]: module `document` is private
  --> crates/mobile/src/model.rs:13:20
   |
13 | use wordcraft_doc::document::Document;
   |                    ^^^^^^^^ private module
   |
note: the module `document` is defined here
  --> crates/doc/src/lib.rs:78:1
   |
78 | mod document;
   | ^^^^^^^^^^^^

error[E0603]: enum `NumFormat` is private
  --> crates/mobile/src/model.rs:14:52
   |
14 | use wordcraft_doc::numbering::{Counters, ListKind, NumFormat, Numbering};
   |                                                    ^^^^^^^^^ private enum
   |
note: the enum `NumFormat` is defined here
  --> crates/doc/src/numbering.rs:9:5
   |
 9 | use crate::section::NumFormat;
   |     ^^^^^^^^^^^^^^^^^^^^^^^^^

error[E0603]: module `document` is private
  --> crates/mobile/src/sys.rs:41:55
   |
41 |     let doc = serde_json::from_slice::<wordcraft_doc::document::Document>(bytes).unwrap_or_default();
   |                                                       ^^^^^^^^  -------- struct `Document` is not publicly re-exported
   |                                                       |
   |                                                       private module
   |
note: the module `document` is defined here
  --> crates/doc/src/lib.rs:78:1
   |
78 | mod document;
   | ^^^^^^^^^^^^

error[E0603]: module `document` is private
  --> crates/mobile/src/lib.rs:47:46
   |
47 |     pub fn from_document(doc: wordcraft_doc::document::Document) -> Shell {
   |                                              ^^^^^^^^  -------- struct `Document` is not publicly re-exported
   |                                              |
   |                                              private module
   |
note: the module `document` is defined here
  --> crates/doc/src/lib.rs:78:1
   |
78 | mod document;
   | ^^^^^^^^^^^^

error: declaration of an `unsafe` function
  --> crates/mobile/src/sys.rs:19:1
   |
19 | / pub unsafe extern "C" fn hc_new(page: *const c_char) -> *mut Shell {
20 | |     // SAFETY: the caller guarantees `page` is null or a valid NUL-terminated string.
21 | |     let page = if page.is_null() {
22 | |         "letter".to_string()
...  |
26 | |     Box::into_raw(Box::new(Shell::new(&page)))
27 | | }
   | |_^
   |
   = note: requested on the command line with `-F unsafe-code`

error: usage of an `unsafe` block
  --> crates/mobile/src/sys.rs:24:9
   |
24 |         unsafe { CStr::from_ptr(page) }.to_string_lossy().into_owned()
   |         ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

error: declaration of an `unsafe` function
  --> crates/mobile/src/sys.rs:34:1
   |
34 | / pub unsafe extern "C" fn hc_from_json(json: *const u8, len: usize) -> *mut Shell {
35 | |     // SAFETY: the caller guarantees `json` points at `len` readable bytes (or is null).
36 | |     let bytes: &[u8] = if json.is_null() || len == 0 {
37 | |         &[]
...  |
42 | |     Box::into_raw(Box::new(Shell::from_document(doc)))
43 | | }
   | |_^

error: usage of an `unsafe` block
  --> crates/mobile/src/sys.rs:39:9
   |
39 |         unsafe { std::slice::from_raw_parts(json, len) }
   |         ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

error: declaration of an `unsafe` function
  --> crates/mobile/src/sys.rs:53:1
   |
53 | / pub unsafe extern "C" fn hc_request(shell: *mut Shell, input: *const c_char, data: *const u8, len: usize) -> *mut c_char {
54 | |     let Some(shell) = (unsafe { shell.as_mut() }) else {
55 | |         return to_c(r#"{"err":"null shell"}"#.to_string());
56 | |     };
...  |
69 | |     to_c(shell.request(&text, bytes))
70 | | }
   | |_^

error: usage of an `unsafe` block
  --> crates/mobile/src/sys.rs:54:24
   |
54 |     let Some(shell) = (unsafe { shell.as_mut() }) else {
   |                        ^^^^^^^^^^^^^^^^^^^^^^^^^

error: usage of an `unsafe` block
  --> crates/mobile/src/sys.rs:61:9
   |
61 |         unsafe { CStr::from_ptr(input) }.to_string_lossy().into_owned()
   |         ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

error: usage of an `unsafe` block
  --> crates/mobile/src/sys.rs:67:9
   |
67 |         unsafe { std::slice::from_raw_parts(data, len) }
   |         ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

error: declaration of an `unsafe` function
  --> crates/mobile/src/sys.rs:78:1
   |
78 | / pub unsafe extern "C" fn hc_document(shell: *mut Shell) -> *mut c_char {
79 | |     let Some(shell) = (unsafe { shell.as_mut() }) else {
80 | |         return to_c(r#"{"err":"null shell"}"#.to_string());
81 | |     };
82 | |     let doc = serde_json::to_string(&shell.model.doc).unwrap_or_else(|_| "{}".to_string());
83 | |     to_c(doc)
84 | | }
   | |_^

error: usage of an `unsafe` block
  --> crates/mobile/src/sys.rs:79:24
   |
79 |     let Some(shell) = (unsafe { shell.as_mut() }) else {
   |                        ^^^^^^^^^^^^^^^^^^^^^^^^^

error: declaration of an `unsafe` function
  --> crates/mobile/src/sys.rs:91:1
   |
91 | / pub unsafe extern "C" fn hc_free_shell(shell: *mut Shell) {
92 | |     if shell.is_null() {
93 | |         return;
...  |
99 | | }
   | |_^

error: usage of an `unsafe` block
  --> crates/mobile/src/sys.rs:96:5
   |
96 | /     unsafe {
97 | |         drop(Box::from_raw(shell));
98 | |     }
   | |_____^

error: declaration of an `unsafe` function
   --> crates/mobile/src/sys.rs:106:1
    |
106 | / pub unsafe extern "C" fn hc_free(p: *mut c_char) {
107 | |     if p.is_null() {
108 | |         return;
...   |
114 | | }
    | |_^

error: usage of an `unsafe` block
   --> crates/mobile/src/sys.rs:111:5
    |
111 | /     unsafe {
112 | |         drop(CString::from_raw(p));
113 | |     }

--- tail ---
    |            ^^^^^^^^^        ----------
help: consider borrowing here
    |
323 |         let Some(p) = model.paragraph(&path) else { continue };
    |                                       +

error[E0614]: type `u32` cannot be dereferenced
   --> crates/mobile/src/model.rs:697:24
    |
697 |             let cell = *p.0[n - 1] as usize;
    |                        ^^^^^^^^^^^ can't be dereferenced

error[E0308]: mismatched types
  --> crates/mobile/src/lib.rs:67:34
   |
67 |                     self.model = model;
   |                     ----------   ^^^^^ expected `Model`, found `Value`
   |                     |
   |                     expected due to the type of this binding

Some errors have detailed explanations: E0106, E0308, E0432, E0599, E0603, E0614.
For more information about an error, try `rustc --explain E0106`.
warning: `wordcraft-mobile` (lib) generated 1 warning
error: could not compile `wordcraft-mobile` (lib) due to 39 previous errors; 1 warning emitted
warning: build failed, waiting for other jobs to finish...
```
