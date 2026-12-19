package com.folkpatch.shlauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.folkpatch.shlauncher.shortcut.ShortcutHelper
import com.folkpatch.shlauncher.ui.ScriptLauncherApp
import com.folkpatch.shlauncher.ui.theme.ScriptLauncherTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            ScriptLauncherTheme {
                ScriptLauncherApp(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == ShortcutHelper.ACTION_RUN) {
            intent.getStringExtra(ShortcutHelper.EXTRA_ENTRY_ID)?.let { vm.runById(it) }
        }
    }
}
