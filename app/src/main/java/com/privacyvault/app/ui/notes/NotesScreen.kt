package com.privacyvault.app.ui.notes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.privacyvault.app.ui.components.EmptyState
import com.privacyvault.app.ui.components.SearchField
import com.privacyvault.app.ui.components.VaultTopBar
import com.privacyvault.app.ui.util.appViewModel

private val NotePastels = listOf(
    Color(0xFFFFF59D), Color(0xFFA5D6A7), Color(0xFF90CAF9),
    Color(0xFFF48FB1), Color(0xFFCE93D8), Color(0xFFFFCC80)
)
val NoteInk = Color(0xFF1B1B1B)

/** Index 0 = no color tag (theme surface); 1..6 = Keep-style pastel tags. Returns (background, text). */
@Composable
fun noteColors(index: Int): Pair<Color, Color> =
    if (index in 1..NotePastels.size) NotePastels[index - 1] to NoteInk
    else MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant

const val NOTE_COLOR_COUNT = 7

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val vm = appViewModel<NotesViewModel>()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { VaultTopBar("Secure Notes", onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onOpen(0L) },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("New note") }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            SearchField(query, { vm.query.value = it }, "Search notes")
            if (notes.isEmpty()) {
                EmptyState(
                    Icons.Filled.StickyNote2,
                    if (query.isBlank()) "No notes yet" else "No matches",
                    "Notes are encrypted and can be color-tagged."
                )
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = PaddingValues(12.dp),
                    verticalItemSpacing = 8.dp,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notes, key = { it.id }) { n ->
                        val (bg, fg) = noteColors(n.color)
                        Card(
                            onClick = { onOpen(n.id) },
                            colors = CardDefaults.cardColors(containerColor = bg),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                if (n.title.isNotBlank()) {
                                    Text(n.title, style = MaterialTheme.typography.titleMedium, color = fg, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                if (n.body.isNotBlank()) {
                                    Text(n.body, style = MaterialTheme.typography.bodyMedium, color = fg, maxLines = 8, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
