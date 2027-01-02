package pl.pum.topspot.ui.qr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.pum.topspot.data.repository.SpotRepository

data class QrScannerUiState(
    val isImporting: Boolean = false,
    val errorMessage: String? = null
)

class QrScannerViewModel(
    private val userId: Long,
    private val spotRepository: SpotRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QrScannerUiState())
    val uiState: StateFlow<QrScannerUiState> = _uiState.asStateFlow()

    fun onCodeScanned(rawText: String, onImported: (Long) -> Unit) {
        if (_uiState.value.isImporting) return

        val decodedSpot = SpotQrCodec.decodeToSpot(rawText, userId)
        if (decodedSpot == null) {
            _uiState.update {
                it.copy(errorMessage = "Ten kod QR nie zawiera prawidłowego punktu TopSpot.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorMessage = null) }
            try {
                val duplicate = spotRepository.findDuplicateSpot(decodedSpot)
                if (duplicate != null) {
                    _uiState.update {
                        it.copy(
                            isImporting = false,
                            errorMessage = "Masz już ten punkt („${decodedSpot.name}”) w swoim notesie."
                        )
                    }
                    return@launch
                }
                val insertedId = spotRepository.insertImportedSpot(decodedSpot)
                onImported(insertedId)
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorMessage = "Nie udało się zapisać zaimportowanego punktu."
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    class Factory(
        private val userId: Long,
        private val spotRepository: SpotRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QrScannerViewModel(userId, spotRepository) as T
        }
    }
}
