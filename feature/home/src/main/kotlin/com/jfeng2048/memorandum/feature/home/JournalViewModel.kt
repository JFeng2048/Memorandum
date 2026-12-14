package com.jfeng2048.memorandum.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jfeng2048.memorandum.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class JournalUiState(
    val moods: Map<Int, Mood> = emptyMap(),
    val capsules: List<Capsule> = emptyList(),
    val busy: Boolean = false,
    val error: String? = null,
    val letter: Pair<Capsule, String>? = null,
    val revision: Int = 0,
)

@HiltViewModel
class JournalViewModel @Inject constructor(private val journal: Journal) : ViewModel() {
    private val state = MutableStateFlow(JournalUiState())
    val uiState = state.asStateFlow()

    init {
        combine(journal.moods(), journal.capsules()) { moods, capsules -> moods.associateBy { it.day } to capsules }
            .onEach { (moods, capsules) -> state.update { it.copy(moods = moods, capsules = capsules) } }
            .catch { state.update { it.copy(error = "记录读取失败") } }
            .launchIn(viewModelScope)
    }

    private fun change(action: suspend () -> Unit) {
        if (state.value.busy) return
        state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                action()
                state.update { it.copy(busy = false, revision = it.revision + 1) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                state.update { it.copy(busy = false, error = "操作未完成，请检查日期后重试") }
            }
        }
    }

    fun record(value: Mood) = change { journal.record(value) }
    fun clear(day: Int) = change { journal.clearMood(day) }
    fun seal(title: String, body: String, date: Int) = change { journal.seal(title, body, date) }
    fun remove(id: Long) = change { journal.remove(id) }
    fun open(capsule: Capsule) = change {
        val body = checkNotNull(journal.read(capsule.id))
        state.update { it.copy(letter = capsule to body) }
    }
    fun dismiss() { state.update { it.copy(letter = null, error = null) } }
}
