package com.privacyvault.app.ui.media

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.privacyvault.app.ui.components.BusyOverlay
import com.privacyvault.app.ui.components.EmptyState
import com.privacyvault.app.ui.components.MessageEffect
import com.privacyvault.app.ui.components.OriginalsDeleteDialog
import com.privacyvault.app.ui.components.SearchField
import com.privacyvault.app.ui.components.VaultTopBar
import com.privacyvault.app.ui.util.appViewModel
import com.privacyvault.app.ui.util.armGuard
import com.privacyvault.app.ui.util.formatDate
import com.privacyvault.app.ui.util.formatSize

fun fileIcon(name: String, mime: String): ImageVector = when {
    mime.contains("pdf") || name.endsWith(".pdf", true) -> Icons.Filled.PictureAsPdf
    mime.startsWith("audio/") -> Icons.Filled.Audiotrack
    mime.startsWith("image/") -> Icons.Filled.Image
    mime.startsWith("video/") -> Icons.Filled.Videocam
    mime.contains("zip") || name.endsWith(".zip", true) || name.endsWith(".rar", true) ||
        name.endsWith(".7z", true) || name.endsWith(".tar", true) || name.endsWith(".gz", true) -> Icons.Filled.FolderZip
    name.endsWith(".apk", true) -> Icons.Filled.Android
    else -> Icons.Filled.Description
}

@Composable
fun DocumentsScreen(onBack: () -> Unit) {
    val vm = appViewModel<DocsViewModel>()
    val ctx = LocalContext.current
    val items by vm.items.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val pending by vm.pendingOriginals.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var sortMenu by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(OpenMultipleWithWrite()) { uris -> vm.importUris(uris) }
    MessageEffect(message, snackbar) { vm.clearMessage() }

    Scaffold(
        topBar = {
            VaultTopBar("Documents & Files", onBack, actions = {
                IconButton(onClick = { sortMenu = true }) { Icon(Icons.AutoMirrored.Filled.Sort, "Sort") }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    SortMode.values().forEach { m ->
                        DropdownMenuItem(
                            text = { Text(if (m == sort) "✓ ${m.label}" else m.label) },
                            onClick = { vm.sort.value = m; sortMenu = false }
                        )
                    }
                }
            })
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    ctx.armGuard()
                    picker.launch(arrayOf("*/*"))
                },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Add files") }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            SearchField(query, { vm.query.value = it }, "Search files")
            if (items.isEmpty()) {
                EmptyState(
                    Icons.Filled.Description,
                    if (query.isBlank()) "No files hidden yet" else "No matches",
                    "PDFs, ZIPs, APKs, Word files, audio — any file type can be encrypted here."
                )
            } else {
                LazyColumn {
                    items(items, key = { it.id }) { item ->
                        ListItem(
                            leadingContent = { Icon(fileIcon(item.name, item.mime), null) },
                            headlineContent = { Text(item.name, maxLines = 1) },
                            supportingContent = { Text("${formatSize(item.size)} · ${formatDate(item.addedAt)}") },
                            trailingContent = {
                                IconButton(onClick = { menuFor = item.id }) { Icon(Icons.Filled.MoreVert, "More") }
                                DropdownMenu(expanded = menuFor == item.id, onDismissRequest = { menuFor = null }) {
                                    DropdownMenuItem(text = { Text("Export to Downloads") }, onClick = { menuFor = null; vm.export(item) })
                                    DropdownMenuItem(text = { Text("Move to Bin") }, onClick = { menuFor = null; vm.trash(item) })
                                }
                            }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
    BusyOverlay(busy)
    OriginalsDeleteDialog(pending) { vm.finishPending(it) }
}
