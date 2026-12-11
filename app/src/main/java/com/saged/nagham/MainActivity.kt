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
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.NaghamTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            NaghamTheme {
                Surface(modifier = Modifier.fillMaxSize().background(Ink), color = Ink) {
                    NaghamRoot()
                }
            }
        }
    }
}

/**
 * Decides between the permission screen and the app itself, and asks the phone
 * for access the first time the app opens.
 */
@Composable
private fun NaghamRoot() {
    val context = LocalContext.current
    val viewModel: MainViewModel = viewModel()

    var hasAudioAccess by remember { mutableStateOf(canReadAudio(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasAudioAccess = canReadAudio(context)
    }

    LaunchedEffect(Unit) {
        if (!hasAudioAccess) permissionLauncher.launch(audioPermissions())
    }

    LaunchedEffect(hasAudioAccess) {
        if (hasAudioAccess) viewModel.refresh()
    }

    if (hasAudioAccess) {
        NaghamApp(viewModel)
    } else {
        PermissionScreen(onRequest = { permissionLauncher.launch(audioPermissions()) })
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
