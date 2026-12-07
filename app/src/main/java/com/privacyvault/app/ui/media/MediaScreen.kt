package com.privacyvault.app.ui.media

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.privacyvault.app.domain.VaultItem
import com.privacyvault.app.ui.components.BusyOverlay
import com.privacyvault.app.ui.components.EmptyState
import com.privacyvault.app.ui.components.MessageEffect
import com.privacyvault.app.ui.components.OriginalsDeleteDialog
import com.privacyvault.app.ui.components.VaultThumb
import com.privacyvault.app.ui.components.VaultTopBar
import com.privacyvault.app.ui.util.appViewModel
import com.privacyvault.app.ui.util.armGuard

/** OpenMultipleDocuments, but also asks for write access so the originals can be deleted after import. */
class OpenMultipleWithWrite : ActivityResultContracts.OpenMultipleDocuments() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaScreen(onBack: () -> Unit, onOpen: (VaultItem) -> Unit) {
    val vm = appViewModel<PhotosViewModel>()
    val ctx = LocalContext.current
    val items by vm.items.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val pending by vm.pendingOriginals.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var menuFor by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(OpenMultipleWithWrite()) { uris -> vm.importUris(uris) }
    MessageEffect(message, snackbar) { vm.clearMessage() }

    Scaffold(
        topBar = { VaultTopBar("Photos & Videos", onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    ctx.armGuard()
                    picker.launch(arrayOf("image/*", "video/*"))
                },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Import") }
            )
        }
    ) { pad ->
        if (items.isEmpty()) {
            EmptyState(
                Icons.Filled.Image, "No photos or videos yet",
                "Tap Import to encrypt media from your gallery into the vault.",
                Modifier.padding(pad)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.padding(pad).fillMaxSize(),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    Box(
                        Modifier.aspectRatio(1f).clip(RoundedCornerShape(10.dp))
                            .combinedClickable(onClick = { onOpen(item) }, onLongClick = { menuFor = item.id })
                    ) {
                        VaultThumb(item.id, item.isVideo, item.hasThumb, Modifier.fillMaxSize())
                        DropdownMenu(expanded = menuFor == item.id, onDismissRequest = { menuFor = null }) {
                            DropdownMenuItem(text = { Text("Export to Downloads") }, onClick = { menuFor = null; vm.export(item) })
                            DropdownMenuItem(text = { Text("Move to Bin") }, onClick = { menuFor = null; vm.trash(item) })
                        }
                    }
                }
            }
        }
    }
    BusyOverlay(busy)
    OriginalsDeleteDialog(pending) { vm.finishPending(it) }
}
