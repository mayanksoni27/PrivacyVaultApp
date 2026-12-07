package com.privacyvault.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.privacyvault.app.di.AppContainer
import com.privacyvault.app.domain.Note
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModel(private val c: AppContainer) : ViewModel() {

    val query = MutableStateFlow("")

    val notes: StateFlow<List<Note>> = c.session.decoy
        .flatMapLatest { d -> c.repo.notes(if (d) 1 else 0) }
        .combine(query) { list, q ->
            if (q.isBlank()) list else list.filter {
                it.title.contains(q.trim(), true) || it.body.contains(q.trim(), true)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun get(id: Long): Note? = c.repo.getNote(id)

    fun save(id: Long, title: String, body: String, color: Int) {
        if (title.isBlank() && body.isBlank()) return
        c.appScope.launch { c.repo.saveNote(id, c.session.space(), title.trim(), body, color) }
    }

    fun trash(id: Long) {
        if (id == 0L) return
        c.appScope.launch { c.repo.trashNote(id) }
    }
}
