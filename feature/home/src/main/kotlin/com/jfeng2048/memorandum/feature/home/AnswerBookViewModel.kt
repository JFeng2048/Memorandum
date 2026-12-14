package com.jfeng2048.memorandum.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jfeng2048.memorandum.domain.repository.AnswerPage
import com.jfeng2048.memorandum.domain.repository.AnswerRateLimited
import com.jfeng2048.memorandum.domain.repository.AnswerRepository
import com.jfeng2048.memorandum.domain.repository.ReadingSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BookState(
    val page: AnswerPage? = null,
    val turn: Int = 0,
    val loading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class AnswerBookViewModel @Inject constructor(
    private val answers: AnswerRepository,
    private val settings: ReadingSettings,
) : ViewModel() {
    private val state = MutableStateFlow(BookState())
    val uiState = state.asStateFlow()
    private var job: Job? = null

    init {
        viewModelScope.launch {
            var source = settings.server.value
            settings.server.collect { address ->
                if (address != source) {
                    source = address
                    close()
                }
            }
        }
    }

    fun close() {
        job?.cancel()
        state.value = BookState()
    }

    fun turn() {
        val old = state.value
        if (old.loading) return
        state.value = old.copy(loading = true, error = null)
        job = viewModelScope.launch {
            state.value = try {
                BookState(answers.draw(settings.server.value), old.turn + 1)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AnswerRateLimited) {
                old.copy(error = "翻得有点快，稍后再试")
            } catch (_: Exception) {
                old.copy(error = "暂时读不到答案，请检查网络或服务地址")
            }
        }
    }
}
