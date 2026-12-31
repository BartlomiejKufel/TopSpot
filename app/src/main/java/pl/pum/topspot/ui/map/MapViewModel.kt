package pl.pum.topspot.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pl.pum.topspot.data.local.MapViewport
import pl.pum.topspot.data.local.SessionManager
import pl.pum.topspot.data.local.entity.SpotWithPhotos
import pl.pum.topspot.data.model.GradeScale
import pl.pum.topspot.data.repository.AuthRepository
import pl.pum.topspot.data.repository.SpotRepository

data class MapUiState(
    val spots: List<SpotWithPhotos> = emptyList(),
    val preferredScale: GradeScale = GradeScale.V_SCALE
)

class MapViewModel(
    userId: Long,
    authRepository: AuthRepository,
    spotRepository: SpotRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    val uiState: StateFlow<MapUiState> = combine(
        spotRepository.observeAllSpots(userId),
        authRepository.currentUser
    ) { spots, user ->
        MapUiState(
            spots = spots,
            preferredScale = user?.preferredScale ?: GradeScale.V_SCALE
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MapUiState()
    )

    fun loadInitialViewport(): MapViewport {
        return sessionManager.loadMapViewport() ?: DEFAULT_VIEWPORT
    }

    fun saveViewport(latitude: Double, longitude: Double, zoom: Double) {
        sessionManager.saveMapViewport(latitude, longitude, zoom)
    }

    companion object {
        // Domyślny środek mapy (Sokoliki / Rudawy Janowickie)
        val DEFAULT_VIEWPORT = MapViewport(
            latitude = 50.8692,
            longitude = 15.8684,
            zoom = 12.5
        )
    }

    class Factory(
        private val userId: Long,
        private val authRepository: AuthRepository,
        private val spotRepository: SpotRepository,
        private val sessionManager: SessionManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MapViewModel(userId, authRepository, spotRepository, sessionManager) as T
        }
    }
}
