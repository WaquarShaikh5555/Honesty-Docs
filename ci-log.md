status=101
```
error: expected item after doc comment
   --> crates/mobile/src/cmd.rs:311:1
    |
311 | /// Save or share: produce the file bytes for a format.
    | ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^ this doc comment doesn't document anything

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

error[E0425]: cannot find function `fonts_ready` in this scope
  --> crates/mobile/src/layout.rs:17:8
   |
17 |     if fonts_ready() {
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

error[E0277]: the size for values of type `str` cannot be known at compilation time
  --> crates/mobile/src/lib.rs:70:21
   |
70 |                 Err(e) => error_json(&e),
   |                     ^ doesn't have a size known at compile-time
   |
   = help: the trait `Sized` is not implemented for `str`
   = note: all local variables must have a statically known size

error[E0277]: the size for values of type `str` cannot be known at compilation time
  --> crates/mobile/src/lib.rs:70:17
   |
70 |                 Err(e) => error_json(&e),
   |                 ^^^^^^ doesn't have a size known at compile-time
   |
   = help: the trait `Sized` is not implemented for `str`
note: required by a bound in `Err`
  --> /rustc/20ddd01716a87c0fcf06ae4752d85a4abc15bcdf/library/core/src/result.rs:567:4

error[E0277]: the size for values of type `str` cannot be known at compilation time
  --> crates/mobile/src/lib.rs:74:21
   |
74 |                 Err(e) => error_json(&e),
   |                     ^ doesn't have a size known at compile-time
   |
   = help: the trait `Sized` is not implemented for `str`
   = note: all local variables must have a statically known size

error[E0277]: the size for values of type `str` cannot be known at compilation time
  --> crates/mobile/src/lib.rs:74:17
   |
74 |                 Err(e) => error_json(&e),
   |                 ^^^^^^ doesn't have a size known at compile-time
   |
   = help: the trait `Sized` is not implemented for `str`
note: required by a bound in `Err`
  --> /rustc/20ddd01716a87c0fcf06ae4752d85a4abc15bcdf/library/core/src/result.rs:567:4

error[E0277]: the size for values of type `str` cannot be known at compilation time
  --> crates/mobile/src/lib.rs:85:25
   |
85 |                     Err(e) => error_json(&e),
   |                         ^ doesn't have a size known at compile-time
   |
   = help: the trait `Sized` is not implemented for `str`
   = note: all local variables must have a statically known size

error[E0277]: the size for values of type `str` cannot be known at compilation time
  --> crates/mobile/src/lib.rs:85:21
   |
85 |                     Err(e) => error_json(&e),
   |                     ^^^^^^ doesn't have a size known at compile-time
   |
   = help: the trait `Sized` is not implemented for `str`
note: required by a bound in `Err`
  --> /rustc/20ddd01716a87c0fcf06ae4752d85a4abc15bcdf/library/core/src/result.rs:567:4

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

Some errors have detailed explanations: E0277, E0308, E0425, E0502, E0599, E0609, E0614.
For more information about an error, try `rustc --explain E0277`.
error: could not compile `wordcraft-mobile` (lib) due to 16 previous errors; 3 warnings emitted

--- tail ---
  --> crates/mobile/src/lib.rs:85:21
   |
85 |                     Err(e) => error_json(&e),
   |                     ^^^^^^ doesn't have a size known at compile-time
   |
   = help: the trait `Sized` is not implemented for `str`
note: required by a bound in `Err`
  --> /rustc/20ddd01716a87c0fcf06ae4752d85a4abc15bcdf/library/core/src/result.rs:567:4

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

Some errors have detailed explanations: E0277, E0308, E0425, E0502, E0599, E0609, E0614.
For more information about an error, try `rustc --explain E0277`.
warning: `wordcraft-mobile` (lib) generated 3 warnings
error: could not compile `wordcraft-mobile` (lib) due to 16 previous errors; 3 warnings emitted
warning: build failed, waiting for other jobs to finish...
```
