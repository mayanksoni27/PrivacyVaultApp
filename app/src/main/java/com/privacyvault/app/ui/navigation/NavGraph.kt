package com.privacyvault.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.privacyvault.app.ui.bin.BinScreen
import com.privacyvault.app.ui.contacts.ContactsScreen
import com.privacyvault.app.ui.dashboard.DashboardScreen
import com.privacyvault.app.ui.media.DocumentsScreen
import com.privacyvault.app.ui.media.ImageViewerScreen
import com.privacyvault.app.ui.media.MediaScreen
import com.privacyvault.app.ui.media.VideoPlayerScreen
import com.privacyvault.app.ui.notes.NoteEditorScreen
import com.privacyvault.app.ui.notes.NotesScreen
import com.privacyvault.app.ui.settings.IntruderLogsScreen
import com.privacyvault.app.ui.settings.SettingsScreen

object Routes {
    const val DASH = "dashboard"
    const val PHOTOS = "photos"
    const val DOCS = "docs"
    const val CONTACTS = "contacts"
    const val NOTES = "notes"
    const val NOTE = "note/{id}"
    const val BIN = "bin"
    const val SETTINGS = "settings"
    const val INTRUDERS = "intruders"
    const val IMAGE = "image/{id}"
    const val VIDEO = "video/{id}"
}

@Composable
fun VaultNavHost() {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }

    NavHost(
        navController = nav,
        startDestination = Routes.DASH,
        enterTransition = { slideInHorizontally(tween(280)) { it / 6 } + fadeIn(tween(280)) },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(280)) },
        popExitTransition = { slideOutHorizontally(tween(280)) { it / 6 } + fadeOut(tween(280)) }
    ) {
        composable(Routes.DASH) { DashboardScreen(onNavigate = { nav.navigate(it) }) }
        composable(Routes.PHOTOS) {
            MediaScreen(
                onBack = back,
                onOpen = { item -> nav.navigate(if (item.isVideo) "video/${item.id}" else "image/${item.id}") }
            )
        }
        composable(Routes.DOCS) { DocumentsScreen(onBack = back) }
        composable(Routes.CONTACTS) { ContactsScreen(onBack = back) }
        composable(Routes.NOTES) { NotesScreen(onBack = back, onOpen = { nav.navigate("note/$it") }) }
        composable(
            Routes.NOTE,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry -> NoteEditorScreen(noteId = entry.arguments?.getLong("id") ?: 0L, onBack = back) }
        composable(Routes.BIN) { BinScreen(onBack = back) }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = back, onIntruders = { nav.navigate(Routes.INTRUDERS) })
        }
        composable(Routes.INTRUDERS) { IntruderLogsScreen(onBack = back) }
        composable(
            Routes.IMAGE,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry -> ImageViewerScreen(id = entry.arguments?.getString("id").orEmpty(), onBack = back) }
        composable(
            Routes.VIDEO,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry -> VideoPlayerScreen(id = entry.arguments?.getString("id").orEmpty(), onBack = back) }
    }
}
