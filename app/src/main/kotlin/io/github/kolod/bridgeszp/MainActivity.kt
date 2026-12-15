package io.github.kolod.bridgeszp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.kolod.bridgeszp.ui.BridgesScreen
import io.github.kolod.bridgeszp.ui.BridgesTheme
import io.github.kolod.bridgeszp.ui.HistoryScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: BridgesViewModel by viewModels {
        BridgesViewModel.factory((application as BridgesApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Poll only while the app is visible; the background worker covers the rest.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.pollWhileVisible() }
        }

        setContent {
            BridgesTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                var showHistory by rememberSaveable { mutableStateOf(false) }

                val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= 33 && savedInstanceState == null &&
                        ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }

                if (showHistory) {
                    BackHandler { showHistory = false }
                    HistoryScreen(state.stored.history, onBack = { showHistory = false })
                } else {
                    BridgesScreen(state, onRefresh = viewModel::refresh, onHistory = { showHistory = true })
                }
            }
        }
    }
}
