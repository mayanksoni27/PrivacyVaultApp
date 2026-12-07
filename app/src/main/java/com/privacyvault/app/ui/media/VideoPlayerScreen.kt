package com.privacyvault.app.ui.media

import android.net.Uri
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.privacyvault.app.ui.util.vaultApp
import java.io.File

/**
 * ExoPlayer needs a seekable source, so the video is decrypted into the app-private cache directory
 * (not visible to other apps) and that temp file is deleted when the player closes, the vault locks, or the app restarts.
 */
@Composable
fun VideoPlayerScreen(id: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val repo = ctx.vaultApp().container.repo
    val state = produceState<Pair<Boolean, File?>>(false to null, id) {
        value = true to repo.decryptVideo(id)
    }
    val (done, file) = state.value

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            !done -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            file == null -> Text("Couldn't open this video", color = Color.White, modifier = Modifier.align(Alignment.Center))
            else -> {
                val player = androidx.compose.runtime.remember(file) {
                    ExoPlayer.Builder(ctx).build().apply {
                        setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                        prepare()
                        playWhenReady = true
                    }
                }
                DisposableEffect(player) {
                    onDispose {
                        player.release()
                        file.delete()
                    }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { c ->
                        PlayerView(c).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            this.player = player
                            useController = true
                        }
                    }
                )
            }
        }
        IconButton(onClick = onBack, modifier = Modifier.padding(8.dp).align(Alignment.TopStart)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
        }
    }
}
