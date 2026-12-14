package com.saged.nagham.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.saged.nagham.data.Song
import com.saged.nagham.data.formatDuration
import com.saged.nagham.playback.PlayerState
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.DisplaySerif
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.Magenta
import com.saged.nagham.ui.theme.Surface1
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary
import com.saged.nagham.ui.theme.VioletDeep

/**
 * The glow the boards put behind the top of a screen: violet at the left, a
 * magenta bleed at the right, and a second soft violet pool lower down.
 */
@Composable
fun BoardBackdrop(modifier: Modifier = Modifier, strength: Float = 1f, topBias: Float = 0.34f) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(VioletDeep.copy(alpha = 0.75f * strength), Color.Transparent),
                center = Offset(w * 0.22f, h * topBias * 0.4f),
                radius = w * 1.15f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Magenta.copy(alpha = 0.30f * strength), Color.Transparent),
                center = Offset(w * 1.02f, h * topBias),
                radius = w * 0.82f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Accent.copy(alpha = 0.18f * strength), Color.Transparent),
                center = Offset(w * 0.86f, h * 0.52f),
                radius = w * 0.9f,
            ),
        )
    }
}

/** The wide-tracked small caps the boards use for section labels. */
@Composable
fun MicroLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TextSecondary,
) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = color,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.6.sp,
        maxLines = 1,
    )
}

/** A headline in the display serif, the way the boards set every big title. */
@Composable
fun DisplayTitle(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 32.sp,
    lineHeight: TextUnit = size * 1.12f,
    color: Color = TextPrimary,
    weight: FontWeight = FontWeight.Bold,
    maxLines: Int = 2,
    align: TextAlign = TextAlign.Start,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = DisplaySerif,
        fontSize = size,
        lineHeight = lineHeight,
        fontWeight = weight,
        maxLines = maxLines,
        textAlign = align,
        overflow = TextOverflow.Ellipsis,
    )
}

/** A round glass button with a thin light edge, for chevrons, hearts and menus. */
@Composable
fun RoundIconAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color = TextPrimary,
    selected: Boolean = false,
) {
    GlassSurface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        tint = if (selected) Accent else Color.White,
        blurRadius = 14.dp,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = if (selected) Accent else tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/** A filled accent circle, used for the play button on a card and in the transport row. */
@Composable
fun RoundFab(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(Accent, Magenta.copy(alpha = 0.85f))),
            )
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Album art in a rounded card with a soft glow behind its lower edge, the way the
 * compact player card is drawn.
 */
@Composable
fun GlowArtwork(
    song: Song,
    modifier: Modifier = Modifier,
    corner: Dp = 24.dp,
    sizePx: Int = 900,
) {
    Box(modifier) {
        Box(
            Modifier
                .matchParentSize()
                .padding(top = 10.dp)
                .background(
                    Brush.linearGradient(
                        listOf(Magenta.copy(alpha = 0.42f), Accent.copy(alpha = 0.30f), Color.Transparent),
                    ),
                    RoundedCornerShape(corner),
                )
                .clip(RoundedCornerShape(corner)),
        )
        AlbumArt(
            song = song,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxSize()
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(corner)),
            shape = RoundedCornerShape(corner),
            sizePx = sizePx,
        )
    }
}

/** Elapsed on the left, what is left as -m:ss on the right, under a draggable bar. */
@Composable
fun SeekRow(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val duration = durationMs.coerceAtLeast(1L)
    val fraction = (dragFraction ?: (positionMs.toFloat() / duration.toFloat())).coerceIn(0f, 1f)
    val shown = (fraction * duration).toLong()

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .pointerInput(duration) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDrag = { change, _ ->
                            dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            dragFraction?.let { onSeek((it * duration).toLong()) }
                            dragFraction = null
                        },
                        onDragCancel = { dragFraction = null },
                    )
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val trackY = size.height / 2f
                val barHeight = 3.dp.toPx()
                val radius = CornerRadius(barHeight / 2f)
                drawRoundRect(
                    color = Color(0xFF2A2A34),
                    topLeft = Offset(0f, trackY - barHeight / 2f),
                    size = Size(size.width, barHeight),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = Accent,
                    topLeft = Offset(0f, trackY - barHeight / 2f),
                    size = Size(size.width * fraction, barHeight),
                    cornerRadius = radius,
                )
                drawCircle(
                    color = Color.White,
                    radius = 5.5.dp.toPx(),
                    center = Offset(
                        (size.width * fraction).coerceIn(5.5.dp.toPx(), size.width - 5.5.dp.toPx()),
                        trackY,
                    ),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = formatDuration(shown), color = TextSecondary, fontSize = 11.sp)
            Text(
                text = "-" + formatDuration((duration - shown).coerceAtLeast(0L)),
                color = TextSecondary,
                fontSize = 11.sp,
            )
        }
    }
}

/** Shuffle, previous, play, next, repeat, spaced the way the boards space them. */
@Composable
fun TransportRow(
    state: PlayerState,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onToggleShuffle),
            contentAlignment = Alignment.Center,
        ) {
            NovaIcon(
                glyph = NovaGlyph.SHUFFLE,
                modifier = Modifier.size(22.dp),
                tint = if (state.shuffle) Accent else TextSecondary,
            )
        }

        Icon(
            imageVector = Icons.Rounded.SkipPrevious,
            contentDescription = "Previous",
            tint = TextPrimary,
            modifier = Modifier
                .size(52.dp)
                .clickable(onClick = onPrevious)
                .padding(10.dp),
        )

        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Accent, Magenta.copy(alpha = 0.9f))))
                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                .clickable(onClick = onTogglePlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (state.isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(36.dp),
            )
        }

        Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = "Next",
            tint = TextPrimary,
            modifier = Modifier
                .size(52.dp)
                .clickable(onClick = onNext)
                .padding(10.dp),
        )

        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onCycleRepeat),
            contentAlignment = Alignment.Center,
        ) {
            when (state.repeatMode) {
                Player.REPEAT_MODE_OFF -> NovaIcon(
                    glyph = NovaGlyph.REPEAT,
                    modifier = Modifier.size(22.dp),
                    tint = TextSecondary,
                )
                Player.REPEAT_MODE_ALL -> NovaIcon(
                    glyph = NovaGlyph.REPEAT,
                    modifier = Modifier.size(22.dp),
                    tint = Accent,
                )
                else -> NovaIcon(
                    glyph = NovaGlyph.REPEAT_ONE,
                    modifier = Modifier.size(22.dp),
                    tint = Accent,
                )
            }
        }
    }
}

/** The little bar with the current track that sits above a list or a screen. */
@Composable
fun MiniPlayerBar(
    state: PlayerState,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = state.song ?: return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Surface1.copy(alpha = 0.92f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(
            song = song,
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(12.dp),
            sizePx = 160,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artistOrUnknown,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onTogglePlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (state.isPlaying) "Pause" else "Play",
                tint = TextPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** A serif section title with an optional small pill action on the right. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DisplayTitle(
            text = title,
            modifier = Modifier.weight(1f),
            size = 19.sp,
            maxLines = 1,
        )
        if (action != null && onAction != null) {
            Text(
                text = action,
                color = TextPrimary,
                fontSize = 11.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

/** One track line: cover, title, artist, and the length on the right. */
@Composable
fun TrackRow(
    song: Song,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    showPlay: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isCurrent) Accent.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(
            song = song,
            modifier = Modifier.size(46.dp),
            shape = RoundedCornerShape(12.dp),
            sizePx = 160,
        )
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (isCurrent) Accent else TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artistOrUnknown,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showPlay) {
            RoundFab(
                icon = Icons.Rounded.PlayArrow,
                description = "Play ${song.title}",
                onClick = onClick,
                size = 34.dp,
                iconSize = 18.dp,
            )
        } else {
            Text(
                text = formatDuration(song.durationMs),
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

/** A square cover card with a title underneath, for the horizontal carousels. */
@Composable
fun CarouselCard(
    song: Song,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    size: Dp = 148.dp,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
) {
    Column(modifier = modifier.width(size).clickable(onClick = onClick)) {
        Box {
            AlbumArt(
                song = song,
                modifier = Modifier.size(size),
                shape = RoundedCornerShape(22.dp),
                sizePx = 480,
            )
            overlay?.invoke(this)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A circular artist portrait with the name under it. */
@Composable
fun ArtistAvatar(
    name: String,
    song: Song?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
) {
    Column(
        modifier = modifier.width(size + 16.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            if (song != null) {
                AlbumArt(
                    song = song,
                    modifier = Modifier.size(size),
                    shape = CircleShape,
                    sizePx = 240,
                )
            } else {
                Box(
                    Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(Surface1),
                )
            }
            Box(
                Modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = name,
            color = TextSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A feature card: cover, then a title and a two-line description of what it holds. */
@Composable
fun FeatureCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    song: Song? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Surface1.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        if (song != null) {
            AlbumArt(
                song = song,
                modifier = Modifier.fillMaxWidth().height(96.dp),
                shape = RoundedCornerShape(16.dp),
                sizePx = 420,
            )
            Spacer(Modifier.height(10.dp))
        }
        DisplayTitle(text = title, size = 15.sp, maxLines = 1, weight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text(
            text = subtitle,
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The small pill of the app mark, used on the splash and the home wordmark. */
@Composable
fun NovaMark(modifier: Modifier = Modifier, size: Dp = 84.dp) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        listOf(Magenta.copy(alpha = 0.55f), Accent.copy(alpha = 0.30f), Color.Transparent),
                    ),
                    CircleShape,
                ),
        )
        Box(
            Modifier
                .size(size * 0.78f)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Accent, Magenta)))
                .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = androidx.compose.ui.res.painterResource(id = com.saged.nagham.R.drawable.ic_widget_note),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.36f),
            )
        }
    }
}

/** A switch in a glass row, with the reason it exists spelt out underneath. */
@Composable
fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Surface1.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (enabled) TextPrimary else TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(3.dp))
            Text(text = subtitle, color = TextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Spacer(Modifier.width(10.dp))
        androidx.compose.material3.Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = Accent,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color(0xFF2A2A34),
            ),
        )
    }
}

/** A tappable row with a title, a small subtitle and an optional value on the right. */
@Composable
fun SettingRow(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    value: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Surface1.copy(alpha = 0.55f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (onClick != null) TextPrimary else TextPrimary.copy(alpha = 0.75f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(3.dp))
                Text(text = subtitle, color = TextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Text(text = value, color = TextSecondary, fontSize = 12.sp)
        }
    }
}

/** A pill for a preset or a segmented choice. */
@Composable
fun ChoicePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = if (selected) Color.White else TextSecondary,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Accent else Surface1)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** The page background: near-black with the glow on top. */
@Composable
fun BoardPage(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier.fillMaxSize().background(Ink)) {
        BoardBackdrop(Modifier.fillMaxSize())
        content()
    }
}

/** Three bars that stand for a song being played, used by the now-playing rows. */
@Composable
fun PlayingMarker(modifier: Modifier = Modifier, tint: Color = Accent) {
    NovaIcon(glyph = NovaGlyph.PLAYING, modifier = modifier.size(width = 16.dp, height = 16.dp), tint = tint)
}

/** A filled heart, kept here so both players draw it the same way. */
@Composable
fun HeartIcon(filled: Boolean, modifier: Modifier = Modifier, tint: Color = TextPrimary) {
    Icon(
        imageVector = Icons.Rounded.Favorite,
        contentDescription = if (filled) "Remove from favourites" else "Add to favourites",
        tint = if (filled) Accent else tint,
        modifier = modifier,
    )
}
