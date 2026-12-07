package com.privacyvault.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.privacyvault.app.di.AppContainer
import com.privacyvault.app.domain.Category
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class DashState(val media: Int = 0, val docs: Int = 0, val contacts: Int = 0, val notes: Int = 0, val bin: Int = 0)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(c: AppContainer) : ViewModel() {
    val state: StateFlow<DashState> = c.session.decoy.flatMapLatest { d ->
        val s = if (d) 1 else 0
        combine(
            c.repo.fileCount(s, Category.MEDIA),
            c.repo.fileCount(s, Category.DOCS),
            c.repo.contactCount(s),
            c.repo.noteCount(s),
            c.repo.binCount(s)
        ) { m, d2, ct, n, b -> DashState(m, d2, ct, n, b) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashState())
}
