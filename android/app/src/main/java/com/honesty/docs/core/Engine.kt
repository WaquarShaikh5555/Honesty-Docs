package com.honesty.docs.core

import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

/**
 * One open document: a handle into the Rust core and every request made against it.
 *
 * The Rust side is not thread-safe by construction (it is a plain Rust struct), so all calls
 * go through [lock] on one worker thread: the editor's UI thread never waits more than the
 * duration of a formatting call, and a save or PDF export runs on [dispatcher].
 */
class Engine(page: String = "letter", restoredJson: String? = null) : AutoCloseable {
    private val handle: AtomicLong =
        AtomicLong(if (restoredJson != null) Native.nativeRestore(restoredJson) else Native.nativeNew(page))

    private val lock = Mutex()
    var dispatcher: CoroutineDispatcher = Dispatchers.Default

    val isOpen: Boolean get() = handle.get() != 0L

    /** Send a request without file bytes. Throws [EngineException] when the core reports `err`. */
    suspend fun request(request: JSONObject): JSONObject = withContext(dispatcher) {
        lock.withLock { parse(Native.nativeRequest(handle.get(), request.toString())) }
    }

    /** Send a request carrying file bytes (open, export). */
    suspend fun request(request: JSONObject, bytes: ByteArray): JSONObject = withContext(dispatcher) {
        lock.withLock { parse(Native.nativeRequestBytes(handle.get(), request.toString(), bytes)) }
    }

    /** The whole document as the core's own JSON: the recovery store and the app's format. */
    suspend fun documentJson(): String = withContext(dispatcher) {
        lock.withLock { Native.nativeDocument(handle.get()) }
    }

    override fun close() {
        val old = handle.getAndSet(0)
        if (old != 0L) runCatching { Native.nativeFree(old) }
    }

    private fun parse(reply: String?): JSONObject {
        val text = reply ?: throw EngineException("the document core returned nothing")
        if (text.isEmpty()) throw EngineException("the document core returned an empty reply")
        val json = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw EngineException("unreadable reply: ${text.take(200)}", e)
        }
        json.optString("err", "").takeIf { it.isNotEmpty() }?.let { throw EngineException(it) }
        return json
    }

    companion object {
        private const val TAG = "HonestyEngine"

        /** True when the native library loaded (it always does on a real device build). */
        val available: Boolean = runCatching { Native.version }.isSuccess

        fun log(message: String) = Log.d(TAG, message)
    }
}

class EngineException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Small readers for the core's replies, so call sites stay short. */
fun JSONObject.obj(key: String): JSONObject? = optJSONObject(key)
fun JSONObject.array(key: String): JSONArray? = optJSONArray(key)
fun JSONObject.str(key: String, fallback: String = ""): String = optString(key, fallback)
fun JSONObject.int(key: String, fallback: Int = 0): Int = optInt(key, fallback)
fun JSONObject.bool(key: String, fallback: Boolean = false): Boolean = optBoolean(key, fallback)
fun JSONObject.dbl(key: String, fallback: Double = 0.0): Double = optDouble(key, fallback)
