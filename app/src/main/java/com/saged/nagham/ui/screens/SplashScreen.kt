package com.saged.nagham.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.R
import com.saged.nagham.ui.components.BoardBackdrop
import com.saged.nagham.ui.components.DisplayTitle
import com.saged.nagham.ui.components.MicroLabel
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextSecondary

/**
 * The opening frame: the Nova mark on the glow, then a short fade into Home. It is
 * held to about 600 ms in total, which is long enough to read the mark and short
 * enough not to be in the way.
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val appear = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(durationMillis = 420))
    }

    Box(
        modifier = modifier.fillMaxSize().background(Ink),
        contentAlignment = Alignment.Center,
    ) {
        BoardBackdrop(Modifier.fillMaxSize(), strength = 1.3f, topBias = 0.46f)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer { alpha = appear.value },
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_splash_mark),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(132.dp),
            )
            Spacer(Modifier.height(20.dp))
            DisplayTitle(text = "Nova", size = 30.sp, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            MicroLabel(text = "your music, on this phone", color = TextSecondary)
        }
    }
}
