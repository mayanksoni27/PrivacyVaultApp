package com.privacyvault.app.ui.media

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.privacyvault.app.di.AppContainer
import com.privacyvault.app.domain.Category
import com.privacyvault.app.domain.VaultItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SortMode(val label: String) {
    DATE("Date added"), NAME("Name"), SIZE("Size"), TYPE("File type")
}

@OptIn(ExperimentalCoroutinesApi::class)
open class FilesViewModel(private val c: AppContainer, private val category: Int) : ViewModel() {

    val query = MutableStateFlow("")
    val sort = MutableStateFlow(SortMode.DATE)
    val busy = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    val pendingOriginals = MutableStateFlow<List<Uri>>(emptyList())

    val items: StateFlow<List<VaultItem>> = c.session.decoy
        .flatMapLatest { d -> c.repo.files(if (d) 1 else 0, category) }
        .combine(query) { list, q ->
            if (q.isBlank()) list else list.filter { it.name.contains(q.trim(), ignoreCase = true) }
        }
        .combine(sort) { list, s ->
            when (s) {
                SortMode.DATE -> list.sortedByDescending { it.addedAt }
                SortMode.NAME -> list.sortedBy { it.name.lowercase() }
                SortMode.SIZE -> list.sortedByDescending { it.size }
                SortMode.TYPE -> list.sortedBy { it.name.substringAfterLast('.', "").lowercase() }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        busy.value = true
        c.appScope.launch {
            val space = c.session.space()
            val ok = mutableListOf<Uri>()
            uris.forEach { if (c.repo.importUri(it, space, category)) ok += it }
            busy.value = false
            message.value = "Encrypted ${ok.size} of ${uris.size} file(s) into the vault"
            pendingOriginals.value = ok
        }
    }

    fun finishPending(msg: String) {
        pendingOriginals.value = emptyList()
        message.value = msg
    }

    fun trash(item: VaultItem) {
        c.appScope.launch {
            c.repo.trashFile(item.id)
            message.value = "Moved to Bin"
        }
    }

    fun export(item: VaultItem) {
        c.appScope.launch {
            val ok = c.repo.exportFile(item)
            message.value = if (ok) "Saved to Downloads/PrivacyVault" else "Export failed"
        }
    }

    fun clearMessage() {
        message.value = null
    }
}

class PhotosViewModel(c: AppContainer) : FilesViewModel(c, Category.MEDIA)
class DocsViewModel(c: AppContainer) : FilesViewModel(c, Category.DOCS)
