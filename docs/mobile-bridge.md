# The mobile bridge

Honesty Docs' Android app is Jetpack Compose; the document itself — Word styles, numbering,
tables, page setup, character formats, and every file format — is Rust, from the WordCraft
engine this repository is built on. This document is the contract between them.

The crate is `crates/mobile` (`wordcraft-mobile`). It builds as:

* a Rust library, for the host tests (`cargo test -p wordcraft-mobile`);
* a C library (`hc_*` functions in `src/sys.rs`), for any other host;
* a JNI library (`libwordcraft_mobile.so`), which is what the APK loads.

## One shell per document

```rust
let mut shell = Shell::new("letter");          // or Shell::from_document(doc)
let reply: String = shell.request(r#"{"call":"document"}"#, &[]);
```

A `Shell` is a document, its undo history and its file name. It is **not** thread-safe: the
Kotlin side serialises every call through one `Mutex` on a worker thread (`core/Engine.kt`).
Create one per open document and free it when the document closes.

On Android, `com.honesty.docs.core.Native` maps to:

| Kotlin | Rust |
| --- | --- |
| `nativeNew(page)` | `Shell::new(page)` |
| `nativeRestore(json)` | `Shell::from_document(serde_json::from_str(json))` |
| `nativeRequest(handle, request)` | `shell.request(request, &[])` |
| `nativeRequestBytes(handle, request, bytes)` | `shell.request(request, bytes)` |
| `nativeDocument(handle)` | `serde_json::to_string(&shell.model.doc)` |
| `nativeFree(handle)` | `Box::from_raw` |
| `nativeVersion()` | the crate version |

## Requests and replies

A request is one JSON object with a `call` name. A reply is one JSON object: the result, or
`{"err": "what went wrong"}` when the call failed. The Kotlin `Engine.parse` turns an `err`
into an `EngineException`, so no call site has to look.

Paths are **linear paragraph paths**: `"17"` is body block 17; `"3.2.1.0"` is block 0 of the
cell at row 2, column 1 of the table that is body block 3. A table's own path is the block
path only (`"3"`); its cells are addressed through their paragraphs (`"3.2.1.0"`). Offsets are
**byte** offsets into the paragraph's UTF-8 text — Kotlin converts from its UTF-16 caret
offsets at the edge (`String.length` counts UTF-16 units; the bridge uses `toByteArray().size`).

### Reading

| Call | Reply |
| --- | --- |
| `{"call":"document"}` | the whole document view (below) |
| `{"call":"stats"}` | words, characters, pages, paragraphs; plus the document view |
| `{"call":"outline"}` | `[{path, level, title, text}]` for headings and the title |
| `{"call":"labels"}` | `{path: "1."}` for every numbered paragraph |
| `{"call":"catalog"}` | styles, fonts, sizes, colours, highlights, list kinds, page sizes |
| `{"call":"plainText"}` | the body's text, paragraphs on their own lines |
| `{"call":"properties"}` | sets `title`, `author`, `subject`, `keywords` |
| `{"call":"state","path","off","start?","end?"}` | the toolbar's state at a caret/selection |

### The document view

```json
{
  "page": {"size":"letter","w":612,"h":792,"landscape":false,
           "margins":[72,72,72,72],"gutter":0,"header":36,"footer":36},
  "title": "", "author": "", "words": 312, "chars": 1842,
  "fileName": "Letter.docx", "canUndo": true, "canRedo": false,
  "blocks": [
    {"type":"para","path":"0","text":"Dear …",
     "items":[{"text":"Dear ","b":false,"i":false,"u":false,"st":false,
               "color":"#000000","size":11,"font":"Source Serif 4","va":"base"}],
     "p":{"style":"Normal","h":0,"a":"left","li":0,"ri":0,"fi":0,
          "sb":0,"sa":8,"ls":1,"break":false,"keep":false},
     "dir":{...}, "mark":{...}},
    {"type":"table","path":"1","grid":[96,96],"width":192,
     "rows":[{"header":false,"cells":[{"span":1,"shading":null,
              "blocks":[{"type":"para", ...}]}]}]}
  ]
}
```

`items` are the paragraph's formatted pieces: each is a run of text with its own character
formatting. The app turns them into Android spans and back; the core keeps them as Word runs.

### Writing text

| Call | Effect |
| --- | --- |
| `{"call":"items","path","items"}` | replace a paragraph's text layer with formatted pieces |
| `{"call":"insertPara","at","style","text","parent?"}` | a new paragraph at `at` in the body (or in a table cell with `parent`); replies `{path}` |
| `{"call":"deletePara","path"}` | remove a paragraph (the last one in a container is kept) |
| `{"call":"splitPara","path","off"}` | split at a byte offset (Enter); replies the new tail's `{path}` |
| `{"call":"joinBack","path"}` | join into the previous paragraph (Backspace at start); replies `{done,path,caret}` |

### Formatting

| Call | Effect |
| --- | --- |
| `{"call":"format","from":{path,off},"to":{path,off},"patch"}` | character formatting over a range (or at a caret: the paragraph mark) |
| `{"call":"para","paths":[…],"patch"}` | paragraph formatting: `a`, `li`, `ri`, `fi`, `sb`, `sa`, `ls`, `break`, `keep`, `shade` |
| `{"call":"style","paths":[…],"style"}` | a named paragraph style (`Normal`, `Heading1`…, `Title`, `Quote`, `Caption`) |
| `{"call":"heading","paths":[…],"level"}` | heading level 0–6 |
| `{"call":"list","paths":[…],"kind","level","num"}` | start/continue/stop a list; `kind` null removes it; replies the list `num` |
| `{"call":"clear","paths":[…]}` | drop direct run and paragraph formatting |
| `{"call":"borders","paths":[…],"kind":"none|box|all"}` | paragraph borders |
| `{"call":"shadeCell","path","row","col","color"}` | a table cell's fill |
| `{"call":"undo"}` / `{"call":"redo"}` | whole-document history (48 steps) |

Character patch keys: `b`, `i`, `u` (true/false or an underline name), `st`, `color` (`#rrggbb`),
`hl` (`#rrggbb`, or `null` for none), `size` (points), `font`, `va` (`base|sup|sub`), `scale`
(percent), `link`.

### Tables

`{"call":"table","op":…}` with `insert` (`at`, `rows`, `cols`), or `rowAfter`, `rowBefore`,
`colAfter`, `colBefore`, `deleteRow`, `deleteCol`, `header` (with `path`, `row`, `col`).

### Page setup

`{"call":"page","page":{"size":"a4","landscape":true,"margins":[72,72,72,72]}}` — replies the
page setup as stored. Sizes: `letter` 612×792, `a4` 595×842, `legal` 612×1008, `a5` 420×595
points; the page's `w`/`h` swap for landscape.

### Files

`{"call":"open","name","mime","format"?}` with the file bytes answers with the new document
view. The format is taken from the name or MIME type, then from the bytes themselves; the
readers are Word (.docx, .doc), OpenDocument (.odt, .fodt), RTF, Markdown, HTML, LaTeX, plain
text and the app's own JSON.

`{"call":"export","format"}` (word file bytes in `bytes` position) answers

```json
{"format":"docx","name":"Letter.docx","mime":"application/…","size":48210,"base64":"UEsDB…"}
```

Formats: `docx`, `pdf`, `odt`, `rtf`, `html`, `md`, `txt`, `json`.

### Reset

`{"call":"close"}` (or `"reset"`) replaces the shell's document with a new one on the page
named by `page`.

## Behaviour the app relies on

* **Undo is whole-document.** Every structural or formatting call checkpoints the document
  before it changes it, so undo is one step per user action, whatever the call.
* **Replies are the truth.** Whenever the app has doubts (after an insert, a split or an
  undo), it asks for `document` and rebuilds from it. Typing never does this: the app updates
  its own copy of the paragraph immediately and sends the same change, so the page answers at
  typing speed.
* **A closed document is one snapshot.** Undo history is per shell; re-opening a document
  starts a fresh history.
* **Errors never trap the app.** Any malformed request or stale path answers with `err`, and
  the editor shows a dismissible banner rather than losing the caret.
