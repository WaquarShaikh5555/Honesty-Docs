package com.honesty.docs.core

/**
 * The Rust document core, loaded from `libwordcraft_mobile.so`.
 *
 * A handle is created per open document ([nativeNew] / [nativeRestore]) and freed with
 * [nativeFree]. Every call takes and answers JSON; see `docs/mobile-bridge.md`. Methods are
 * called from a worker thread (see [Engine]) but a handle is only ever used by one at a time.
 */
object Native {
    init {
        System.loadLibrary("wordcraft_mobile")
    }

    external fun nativeNew(page: String): Long
    external fun nativeRestore(json: String): Long
    external fun nativeRequest(shell: Long, request: String): String
    external fun nativeRequestBytes(shell: Long, request: String, data: ByteArray): String
    external fun nativeDocument(shell: Long): String
    external fun nativeFree(shell: Long)
    external fun nativeVersion(): String

    /** The engine version, for About and crash reports. */
    val version: String by lazy {
        runCatching { nativeVersion() }.getOrDefault("unavailable")
    }
}
