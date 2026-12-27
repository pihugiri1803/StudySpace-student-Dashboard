package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.userFriendlyFirestoreError
import com.example.data.AiMessage
import com.example.data.AiMode
import com.example.data.AiRole
import com.example.data.AiStudyRepository
import com.example.data.StudySpaceRepository
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val mode: AiMode, val text: String) : AiStreamState
    data class Error(val message: String, val lastPrompt: String, val lastMode: AiMode) : AiStreamState
}

class AiAssistantViewModel(
    private val aiRepository: AiStudyRepository,
    private val storageRepository: StudySpaceRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedMode = MutableStateFlow(AiMode.DOUBT)
    val selectedMode: StateFlow<AiMode> = _selectedMode.asStateFlow()

    private val _draftPrompt = MutableStateFlow("")
    val draftPrompt: StateFlow<String> = _draftPrompt.asStateFlow()

    private val _streamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val streamState: StateFlow<AiStreamState> = _streamState.asStateFlow()

    val messagesState: StateFlow<UiState<List<AiMessage>>> =
        storageRepository.observeAiMessages(currentUserId)
            .map<List<AiMessage>, UiState<List<AiMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Failed to observe AI messages", rootError)
                emit(UiState.Error(userFriendlyFirestoreError(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun selectMode(mode: AiMode) {
        _selectedMode.value = mode
    }

    fun updateDraft(text: String) {
        _draftPrompt.value = text
    }

    fun prefillForNoteSummary(noteTitle: String, noteContent: String) {
        _selectedMode.value = AiMode.SUMMARIZE
        _draftPrompt.value = "Summarize my notes titled \"$noteTitle\":\n\n$noteContent"
    }

    fun dismissError() {
        if (_streamState.value is AiStreamState.Error) {
            _streamState.value = AiStreamState.Idle
        }
    }

    fun sendMessage(
        promptOverride: String? = null,
        modeOverride: AiMode? = null,
        studentContext: String = ""
    ) {
        val prompt = (promptOverride ?: _draftPrompt.value).trim()
        val mode = modeOverride ?: _selectedMode.value
        if (prompt.isBlank()) return
        if (_streamState.value is AiStreamState.Loading || _streamState.value is AiStreamState.Streaming) {
            return
        }

        val historySnapshot = (messagesState.value as? UiState.Success)?.data.orEmpty()
        _draftPrompt.value = ""
        _streamState.value = AiStreamState.Loading

        viewModelScope.launch {
            storageRepository.addAiMessage(currentUserId, AiRole.USER, mode, prompt)
            try {
                val reply = aiRepository.streamReply(
                    mode = mode,
                    userPrompt = prompt,
                    recentHistory = historySnapshot,
                    studentContext = studentContext,
                    onChunk = { accumulated ->
                        _streamState.value = AiStreamState.Streaming(mode, accumulated)
                    }
                )
                if (reply.isNotBlank()) {
                    storageRepository.addAiMessage(currentUserId, AiRole.MODEL, mode, reply)
                    _streamState.value = AiStreamState.Idle
                } else {
                    _streamState.value = AiStreamState.Error(
                        message = "The AI assistant returned an empty response. Please try again.",
                        lastPrompt = prompt,
                        lastMode = mode
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out after fallback", e)
                _streamState.value = AiStreamState.Error(
                    message = "Request timed out. Please check your connection and try again.",
                    lastPrompt = prompt,
                    lastMode = mode
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _streamState.value = AiStreamState.Error(
                    message = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "AI assistant could not respond right now.",
                    lastPrompt = prompt,
                    lastMode = mode
                )
            }
        }
    }

    fun clearHistory() {
        val ids = (messagesState.value as? UiState.Success)?.data?.map { it.id }.orEmpty()
        viewModelScope.launch {
            storageRepository.clearAiHistory(currentUserId, ids)
        }
    }

    companion object {
        private const val TAG = "AiAssistantVM"
    }
}
