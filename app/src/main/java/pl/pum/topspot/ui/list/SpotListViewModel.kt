package pl.pum.topspot.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.pum.topspot.data.local.PhotoStorage
import pl.pum.topspot.data.local.entity.SpotWithPhotos
import pl.pum.topspot.data.model.GradeConverter
import pl.pum.topspot.data.model.GradeScale
import pl.pum.topspot.data.model.SpotCategory
import pl.pum.topspot.data.repository.AuthRepository
import pl.pum.topspot.data.repository.SpotRepository

data class SpotFilterState(
    val favoritesOnly: Boolean = false,
    val toppedOnly: Boolean = false,
    val selectedCategory: SpotCategory? = null,
    val minLevel: Int = GradeConverter.MIN_LEVEL,
    val maxLevel: Int = GradeConverter.MAX_LEVEL
) {
    val isAllSelected: Boolean
        get() = !favoritesOnly && !toppedOnly
}

data class SpotListUiState(
    val spots: List<SpotWithPhotos> = emptyList(),
    val totalSpotCount: Int = 0,
    val preferredScale: GradeScale = GradeScale.V_SCALE,
    val filters: SpotFilterState = SpotFilterState()
)

@OptIn(ExperimentalCoroutinesApi::class)
class SpotListViewModel(
    private val userId: Long,
    authRepository: AuthRepository,
    private val spotRepository: SpotRepository,
    val photoStorage: PhotoStorage
) : ViewModel() {

    private val filterState = MutableStateFlow(SpotFilterState())

    private val filteredSpots = filterState.flatMapLatest { filter ->
        spotRepository.observeFilteredSpots(
            userId = userId,
            favoritesOnly = filter.favoritesOnly,
            toppedOnly = filter.toppedOnly,
            category = filter.selectedCategory,
            minLevel = filter.minLevel,
            maxLevel = filter.maxLevel
        )
    }

    val uiState: StateFlow<SpotListUiState> = combine(
        filteredSpots,
        spotRepository.observeSpotCount(userId),
        authRepository.currentUser,
        filterState
    ) { spots, totalCount, user, filters ->
        SpotListUiState(
            spots = spots,
            totalSpotCount = totalCount,
            preferredScale = user?.preferredScale ?: GradeScale.V_SCALE,
            filters = filters
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpotListUiState()
    )

    fun selectAllFilter() {
        filterState.update { it.copy(favoritesOnly = false, toppedOnly = false) }
    }

    fun toggleFavoritesOnly() {
        filterState.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun toggleToppedOnly() {
        filterState.update { it.copy(toppedOnly = !it.toppedOnly) }
    }

    fun toggleCategory(category: SpotCategory) {
        filterState.update { state ->
            state.copy(
                selectedCategory = if (state.selectedCategory == category) null else category
            )
        }
    }

    fun onGradeRangeChange(minLevel: Int, maxLevel: Int) {
        val safeMin = minLevel.coerceIn(GradeConverter.MIN_LEVEL, GradeConverter.MAX_LEVEL)
        val safeMax = maxLevel.coerceIn(safeMin, GradeConverter.MAX_LEVEL)
        filterState.update { it.copy(minLevel = safeMin, maxLevel = safeMax) }
    }

    fun toggleFavorite(spotId: Long, currentIsFavorite: Boolean) {
        viewModelScope.launch {
            spotRepository.setFavorite(spotId, userId, !currentIsFavorite)
        }
    }

    class Factory(
        private val userId: Long,
        private val authRepository: AuthRepository,
        private val spotRepository: SpotRepository,
        private val photoStorage: PhotoStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SpotListViewModel(
                userId = userId,
                authRepository = authRepository,
                spotRepository = spotRepository,
                photoStorage = photoStorage
            ) as T
        }
    }
}
