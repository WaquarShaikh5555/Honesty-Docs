status=101

## failures
test a_table_keeps_its_shape_through_docx ... FAILED
test characters_carry_their_formatting_to_the_file ... ok
test headings_and_styles_change_the_outline ... FAILED
test lists_are_numbered_and_count_through_the_document ... ok
test paragraph_edits_follow_the_apps_caret ... FAILED
test paragraph_formatting_reaches_the_exported_file ... FAILED
test the_apps_text_layer_round_trips_through_the_model ... ok
test the_page_sheet_changes_margins_and_size ... ok
test undo_and_redo_step_through_whole_edits ... ok
test unknown_calls_answer_with_an_error_not_a_panic ... ok
test a_new_document_is_one_empty_paragraph ... ok
test every_export_format_produces_a_plausible_file ... ok
test a_pdf_from_a_long_document_has_pages ... ok

failures:

---- a_table_keeps_its_shape_through_docx stdout ----

thread 'a_table_keeps_its_shape_through_docx' (7768) panicked at crates/mobile/tests/it/main.rs:112:10:
a table survives
note: run with `RUST_BACKTRACE=1` environment variable to display a backtrace

---- headings_and_styles_change_the_outline stdout ----

thread 'headings_and_styles_change_the_outline' (7771) panicked at crates/mobile/tests/it/main.rs:71:5:
assertion `left == right` failed
  left: ["My Diary", "Monday"]
--
failures:
    a_table_keeps_its_shape_through_docx
    headings_and_styles_change_the_outline
    paragraph_edits_follow_the_apps_caret
    paragraph_formatting_reaches_the_exported_file

test result: FAILED. 10 passed; 4 failed; 0 ignored; 0 measured; 0 filtered out; finished in 0.72s

error: test failed, to rerun pass `-p wordcraft-mobile --test it`

## panics
---- a_table_keeps_its_shape_through_docx stdout ----

thread 'a_table_keeps_its_shape_through_docx' (7768) panicked at crates/mobile/tests/it/main.rs:112:10:
a table survives
note: run with `RUST_BACKTRACE=1` environment variable to display a backtrace

---- headings_and_styles_change_the_outline stdout ----

thread 'headings_and_styles_change_the_outline' (7771) panicked at crates/mobile/tests/it/main.rs:71:5:
assertion `left == right` failed
  left: ["My Diary", "Monday"]
 right: ["My Diary", "Monday", "It rained."]

---- paragraph_edits_follow_the_apps_caret stdout ----

thread 'paragraph_edits_follow_the_apps_caret' (7773) panicked at crates/mobile/tests/it/main.rs:227:5:
assertion `left == right` failed
  left: Null
 right: true

---- paragraph_formatting_reaches_the_exported_file stdout ----

thread 'paragraph_formatting_reaches_the_exported_file' (7774) panicked at crates/mobile/tests/it/main.rs:10:5:
call failed: {"err":"unknown call `paragraph`"}


failures:

## summary

---- headings_and_styles_change_the_outline stdout ----

thread 'headings_and_styles_change_the_outline' (7771) panicked at crates/mobile/tests/it/main.rs:71:5:
assertion `left == right` failed
  left: ["My Diary", "Monday"]
 right: ["My Diary", "Monday", "It rained."]

---- paragraph_edits_follow_the_apps_caret stdout ----

thread 'paragraph_edits_follow_the_apps_caret' (7773) panicked at crates/mobile/tests/it/main.rs:227:5:
assertion `left == right` failed
  left: Null
 right: true

---- paragraph_formatting_reaches_the_exported_file stdout ----

thread 'paragraph_formatting_reaches_the_exported_file' (7774) panicked at crates/mobile/tests/it/main.rs:10:5:
call failed: {"err":"unknown call `paragraph`"}


failures:
    a_table_keeps_its_shape_through_docx
    headings_and_styles_change_the_outline
    paragraph_edits_follow_the_apps_caret
    paragraph_formatting_reaches_the_exported_file

test result: FAILED. 10 passed; 4 failed; 0 ignored; 0 measured; 0 filtered out; finished in 0.72s

error: test failed, to rerun pass `-p wordcraft-mobile --test it`
