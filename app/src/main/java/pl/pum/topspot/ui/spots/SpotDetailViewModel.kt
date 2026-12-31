package pl.pum.topspot.ui.spots

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.pum.topspot.data.local.PhotoStorage
import pl.pum.topspot.data.local.entity.SpotWithPhotos
import pl.pum.topspot.data.model.GradeScale
import pl.pum.topspot.data.repository.AuthRepository
import pl.pum.topspot.data.repository.SpotRepository

data class SpotDetailUiState(
    val spotWithPhotos: SpotWithPhotos? = null,
    val preferredScale: GradeScale = GradeScale.V_SCALE,
    val isLoaded: Boolean = false
)

class SpotDetailViewModel(
    private val userId: Long,
    private val spotId: Long,
    authRepository: AuthRepository,
    private val spotRepository: SpotRepository,
    val photoStorage: PhotoStorage
) : ViewModel() {

    val uiState: StateFlow<SpotDetailUiState> = combine(
        spotRepository.observeSpot(spotId, userId),
        authRepository.currentUser
    ) { spotWithPhotos, user ->
        SpotDetailUiState(
            spotWithPhotos = spotWithPhotos,
            preferredScale = user?.preferredScale ?: GradeScale.V_SCALE,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpotDetailUiState()
    )

    fun incrementAttempts() {
        viewModelScope.launch {
            spotRepository.incrementAttempts(spotId, userId)
        }
    }

    fun decrementAttempts() {
        viewModelScope.launch {
            spotRepository.decrementAttempts(spotId, userId)
        }
    }

    fun incrementTops() {
        viewModelScope.launch {
            spotRepository.incrementTops(spotId, userId)
        }
    }

    fun decrementTops() {
        viewModelScope.launch {
            spotRepository.decrementTops(spotId, userId)
        }
    }

    fun toggleFavorite() {
        val current = uiState.value.spotWithPhotos?.spot ?: return
        viewModelScope.launch {
            spotRepository.setFavorite(spotId, userId, !current.isFavorite)
        }
    }

    fun deleteSpot(onDeleted: () -> Unit) {
        viewModelScope.launch {
            spotRepository.deleteSpot(spotId, userId)
            onDeleted()
        }
    }

    class Factory(
        private val userId: Long,
        private val spotId: Long,
        private val authRepository: AuthRepository,
        private val spotRepository: SpotRepository,
        private val photoStorage: PhotoStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SpotDetailViewModel(
                userId = userId,
                spotId = spotId,
                authRepository = authRepository,
                spotRepository = spotRepository,
                photoStorage = photoStorage
            ) as T
        }
    }
}
