package com.saged.nagham.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.data.Song
import com.saged.nagham.ui.components.EmptyState
import com.saged.nagham.ui.components.ScreenHeader
import com.saged.nagham.ui.components.SongRow
import com.saged.nagham.ui.theme.Surface1
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/**
 * One search box over song titles, artists and albums. Matching is
 * case-insensitive and ignores where in the text it appears.
 */
@Composable
fun SearchScreen(
    results: List<Song>,
    query: String,
    onQuery: (String) -> Unit,
    favourites: Set<Long>,
    currentSongId: Long?,
    onPlay: (Song, List<Song>) -> Unit,
    onFavourite: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The filtering itself happens in the ViewModel, off the main thread and a
    // moment after the last keystroke, so a big library does not stutter.

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = "Search")

        TextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("Songs, artists, albums", color = TextSecondary, fontSize = 14.sp) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Surface1,
                unfocusedContainerColor = Surface1,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = com.saged.nagham.ui.theme.Accent,
            ),
        )

        Spacer(Modifier.height(12.dp))

        when {
            query.trim().isEmpty() -> EmptyState(
                title = "Find something",
                body = "Type a song, an artist or an album name.",
            )

            results.isEmpty() -> EmptyState(
                title = "Nothing matched \"${query.trim()}\"",
                body = "Try a shorter word, or check the Artists tab.",
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(items = results, key = { it.id }) { song ->
                    SongRow(
                        song = song,
                        isFavourite = favourites.contains(song.id),
                        isCurrent = song.id == currentSongId,
                        onClick = { onPlay(song, results) },
                        onFavourite = { onFavourite(song.id) },
                    )
                }
            }
        }
    }
}
