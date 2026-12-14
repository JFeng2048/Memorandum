package com.jfeng2048.memorandum.feature.entry

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jfeng2048.memorandum.core.navigation.Routes
import com.jfeng2048.memorandum.domain.model.EntryCategory
import com.jfeng2048.memorandum.domain.repository.PersonRepository
import com.jfeng2048.memorandum.domain.repository.EntryPhotos
import com.jfeng2048.memorandum.domain.repository.EntryMedia
import com.jfeng2048.memorandum.domain.repository.Clip
import java.io.File
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 新建 / 编辑词条；新建时默认选中「兴趣爱好」，与原型一致 */
@HiltViewModel
class EntryFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: PersonRepository,
    private val photos: EntryPhotos,
    private val media: EntryMedia,
) : ViewModel() {

    private var personId: Long = savedStateHandle.get<Long>(Routes.ARG_PERSON_ID) ?: 0L
    private val entryId: Long? = savedStateHandle.get<Long>(Routes.ARG_ENTRY_ID)

    private val _uiState = MutableStateFlow(
        EntryFormUiState(isEditing = entryId != null),
    )
    val uiState: StateFlow<EntryFormUiState> = _uiState.asStateFlow()

    private val _effects = Channel<EntryFormEffect>(Channel.BUFFERED)
    val effects: Flow<EntryFormEffect> = _effects.receiveAsFlow()

    init {
        load()
        observeCategories()
    }

    fun onEvent(event: EntryFormEvent) {
        if (_uiState.value.isSaving) return
        when (event) {
            is EntryFormEvent.ChoosePerson -> {
                if (_uiState.value.targets?.none { it.first == event.personId } != false) return
                personId = event.personId
                _uiState.update { it.copy(targets = null, isLoading = true) }
                load()
            }
            is EntryFormEvent.ImportClip -> attach { media.importUri(event.uri) }
            is EntryFormEvent.RemoveClip -> {
                media.discard(event.clip)
                _uiState.update { it.copy(clips = it.clips - event.clip) }
            }
            is EntryFormEvent.Pick -> pick(event.uris)
            is EntryFormEvent.Remove -> _uiState.update { state ->
                state.copy(photos = state.photos.filterIndexed { i, _ -> i != event.index })
            }
            is EntryFormEvent.TitleChanged -> _uiState.update {
                it.copy(title = event.value)
            }

            is EntryFormEvent.CategoryChanged -> _uiState.update {
                it.copy(categoryId = event.categoryId)
            }

            is EntryFormEvent.ContentChanged -> _uiState.update {
                it.copy(content = event.value)
            }

            EntryFormEvent.Save -> save()
        }
    }

    private var sharedHandled = false
    fun shared(uri: String) {
        if (sharedHandled) return
        sharedHandled = true
        attach { media.importUri(uri) }
    }

    fun recording(active: Boolean) { _uiState.update { it.copy(recording = active) } }
    fun recorded(file: File) = attach { media.recorded(file) }

    private fun attach(read: suspend () -> Clip) {
        val state = _uiState.value
        if (state.preparing || state.clips.size >= EntryMedia.LIMIT || state.isSaving) return
        _uiState.update { it.copy(preparing = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching { read() }.onSuccess { clip ->
                _uiState.update { it.copy(clips = it.clips + clip, preparing = false) }
            }.onFailure { error ->
                val message = if (error.message?.contains("100 MB") == true) "单个文件不能超过 100 MB" else "无法读取音视频，请检查文件格式或访问权限"
                _uiState.update { it.copy(preparing = false, errorMessage = message) }
                _effects.send(EntryFormEffect.ShowToast(message))
            }
        }
    }

    override fun onCleared() {
        _uiState.value.clips.forEach(media::discard)
        super.onCleared()
    }

    private fun pick(uris: List<String>) {
        val state = _uiState.value
        if (state.preparing || uris.isEmpty()) return
        val remaining = EntryPhotos.LIMIT - state.photos.size
        _uiState.update { it.copy(preparing = true) }
        viewModelScope.launch {
            val added = uris.take(remaining).mapNotNull { uri -> runCatching { photos.prepare(uri) }.getOrNull() }
            _uiState.update { it.copy(preparing = false, photos = it.photos + added) }
            if (added.size < uris.size) {
                _effects.send(EntryFormEffect.ShowToast(if (uris.size > remaining) "最多保存 4 张照片" else "部分照片无法读取，请重新选择"))
            }
        }
    }

    private fun observeCategories() {
        viewModelScope.launch {
            repository.observeCategories().collect { categories ->
                _uiState.update { state ->
                    val validSelected = state.categoryId?.takeIf { id ->
                        categories.any { it.id == id }
                    } ?: defaultCategoryId(categories)
                    state.copy(categories = categories, categoryId = validSelected)
                }
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            runCatching {
                if (personId == 0L) {
                    val targets = repository.observePeople().first().map { it.id to it.name }
                    _uiState.update { it.copy(isLoading = false, targets = targets) }
                    return@launch
                }
                val person = repository.observePerson(personId).first()
                val entry = entryId?.let { repository.getEntry(it) }
                if (entryId != null) check(entry?.personId == personId) { "词条已不存在" }
                val categories = repository.observeCategories().first()
                val saved = entry?.photoIds.orEmpty().map { photos.load(it) }
                _uiState.update {
                    it.copy(
                        photos = saved,
                        clips = entry?.clips.orEmpty(),
                        isLoading = false,
                        personName = person?.name.orEmpty(),
                        title = entry?.title.orEmpty(),
                        categories = categories,
                        categoryId = entry?.category?.id ?: defaultCategoryId(categories),
                        content = entry?.content.orEmpty(),
                        errorMessage = if (person == null) "没有找到这个人物" else null,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "读取失败",
                    )
                }
            }
        }
    }

    private fun defaultCategoryId(categories: List<EntryCategory>): Long? =
        categories.firstOrNull { it.name == "兴趣爱好" }?.id ?: categories.firstOrNull()?.id

    private fun save() {
        val state = _uiState.value
        val categoryId = state.categoryId ?: return
        if (!state.canSave) return
        val title = state.title.trim().ifEmpty { (state.clips.firstOrNull()?.label ?: "照片") + "随记" }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                if (entryId == null) {
                    repository.createEntry(
                        personId = personId,
                        title = title,
                        photos = state.photos,
                        clips = state.clips,
                        categoryId = categoryId,
                        content = state.content.trim(),
                    )
                } else {
                    repository.updateEntry(
                        entryId = entryId,
                        title = title,
                        photos = state.photos,
                        clips = state.clips,
                        categoryId = categoryId,
                        content = state.content.trim(),
                    )
                }
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false) }
                _effects.send(EntryFormEffect.Saved)
            }.onFailure { error ->
                val message = error.message ?: "保存失败"
                _uiState.update { it.copy(isSaving = false, errorMessage = message) }
                _effects.send(EntryFormEffect.ShowToast(message))
            }
        }
    }
}
