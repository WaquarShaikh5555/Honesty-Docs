package com.honesty.docs

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.honesty.docs.data.Session
import com.honesty.docs.ui.EditorApp
import com.honesty.docs.ui.theme.HonestyTheme

/**
 * The app's only activity. It hosts the Compose shell and receives documents other apps send
 * (`VIEW` and `SEND` intents), which the shell opens on top of whatever screen is showing.
 */
class MainActivity : ComponentActivity() {
    private var incoming: Uri? by mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        incoming = intent?.let { openUriOf(it) }
        setContent {
            HonestyTheme {
                EditorApp(
                    incoming = incoming,
                    onIncomingHandled = { incoming = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openUriOf(intent)?.let { incoming = it }
    }

    /** The document a launch intent carries, if any. */
    private fun openUriOf(intent: Intent): Uri? = when (intent.action) {
        Intent.ACTION_VIEW -> intent.data
        Intent.ACTION_SEND -> @Suppress("DEPRECATION") (intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)
        else -> null
    }

    @Deprecated("Kept for the system file pickers, which answer with a raw activity result.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            com.honesty.docs.ui.REQ_OPEN -> com.honesty.docs.ui.PendingPickers.open?.invoke(uri).also { com.honesty.docs.ui.PendingPickers.open = null }
            com.honesty.docs.ui.REQ_SAVE -> com.honesty.docs.ui.PendingPickers.save?.invoke(uri).also { com.honesty.docs.ui.PendingPickers.save = null }
        }
    }

    override fun onStop() {
        // The editor saves on a debounce while typing and on pause; nothing else to do here.
        super.onStop()
    }
}
