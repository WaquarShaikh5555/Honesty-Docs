status=101
```
error[E0425]: cannot find function `open_call` in module `cmd`
  --> crates/mobile/src/lib.rs:65:34
   |
65 |             "open" => match cmd::open_call(bytes, request) {
   |                                  ^^^^^^^^^ not found in `cmd`

error[E0425]: cannot find function `export_call` in module `cmd`
  --> crates/mobile/src/lib.rs:72:36
   |
72 |             "export" => match cmd::export_call(&self.model, request) {
   |                                    ^^^^^^^^^^^ not found in `cmd`

error: could not compile `wordcraft-mobile` (lib) due to 2 previous errors; 4 warnings emitted

--- tail ---
   |
   = note: `#[warn(unused_imports)]` (part of `#[warn(unused)]`) on by default

warning: unused import: `para_block`
 --> crates/mobile/src/doc.rs:9:37
  |
9 | use wordcraft_doc::{Path, StoryRef, para_block};
  |                                     ^^^^^^^^^^

warning: unused imports: `int_of` and `s`
  --> crates/mobile/src/doc.rs:13:26
   |
13 | use crate::value::{Json, int_of, s, str_of};
   |                          ^^^^^^  ^

warning: unused import: `Path`
 --> crates/mobile/src/export.rs:4:21
  |
4 | use wordcraft_doc::{Path, StoryRef};
  |                     ^^^^

For more information about this error, try `rustc --explain E0425`.
warning: `wordcraft-mobile` (lib) generated 4 warnings
error: could not compile `wordcraft-mobile` (lib) due to 2 previous errors; 4 warnings emitted
warning: build failed, waiting for other jobs to finish...
```
