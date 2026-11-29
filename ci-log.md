status=101
```
[1m[33mwarning[0m[1m: unused workspace dependency `aes`[0m
   [1m[94m--> [0mCargo.toml:119:1
    [1m[94m|[0m
[1m[94m119[0m [1m[94m|[0m aes = "0.9"
    [1m[94m|[0m [1m[33m^^^[0m
    [1m[94m|[0m
    [1m[94m= [0m[1mnote[0m: `cargo::unused_workspace_dependencies` is set to `warn` by default
[1m[96mhelp[0m: consider removing the workspace dependency `aes`
[1m[33mwarning[0m[1m: unused workspace dependency `arboard`[0m
   [1m[94m--> [0mCargo.toml:140:1
    [1m[94m|[0m
[1m[94m140[0m [1m[94m|[0m arboard = { version = "3.7", default-features = false, features = ["wayland-data-control"] }
    [1m[94m|[0m [1m[33m^^^^^^^[0m
    [1m[94m|[0m
[1m[96mhelp[0m: consider removing the workspace dependency `arboard`
[1m[33mwarning[0m[1m: unused workspace dependency `hmac`[0m
   [1m[94m--> [0mCargo.toml:122:1
    [1m[94m|[0m
[1m[94m122[0m [1m[94m|[0m hmac = "0.13"
    [1m[94m|[0m [1m[33m^^^^[0m
    [1m[94m|[0m
[1m[96mhelp[0m: consider removing the workspace dependency `hmac`
[1m[33mwarning[0m[1m: unused workspace dependency `miniz_oxide`[0m
   [1m[94m--> [0mCargo.toml:110:1
    [1m[94m|[0m
[1m[94m110[0m [1m[94m|[0m miniz_oxide = "0.9"
    [1m[94m|[0m [1m[33m^^^^^^^^^^^[0m
    [1m[94m|[0m
[1m[96mhelp[0m: consider removing the workspace dependency `miniz_oxide`
[1m[33mwarning[0m[1m: unused workspace dependency `sha1`[0m
   [1m[94m--> [0mCargo.toml:120:1
    [1m[94m|[0m
[1m[94m120[0m [1m[94m|[0m sha1 = "0.11"
    [1m[94m|[0m [1m[33m^^^^[0m
    [1m[94m|[0m
[1m[96mhelp[0m: consider removing the workspace dependency `sha1`
[1m[33mwarning[0m[1m: unused workspace dependency `sha2`[0m
   [1m[94m--> [0mCargo.toml:121:1
    [1m[94m|[0m
[1m[94m121[0m [1m[94m|[0m sha2 = "0.11"
    [1m[94m|[0m [1m[33m^^^^[0m
    [1m[94m|[0m
[1m[96mhelp[0m: consider removing the workspace dependency `sha2`
[1m[33mwarning[0m[1m: unused field `rust-version` in `workspace.package`[0m
  [1m[94m--> [0mCargo.toml:19:1
   [1m[94m|[0m
[1m[94m19[0m [1m[94m|[0m rust-version = "1.95"
   [1m[94m|[0m [1m[33m^^^^^^^^^^^^[0m
   [1m[94m|[0m
   [1m[94m= [0m[1mnote[0m: `cargo::unused_workspace_package_fields` is set to `warn` by default
[1m[96mhelp[0m: consider removing the field `workspace.package.rust-version`
[1m[33mwarning[0m[1m: unused field `repository` in `workspace.package`[0m
  [1m[94m--> [0mCargo.toml:20:1
   [1m[94m|[0m
[1m[94m20[0m [1m[94m|[0m repository = "https://github.com/storytold/wordcraft"
   [1m[94m|[0m [1m[33m^^^^^^^^^^[0m
   [1m[94m|[0m
[1m[96mhelp[0m: consider removing the field `workspace.package.repository`
[1m[33mwarning[0m: workspace (manifest) generated 8 warnings
[1m[92m    Updating[0m git repository `https://github.com/storytold/egui.git`
[1m[92m    Updating[0m git repository `https://github.com/storytold/craft-libs`
[1m[92m    Updating[0m git repository `https://github.com/storytold/winit.git`
[1m[92m    Updating[0m crates.io index
[1m[92m    Updating[0m git repository `https://github.com/storytold/winprint.rs`
[1m[92m    Updating[0m git repository `https://github.com/storytold/winprint.rs`
[1m[92m    Updating[0m git repository `https://github.com/storytold/harfbuzz.git`
[1m[92m    Updating[0m git repository `https://github.com/storytold/vectorcraft.git`
[1m[33mwarning[0m: patch `egui_demo_lib v0.37.0 (https://github.com/storytold/egui.git?rev=932a73b28560acb1a695533307b2cd0d66a42081#932a73b2)` was not used in the crate graph
[1m[33mwarning[0m: patch `egui_inspection v0.37.0 (https://github.com/storytold/egui.git?rev=932a73b28560acb1a695533307b2cd0d66a42081#932a73b2)` was not used in the crate graph
[1m[33mwarning[0m: patch `egui_system_font_provider v0.37.0 (https://github.com/storytold/egui.git?rev=932a73b28560acb1a695533307b2cd0d66a42081#932a73b2)` was not used in the crate graph
[1m[33mwarning[0m: patch `hayro v0.7.1 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)` was not used in the crate graph
[1m[96mhelp[0m: Check that the patched package version and available features are compatible
      with the dependency requirements. If the patch has a different version from
      what is locked in the Cargo.lock file, run `cargo update` to use the new
      version. This may also occur with an optional dependency that is not enabled.
[1m[92m     Locking[0m 11 packages to highest Rust 1.100.1 compatible versions
[1m[92m      Adding[0m cesu8 v1.1.0
[1m[92m      Adding[0m jni v0.21.1 [1m[33m(available: v0.22.4)[0m
[1m[92m      Adding[0m windows-sys v0.45.0
[1m[92m      Adding[0m windows-targets v0.42.2
[1m[92m      Adding[0m windows_aarch64_gnullvm v0.42.2
[1m[92m      Adding[0m windows_aarch64_msvc v0.42.2
[1m[92m      Adding[0m windows_i686_gnu v0.42.2
[1m[92m      Adding[0m windows_i686_msvc v0.42.2
[1m[92m      Adding[0m windows_x86_64_gnu v0.42.2
[1m[92m      Adding[0m windows_x86_64_gnullvm v0.42.2
[1m[92m      Adding[0m windows_x86_64_msvc v0.42.2
[1m[92m Downloading[0m crates ...
[1m[92m  Downloaded[0m alloc-no-stdlib v3.0.0
[1m[92m  Downloaded[0m adler2 v2.0.1
[1m[92m  Downloaded[0m alloc-no-stdlib v2.0.4
[1m[92m  Downloaded[0m alloc-stdlib v0.2.4
[1m[92m  Downloaded[0m serde_spanned v1.1.3
[1m[92m  Downloaded[0m sha1 v0.11.0
[1m[92m  Downloaded[0m aes v0.9.3
[1m[92m  Downloaded[0m sha1 v0.10.7
[1m[92m  Downloaded[0m crossbeam-utils v0.8.23
[1m[92m  Downloaded[0m cpubits v0.1.1
[1m[92m  Downloaded[0m byteorder-lite v0.1.0
[1m[92m  Downloaded[0m hybrid-array v0.4.15
[1m[92m  Downloaded[0m sha2 v0.11.1
[1m[92m  Downloaded[0m bytemuck_derive v1.12.1
[1m[92m  Downloaded[0m crypto-common v0.2.2
[1m[92m  Downloaded[0m getrandom v0.4.3
[1m[92m  Downloaded[0m roxmltree v0.21.2
[1m[92m  Downloaded[0m bytemuck v1.25.2
[1m[92m  Downloaded[0m stable_deref_trait v1.2.1
[1m[92m  Downloaded[0m unicode-normalization v0.1.26
[1m[92m  Downloaded[0m simd-adler32 v0.3.10
[1m[92m  Downloaded[0m crypto-common v0.1.7
[1m[92m  Downloaded[0m cpufeatures v0.2.17
[1m[92m  Downloaded[0m multiversion-macros v0.8.1
[1m[92m  Downloaded[0m simdutf8 v0.1.5
[1m[92m  Downloaded[0m md-5 v0.10.6
[1m[92m  Downloaded[0m cpufeatures v0.3.1
[1m[92m  Downloaded[0m arrayref v0.3.9
[1m[92m  Downloaded[0m siphasher v1.0.4
[1m[92m  Downloaded[0m color_quant v1.1.0
[1m[92m  Downloaded[0m strict-num v0.1.1
[1m[92m  Downloaded[0m thiserror-impl v2.0.21
[1m[92m  Downloaded[0m unicode-linebreak v0.1.5
[1m[92m  Downloaded[0m quick-error v2.0.1
[1m[92m  Downloaded[0m scopeguard v1.2.0
[1m[92m  Downloaded[0m zerofrom v0.1.8
[1m[92m  Downloaded[0m md4 v0.11.0
[1m[92m  Downloaded[0m lebe v0.5.3
[1m[92m  Downloaded[0m target-features v0.1.6
[1m[92m  Downloaded[0m thiserror v2.0.21
[1m[92m  Downloaded[0m toml_writer v1.2.0+spec-1.1.0
[1m[92m  Downloaded[0m bit_field v0.10.4
[1m[92m  Downloaded[0m cfg-if v1.0.5
[1m[92m  Downloaded[0m alloc-stdlib v0.3.0
[1m[92m  Downloaded[0m subsetter v0.2.6
[1m[92m  Downloaded[0m zerofrom-derive v0.1.8
[1m[92m  Downloaded[0m block-buffer v0.10.4
[1m[92m  Downloaded[0m inout v0.2.2
[1m[92m  Downloaded[0m multiversion_no_op v1.0.0
[1m[92m  Downloaded[0m rustc-hash v2.1.3
[1m[92m  Downloaded[0m version_check v0.9.5
[1m[92m  Downloaded[0m toml_datetime v1.1.3+spec-1.1.0
[1m[92m  Downloaded[0m equivalent v1.0.2
[1m[92m  Downloaded[0m float-cmp v0.9.0
[1m[92m  Downloaded[0m synstructure v0.14.0
[1m[92m  Downloaded[0m cipher v0.5.2
[1m[92m  Downloaded[0m itoa v1.0.18
[1m[92m  Downloaded[0m digest v0.10.7
[1m[92m  Downloaded[0m multiversion v0.8.1
[1m[92m  Downloaded[0m block-buffer v0.12.1
[1m[92m  Downloaded[0m core_detect v1.0.0
[1m[92m  Downloaded[0m zeroize v1.9.1
[1m[92m  Downloaded[0m cmov v0.5.4
[1m[92m  Downloaded[0m crossbeam-deque v0.8.8
[1m[92m  Downloaded[0m fax v0.2.7
[1m[92m  Downloaded[0m yoke-derive v0.8.4
[1m[92m  Downloaded[0m zmij v1.0.23
[1m[92m  Downloaded[0m wuff v0.2.9
[1m[92m  Downloaded[0m smallvec v1.16.2
[1m[92m  Downloaded[0m toml_parser v1.1.7+spec-1.1.0
[1m[92m  Downloaded[0m unicode-script v0.5.8
[1m[92m  Downloaded[0m xmp-writer v0.3.3
[1m[92m  Downloaded[0m yoke v0.8.4
[1m[92m  Downloaded[0m zune-inflate v0.2.54
[1m[92m  Downloaded[0m unicode-bidi v0.3.18
[1m[92m  Downloaded[0m unicode-ident v1.0.26
[1m[92m  Downloaded[0m weezl v0.1.12
[1m[92m  Downloaded[0m zune-core v0.5.3
[1m[92m  Downloaded[0m polycool v0.4.0
[1m[92m  Downloaded[0m zune-jpegxl v0.5.2
[1m[92m  Downloaded[0m tiny-skia-path v0.12.0
[1m[92m  Downloaded[0m tinyvec v1.13.3
[1m[92m  Downloaded[0m toml v1.1.8+spec-1.1.0
[1m[92m  Downloaded[0m generic-array v0.14.7
[1m[92m  Downloaded[0m serde_core v1.0.229
[1m[92m  Downloaded[0m digest v0.11.3
[1m[92m  Downloaded[0m quote v1.0.47
[1m[92m  Downloaded[0m autocfg v1.5.1
[1m[92m  Downloaded[0m ryu v1.0.23
[1m[92m  Downloaded[0m serde_derive v1.0.229
[1m[92m  Downloaded[0m typenum v1.20.1
[1m[92m  Downloaded[0m zune-jpeg v0.5.15
[1m[92m  Downloaded[0m tiff v0.11.3
[1m[92m  Downloaded[0m unicode-segmentation v1.13.3
[1m[92m  Downloaded[0m crc32fast v1.5.2
[1m[92m  Downloaded[0m rustversion v1.0.23
[1m[92m  Downloaded[0m crossbeam-epoch v0.9.21
[1m[92m  Downloaded[0m fdeflate v0.3.7
[1m[92m  Downloaded[0m typed-path v0.13.0
[1m[92m  Downloaded[0m arrayvec v0.7.8
[1m[92m  Downloaded[0m font-types v0.11.3
[1m[92m  Downloaded[0m imagesize v0.14.0
[1m[92m  Downloaded[0m font-types v0.12.7
[1m[92m  Downloaded[0m gif v0.14.2
[1m[92m  Downloaded[0m zerocopy-derive v0.8.61
[1m[92m  Downloaded[0m either v1.19.0
[1m[92m  Downloaded[0m hmac v0.13.0
[1m[92m  Downloaded[0m once_cell v1.21.4
[1m[92m  Downloaded[0m ctutils v0.4.7
[1m[92m  Downloaded[0m getrandom v0.3.4
[1m[92m  Downloaded[0m jpeg-encoder v0.7.1
[1m[92m  Downloaded[0m chardetng v1.0.0
[1m[92m  Downloaded[0m half v2.7.1
[1m[92m  Downloaded[0m log v0.4.34
[1m[92m  Downloaded[0m num-traits v0.2.19
[1m[92m  Downloaded[0m rayon-core v1.13.0
[1m[92m  Downloaded[0m serde_json v1.0.154
[1m[92m  Downloaded[0m winnow v1.0.4
[1m[92m  Downloaded[0m zlib-rs v0.6.8
[1m[92m  Downloaded[0m bitflags v2.13.2
[1m[92m  Downloaded[0m const-oid v0.10.2
[1m[92m  Downloaded[0m skrifa v0.42.1
[1m[92m  Downloaded[0m zip v9.1.0
[1m[92m  Downloaded[0m write-fonts v0.48.1
[1m[92m  Downloaded[0m skrifa v0.47.0
[1m[92m  Downloaded[0m syn v3.0.6
[1m[92m  Downloaded[0m syn v2.0.119
[1m[92m  Downloaded[0m zerocopy v0.8.61
[1m[92m  Downloaded[0m miniz_oxide v0.9.1
[1m[92m  Downloaded[0m image-webp v0.2.4
[1m[92m  Downloaded[0m qoi v0.4.1
[1m[92m  Downloaded[0m proc-macro2 v1.0.107
[1m[92m  Downloaded[0m flate2 v1.1.10
[1m[92m  Downloaded[0m bytes v1.12.1
[1m[92m  Downloaded[0m miniz_oxide v0.8.9
[1m[92m  Downloaded[0m base64 v0.22.1
[1m[92m  Downloaded[0m euclid v0.22.14
[1m[92m  Downloaded[0m base64 v0.23.1
[1m[92m  Downloaded[0m serde v1.0.229
[1m[92m  Downloaded[0m hayro-jpeg2000 v0.3.5
[1m[92m  Downloaded[0m memchr v2.8.3
[1m[92m  Downloaded[0m indexmap v2.14.2
[1m[92m  Downloaded[0m bumpalo v3.20.3
[1m[92m  Downloaded[0m png v0.18.1
[1m[92m  Downloaded[0m hashbrown v0.17.1
[1m[92m  Downloaded[0m kurbo v0.13.1
[1m[92m  Downloaded[0m rayon v1.12.0
[1m[92m  Downloaded[0m moxcms v0.8.1
[1m[92m  Downloaded[0m brotli-decompressor v5.0.3
[1m[92m  Downloaded[0m quick-xml v0.41.0
[1m[92m  Downloaded[0m fearless_simd v0.4.1
[1m[92m  Downloaded[0m chrono v0.4.45
[1m[92m  Downloaded[0m brotli-decompressor v6.3.1
[1m[92m  Downloaded[0m harfrust v0.13.3
[1m[92m  Downloaded[0m exr v1.74.3
[1m[92m  Downloaded[0m image v0.25.10
[1m[92m  Downloaded[0m read-fonts v0.39.2
[1m[92m  Downloaded[0m encoding_rs v0.8.42
[1m[92m  Downloaded[0m read-fonts v0.43.3
[1m[92m  Downloaded[0m read-fonts v0.44.0
[1m[92m  Downloaded[0m libc v0.2.191
[1m[92m  Downloaded[0m pxfm v0.1.30
[1m[92m  Downloaded[0m pdf-writer v0.15.0
[1m[92m   Compiling[0m proc-macro2 v1.0.107
[1m[92m   Compiling[0m unicode-ident v1.0.26
[1m[92m   Compiling[0m quote v1.0.47
[1m[92m   Compiling[0m cfg-if v1.0.5
[1m[92m   Compiling[0m serde_core v1.0.229
[1m[92m   Compiling[0m simd-adler32 v0.3.10
[1m[92m   Compiling[0m serde v1.0.229
[1m[92m   Compiling[0m adler2 v2.0.1
[1m[92m   Compiling[0m memchr v2.8.3
[1m[92m   Compiling[0m miniz_oxide v0.9.1
[1m[92m   Compiling[0m syn v3.0.6
[1m[92m   Compiling[0m crc32fast v1.5.2
[1m[92m   Compiling[0m thiserror v2.0.21
[1m[92m   Compiling[0m zlib-rs v0.6.8
[1m[92m   Compiling[0m autocfg v1.5.1
[1m[92m   Compiling[0m syn v2.0.119
[1m[92m   Compiling[0m num-traits v0.2.19
[1m[92m   Compiling[0m typenum v1.20.1
[1m[92m   Compiling[0m quick-xml v0.41.0
[1m[92m   Compiling[0m flate2 v1.1.10
[1m[92m   Compiling[0m zerocopy v0.8.61
[1m[92m   Compiling[0m log v0.4.34
[1m[92m   Compiling[0m zune-core v0.5.3
[1m[92m   Compiling[0m quick-error v2.0.1
[1m[92m   Compiling[0m weezl v0.1.12
[1m[92m   Compiling[0m bitflags v2.13.2
[1m[92m   Compiling[0m zune-jpeg v0.5.15
[1m[92m   Compiling[0m itoa v1.0.18
[1m[92m   Compiling[0m miniz_oxide v0.8.9
[1m[92m   Compiling[0m zmij v1.0.23
[1m[92m   Compiling[0m fdeflate v0.3.7
[1m[92m   Compiling[0m byteorder-lite v0.1.0
[1m[92m   Compiling[0m serde_json v1.0.154
[1m[92m   Compiling[0m color_quant v1.1.0
[1m[92m   Compiling[0m fax v0.2.7
[1m[92m   Compiling[0m gif v0.14.2
[1m[92m   Compiling[0m image-webp v0.2.4
[1m[92m   Compiling[0m png v0.18.1
[1m[92m   Compiling[0m serde_derive v1.0.229
[1m[92m   Compiling[0m bytemuck_derive v1.12.1
[1m[92m   Compiling[0m thiserror-impl v2.0.21
[1m[92m   Compiling[0m bytemuck v1.25.2
[1m[92m   Compiling[0m chrono v0.4.45
[1m[92m   Compiling[0m pxfm v0.1.30
[1m[92m   Compiling[0m zerocopy-derive v0.8.61
[1m[92m   Compiling[0m moxcms v0.8.1
[1m[92m   Compiling[0m smallvec v1.16.2
[1m[92m   Compiling[0m craft-xml v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m qoi v0.4.1
[1m[92m   Compiling[0m hybrid-array v0.4.15
[1m[92m   Compiling[0m arrayvec v0.7.8
[1m[92m   Compiling[0m equivalent v1.0.2
[1m[92m   Compiling[0m hashbrown v0.17.1
[1m[92m   Compiling[0m libc v0.2.191
[1m[92m   Compiling[0m indexmap v2.14.2
[1m[92m   Compiling[0m polycool v0.4.0
[1m[92m   Compiling[0m base64 v0.23.1
[1m[92m   Compiling[0m rustversion v1.0.23
[1m[92m   Compiling[0m kurbo v0.13.1
[1m[92m   Compiling[0m unicode-segmentation v1.13.3
[1m[92m   Compiling[0m crossbeam-utils v0.8.23
[1m[92m   Compiling[0m crypto-common v0.2.2
[1m[92m   Compiling[0m crossbeam-epoch v0.9.21
[1m[92m   Compiling[0m getrandom v0.4.3
[1m[92m   Compiling[0m encoding_rs v0.8.42
[1m[92m   Compiling[0m roxmltree v0.21.2
[1m[92m   Compiling[0m cmov v0.5.4
[1m[92m   Compiling[0m crossbeam-deque v0.8.8
[1m[92m   Compiling[0m craft-math v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m ctutils v0.4.7
[1m[92m   Compiling[0m block-buffer v0.12.1
[1m[92m   Compiling[0m typed-path v0.13.0
[1m[92m   Compiling[0m half v2.7.1
[1m[92m   Compiling[0m scopeguard v1.2.0
[1m[92m   Compiling[0m tiff v0.11.3
[1m[92m   Compiling[0m multiversion_no_op v1.0.0
[1m[92m   Compiling[0m core_detect v1.0.0
[1m[92m   Compiling[0m simdutf8 v0.1.5
[1m[92m   Compiling[0m rayon-core v1.13.0
[1m[92m   Compiling[0m target-features v0.1.6
[1m[92m   Compiling[0m const-oid v0.10.2
[1m[92m   Compiling[0m digest v0.11.3
[1m[92m   Compiling[0m image v0.25.10
[1m[92m   Compiling[0m zip v9.1.0
[1m[92m   Compiling[0m craft-wordmodel v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m craft-codepage v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m craft-zip v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m alloc-no-stdlib v3.0.0
[1m[92m   Compiling[0m cpufeatures v0.3.1
[1m[92m   Compiling[0m alloc-stdlib v0.3.0
[1m[92m   Compiling[0m multiversion-macros v0.8.1
[1m[92m   Compiling[0m version_check v0.9.5
[1m[92m   Compiling[0m either v1.19.0
[1m[92m   Compiling[0m rayon v1.12.0
[1m[92m   Compiling[0m generic-array v0.14.7
[1m[92m   Compiling[0m brotli-decompressor v6.3.1
[1m[92m   Compiling[0m craft-tiff v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m zune-inflate v0.2.54
[1m[92m   Compiling[0m lebe v0.5.3
[1m[92m   Compiling[0m fearless_simd v0.4.1
[1m[92m   Compiling[0m multiversion v0.8.1
[1m[92m   Compiling[0m bit_field v0.10.4
[1m[92m   Compiling[0m exr v1.74.3
[1m[92m   Compiling[0m hayro-jpeg2000 v0.3.5
[1m[92m   Compiling[0m craft-metadata v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m craft-dds v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m sha1 v0.11.0
[1m[92m   Compiling[0m inout v0.2.2
[1m[92m   Compiling[0m craft-jpeg v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m zune-jpegxl v0.5.2
[1m[92m   Compiling[0m jpeg-encoder v0.7.1
[1m[92m   Compiling[0m getrandom v0.3.4
[1m[92m   Compiling[0m craft-image-codecs v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m cipher v0.5.2
[1m[92m   Compiling[0m craft-flow v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m font-types v0.12.7
[1m[92m   Compiling[0m font-types v0.11.3
[1m[92m   Compiling[0m synstructure v0.14.0
[1m[92m   Compiling[0m once_cell v1.21.4
[1m[92m   Compiling[0m cpubits v0.1.1
[1m[92m   Compiling[0m craft-cfb v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m aes v0.9.3
[1m[92m   Compiling[0m read-fonts v0.39.2
[1m[92m   Compiling[0m wordcraft-geom v0.18.1 (/home/runner/work/Honesty-Docs/Honesty-Docs/crates/geom)
[1m[92m   Compiling[0m sha2 v0.11.1
[1m[92m   Compiling[0m craft-metafile v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m hmac v0.13.0
[1m[92m   Compiling[0m alloc-no-stdlib v2.0.4
[1m[92m   Compiling[0m unicode-bidi v0.3.18
[1m[92m   Compiling[0m zeroize v1.9.1
[1m[92m   Compiling[0m alloc-stdlib v0.2.4
[1m[92m   Compiling[0m wordcraft-doc v0.18.1 (/home/runner/work/Honesty-Docs/Honesty-Docs/crates/doc)
[1m[92m   Compiling[0m zerofrom-derive v0.1.8
[1m[92m   Compiling[0m crypto-common v0.1.7
[1m[92m   Compiling[0m block-buffer v0.10.4
[1m[92m   Compiling[0m chardetng v1.0.0
[1m[92m   Compiling[0m winnow v1.0.4
[1m[92m   Compiling[0m toml_parser v1.1.7+spec-1.1.0
[1m[92m   Compiling[0m craft-mime v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m zerofrom v0.1.8
[1m[92m   Compiling[0m digest v0.10.7
[1m[92m   Compiling[0m brotli-decompressor v5.0.3
[1m[92m   Compiling[0m write-fonts v0.48.1
[1m[92m   Compiling[0m skrifa v0.42.1
[1m[92m   Compiling[0m read-fonts v0.43.3
[1m[92m   Compiling[0m read-fonts v0.44.0
[1m[92m   Compiling[0m yoke-derive v0.8.4
[1m[92m   Compiling[0m craft-opc v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
[1m[92m   Compiling[0m craft-drawingml v0.1.0 (https://github.com/storytold/craft-libs?rev=7097741460d683b4ddf1ba78026e7759f2d5ee21#70977414)
```
