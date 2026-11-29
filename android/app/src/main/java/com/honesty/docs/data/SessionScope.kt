package com.honesty.docs.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * One long-lived scope for document sessions: a session outlives the screen that shows it
 * (rotating the phone, stepping into the settings) but not the process.
 */
object SessionScope {
    private var scope: CoroutineScope? = null

    fun main(): CoroutineScope = scope ?: CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { scope = it }

    fun cancelAll() {
        scope?.cancel()
        scope = null
    }
}
