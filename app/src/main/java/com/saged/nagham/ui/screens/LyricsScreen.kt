package com.saged.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.playback.PlayerState
import com.saged.nagham.ui.LyricsUiState
import com.saged.nagham.ui.components.BoardBackdrop
import com.saged.nagham.ui.components.DisplayTitle
import com.saged.nagham.ui.components.MicroLabel
import com.saged.nagham.ui.components.MiniPlayerBar
import com.saged.nagham.ui.components.RoundIconAction
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/**
 * Lyrics, full screen over the glow: the line being sung is bright and bold and the
 * rest sit back a little, and the pane follows the music on its own. When the file
 * has no timestamps every line is shown evenly, and when there are no lyrics at all
 * the screen says so instead of staying blank.
 */
@Composable
fun LyricsScreen(
    state: PlayerState,
    lyricsState: LyricsUiState,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val song = state.song

    val activeIndex = remember(lyricsState, state.positionMs) {
        when (lyricsState) {
            is LyricsUiState.Ready -> lyricsState.lyrics.activeLine(state.positionMs)
            else -> -1
        }
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            val target = (activeIndex - 2).coerceAtLeast(0)
            runCatching { listState.animateScrollToItem(target) }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Ink)) {
        BoardBackdrop(Modifier.fillMaxSize(), strength = 1.4f, topBias = 0.3f)

        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconAction(
                    icon = Icons.Rounded.ArrowBack,
                    description = "Back",
                    onClick = onBack,
                )
                Column(
                    Modifier.weight(1f).padding(start = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MicroLabel(text = "lyrics")
                    if (song != null) {
                        Text(
                            text = song.title,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(0.dp).fillMaxWidth(0f))
                Box(Modifier.height(40.dp).fillMaxWidth(0.001f))
            }

            when (lyricsState) {
                is LyricsUiState.Loading, LyricsUiState.Idle -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "Looking for the words…", color = TextSecondary, fontSize = 13.sp)
                    }
                }

                is LyricsUiState.Missing -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            DisplayTitle(text = "No lyrics for this song", size = 20.sp, maxLines = 2)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = lyricsState.message,
                                color = TextSecondary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                is LyricsUiState.Ready -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 30.dp, vertical = 40.dp),
                    ) {
                        itemsIndexed(lyricsState.lyrics.lines) { index, line ->
                            val isActive = index == activeIndex
                            Text(
                                text = line.text,
                                color = if (isActive) TextPrimary else TextSecondary.copy(alpha = 0.55f),
                                fontSize = if (isActive) 20.sp else 16.sp,
                                lineHeight = if (isActive) 28.sp else 24.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(vertical = 7.dp),
                            )
                        }
                    }

                    if (!lyricsState.lyrics.synced) {
                        Text(
                            text = "This file has no timestamps, so nothing is highlighted.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 30.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            MiniPlayerBar(
                state = state,
                onOpen = onOpenPlayer,
                onTogglePlay = onTogglePlay,
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}
