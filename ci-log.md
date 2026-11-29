status=0
```

--- tail ---
  --> crates/mobile/src/value.rs:96:8
   |
96 | pub fn num_of(v: &Json, name: &str) -> Option<f32> {
   |        ^^^^^^

warning: function `char_of` is never used
   --> crates/mobile/src/value.rs:113:8
    |
113 | pub fn char_of(v: &Json, name: &str) -> Option<char> {
    |        ^^^^^^^

warning: `wordcraft-mobile` (lib) generated 26 warnings (run `cargo fix --lib -p wordcraft-mobile` to apply 3 suggestions)
warning: function `text_of` is never used
  --> crates/mobile/tests/it/main.rs:24:4
   |
24 | fn text_of(view: &Value, index: usize) -> String {
   |    ^^^^^^^
   |
   = note: `#[warn(dead_code)]` (part of `#[warn(unused)]`) on by default

warning: `wordcraft-mobile` (test "it") generated 1 warning
warning: `wordcraft-mobile` (lib test) generated 26 warnings (26 duplicates)
    Finished `test` profile [optimized + debuginfo] target(s) in 1m 17s
  Executable unittests src/lib.rs (target/debug/build/wordcraft-mobile/f8b872d8e1029834/out/wordcraft_mobile-f8b872d8e1029834)
  Executable tests/it/main.rs (target/debug/build/wordcraft-mobile/0d5644d98fdeb9ed/out/it-0d5644d98fdeb9ed)
```
