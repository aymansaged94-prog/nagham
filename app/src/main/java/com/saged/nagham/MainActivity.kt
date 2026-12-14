package com.saged.nagham

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.saged.nagham.ui.MainViewModel
import com.saged.nagham.ui.NaghamApp
import com.saged.nagham.ui.screens.PermissionScreen
import com.saged.nagham.ui.screens.SplashScreen
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.NaghamFonts
import com.saged.nagham.ui.theme.NaghamTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The display serif is looked up by name so a bundled font can be dropped in
        // without touching code; until then this falls back to the platform serif.
        NaghamFonts.resolve(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            NaghamTheme {
                Surface(modifier = Modifier.fillMaxSize().background(Ink), color = Ink) {
                    NovaRoot()
                }
            }
        }
    }
}

/**
 * The splash, then the permission screen or the app itself. The splash is held for
 * 600 ms in all, which is the length the design asks for, and it runs while the
 * phone is being asked for audio access, so nothing is wasted.
 */
@Composable
private fun NovaRoot() {
    val context = LocalContext.current
    val viewModel: MainViewModel = viewModel()

    var hasAudioAccess by remember { mutableStateOf(canReadAudio(context)) }
    var showSplash by remember { mutableStateOf(true) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasAudioAccess = canReadAudio(context)
    }

    LaunchedEffect(Unit) {
        if (!hasAudioAccess) permissionLauncher.launch(audioPermissions())
        delay(600)
        showSplash = false
    }

    LaunchedEffect(hasAudioAccess) {
        if (hasAudioAccess) viewModel.refresh()
    }

    Crossfade(targetState = showSplash, animationSpec = tween(durationMillis = 280), label = "splash") { splash ->
        when {
            splash -> SplashScreen()
            hasAudioAccess -> NaghamApp(viewModel)
            else -> PermissionScreen(onRequest = { permissionLauncher.launch(audioPermissions()) })
        }
    }
}

/** Android 13 changed the audio permission; below that, storage access covers it. */
private fun canReadAudio(context: Context): Boolean {
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

private fun audioPermissions(): Array<String> = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.READ_MEDIA_AUDIO)
        add(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        add(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}.toTypedArray()
