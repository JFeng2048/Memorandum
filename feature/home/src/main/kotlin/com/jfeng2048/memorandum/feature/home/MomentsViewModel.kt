package com.jfeng2048.memorandum.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jfeng2048.memorandum.domain.model.PersonEntry
import com.jfeng2048.memorandum.domain.repository.PersonRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Moment(val name: String, val entry: PersonEntry)

data class MomentsUiState(
    val people: List<Pair<Long, String>> = emptyList(),
    val moments: List<Moment> = emptyList(),
    val question: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class MomentsViewModel @Inject constructor(private val repository: PersonRepository) : ViewModel() {
    private val state = MutableStateFlow(MomentsUiState())
    val uiState = state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observePeople().catch { state.update { it.copy(error = "暂时无法读取记录") } }
                .collect { people ->
                    val moments = people.flatMap { person -> person.entries.map { Moment(person.name, it) } }
                        .sortedByDescending { it.entry.createdAt }
                    state.update { it.copy(people = people.map { p -> p.id to p.name }, moments = moments) }
                }
        }
    }

    fun compose(question: String?) {
        if (!state.value.saving) state.update { it.copy(question = question, saved = false, error = null) }
    }

    fun save(person: Long?, answer: String) {
        val question = state.value.question ?: return
        if (state.value.saving || answer.isBlank()) return
        state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            runCatching { repository.saveMoment(person, question, answer.trim()) }
                .onSuccess { state.update { it.copy(question = null, saving = false, saved = true) } }
                .onFailure { state.update { it.copy(saving = false, error = "没能保存，请重新选择人物再试") } }
        }
    }
}
