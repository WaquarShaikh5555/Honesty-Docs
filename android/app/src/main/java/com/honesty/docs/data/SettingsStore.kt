package com.honesty.docs.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** Everything the app remembers between runs: preferences, folders and recovery state. */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("honesty_docs", Context.MODE_PRIVATE)

    var theme: String
        get() = prefs.getString("theme", "system") ?: "system"
        set(v) = prefs.edit { putString("theme", v) }

    /** Text size multiplier in the editor (0.8 … 2.0). */
    var textScale: Float
        get() = prefs.getFloat("textScale", 1.0f)
        set(v) = prefs.edit { putFloat("textScale", v.coerceIn(0.75f, 2.0f)) }

    /** The reading font of the editor: "serif", "sans" or "mono". */
    var fontChoice: String
        get() = prefs.getString("fontChoice", "serif") ?: "serif"
        set(v) = prefs.edit { putString("fontChoice", v) }

    /** Line spacing: 1.0, 1.25, 1.5 or 2.0. */
    var lineSpacing: Float
        get() = prefs.getFloat("lineSpacing", 1.3f)
        set(v) = prefs.edit { putFloat("lineSpacing", v) }

    /** The page width of the writing canvas: "phone" (no margins) or "page". */
    var pageWidth: String
        get() = prefs.getString("pageWidth", "phone") ?: "phone"
        set(v) = prefs.edit { putString("pageWidth", v) }

    var showWordCount: Boolean
        get() = prefs.getBoolean("showWordCount", true)
        set(v) = prefs.edit { putBoolean("showWordCount", v) }

    var showTabs: Boolean
        get() = prefs.getBoolean("showTabs", false)
        set(v) = prefs.edit { putBoolean("showTabs", v) }

    var authorName: String
        get() = prefs.getString("author", "") ?: ""
        set(v) = prefs.edit { putString("author", v) }

    var sortOrder: String
        get() = prefs.getString("sort", "recent") ?: "recent"
        set(v) = prefs.edit { putString("sort", v) }

    var viewMode: String
        get() = prefs.getString("viewMode", "list") ?: "list"
        set(v) = prefs.edit { putString("viewMode", v) }

    var onboardingDone: Boolean
        get() = prefs.getBoolean("onboarding", false)
        set(v) = prefs.edit { putBoolean("onboarding", v) }

    var autoSave: Boolean
        get() = prefs.getBoolean("autoSave", true)
        set(v) = prefs.edit { putBoolean("autoSave", v) }

    var spellCheck: Boolean
        get() = prefs.getBoolean("spellCheck", true)
        set(v) = prefs.edit { putBoolean("spellCheck", v) }

    var typewriterScroll: Boolean
        get() = prefs.getBoolean("typewriter", false)
        set(v) = prefs.edit { putBoolean("typewriter", v) }

    var lastDocumentId: String?
        get() = prefs.getString("lastDocument", null)
        set(v) = prefs.edit { putString("lastDocument", v) }

    var lockPinHash: String?
        get() = prefs.getString("lockPin", null)
        set(v) = prefs.edit { putString("lockPin", v) }

    var biometricLock: Boolean
        get() = prefs.getBoolean("biometric", false)
        set(v) = prefs.edit { putBoolean("biometric", v) }

    /** Set when a document was open and the app was killed: the editor recovers it. */
    var recoveryDocumentId: String?
        get() = prefs.getString("recoveryDoc", null)
        set(v) = prefs.edit { putString("recoveryDoc", v) }

    var recoveryText: String?
        get() = prefs.getString("recoveryText", null)
        set(v) = prefs.edit { putString("recoveryText", v) }

    fun read(key: String): String? = prefs.getString(key, null)

    fun write(key: String, value: String) = prefs.edit { putString(key, value) }

    fun clearRecovery() = prefs.edit { remove("recoveryDoc"); remove("recoveryText") }
}
