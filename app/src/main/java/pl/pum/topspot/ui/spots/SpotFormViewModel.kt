package pl.pum.topspot.ui.spots

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.pum.topspot.data.local.PhotoStorage
import pl.pum.topspot.data.model.GradeConverter
import pl.pum.topspot.data.model.GradeScale
import pl.pum.topspot.data.model.SpotCategory
import pl.pum.topspot.data.repository.AuthRepository
import pl.pum.topspot.data.repository.PhotoItemInput
import pl.pum.topspot.data.repository.SpotRepository

data class SpotFormUiState(
    val spotId: Long? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val name: String = "",
    val category: SpotCategory = SpotCategory.BOULDER,
    val preferredScale: GradeScale = GradeScale.V_SCALE,
    val gradeV: String = "V3",
    val gradeFr: String = GradeConverter.vToDefaultFrench("V3", SpotCategory.BOULDER),
    val gradeLevel: Int = GradeConverter.levelForVScale("V3"),
    val notes: String = "",
    val photos: List<PhotoItemInput> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
) {
    val isEditMode: Boolean
        get() = spotId != null && spotId > 0L

    val remainingPhotoSlots: Int
        get() = (SpotRepository.MAX_PHOTOS_PER_SPOT - photos.size).coerceAtLeast(0)

    val gradeOptions: List<String>
        get() = if (preferredScale == GradeScale.V_SCALE) {
            GradeConverter.vScaleOptions
        } else {
            GradeConverter.frenchOptions(category)
        }

    val selectedGradeLabel: String
        get() = if (preferredScale == GradeScale.V_SCALE) gradeV else gradeFr

    val alternativeGradeLabel: String
        get() = GradeConverter.displayAlternativeGrade(gradeV, gradeFr, preferredScale)
}

class SpotFormViewModel(
    private val userId: Long,
    private val spotIdArg: Long,
    private val initialLat: Double,
    private val initialLng: Double,
    private val authRepository: AuthRepository,
    private val spotRepository: SpotRepository,
    val photoStorage: PhotoStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SpotFormUiState(
            spotId = if (spotIdArg > 0L) spotIdArg else null,
            latitude = initialLat,
            longitude = initialLng,
            isLoading = spotIdArg > 0L
        )
    )
    val uiState: StateFlow<SpotFormUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val userScale = authRepository.currentUser.firstOrNull()?.preferredScale ?: GradeScale.V_SCALE

            if (spotIdArg > 0L) {
                val existing = spotRepository.getSpot(spotIdArg, userId)
                if (existing != null) {
                    val spot = existing.spot
                    _uiState.update {
                        it.copy(
                            spotId = spot.id,
                            latitude = spot.latitude,
                            longitude = spot.longitude,
                            name = spot.name,
                            category = spot.category,
                            preferredScale = userScale,
                            gradeV = spot.gradeV,
                            gradeFr = spot.gradeFr,
                            gradeLevel = spot.gradeLevel,
                            notes = spot.notes,
                            photos = existing.sortedPhotos.map { photo ->
                                PhotoItemInput.Existing(photo.localPath)
                            },
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            preferredScale = userScale,
                            isLoading = false,
                            errorMessage = "Nie znaleziono punktu do edycji."
                        )
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        preferredScale = userScale,
                        gradeFr = GradeConverter.vToDefaultFrench(it.gradeV, it.category),
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null) }
    }

    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value) }
    }

    fun onCategoryChange(newCategory: SpotCategory) {
        _uiState.update { state ->
            if (state.category == newCategory) return@update state
            val convertedFr = GradeConverter.vToDefaultFrench(state.gradeV, newCategory)
            state.copy(
                category = newCategory,
                gradeFr = convertedFr
            )
        }
    }

    fun onGradeSelected(selectedLabel: String) {
        _uiState.update { state ->
            if (state.preferredScale == GradeScale.V_SCALE) {
                val level = GradeConverter.levelForVScale(selectedLabel)
                val fr = GradeConverter.vToDefaultFrench(selectedLabel, state.category)
                state.copy(
                    gradeV = selectedLabel,
                    gradeFr = fr,
                    gradeLevel = level
                )
            } else {
                val (vScale, level) = GradeConverter.frenchToV(selectedLabel, state.category)
                state.copy(
                    gradeV = vScale,
                    gradeFr = selectedLabel,
                    gradeLevel = level
                )
            }
        }
    }

    fun addPhotoUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { state ->
            val allowed = (SpotRepository.MAX_PHOTOS_PER_SPOT - state.photos.size).coerceAtLeast(0)
            if (allowed == 0) return@update state
            val additions = uris.take(allowed).map { PhotoItemInput.NewUri(it) }
            state.copy(photos = state.photos + additions, errorMessage = null)
        }
    }

    fun removePhotoAt(index: Int) {
        _uiState.update { state ->
            if (index !in state.photos.indices) return@update state
            state.copy(photos = state.photos.toMutableList().apply { removeAt(index) })
        }
    }

    fun saveSpot(onSaved: (Long) -> Unit) {
        val state = _uiState.value
        if (state.isSaving) return
        if (state.name.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Wpisz nazwę punktu.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val savedId = spotRepository.saveSpot(
                    existingSpotId = state.spotId,
                    userId = userId,
                    name = state.name,
                    category = state.category,
                    latitude = state.latitude,
                    longitude = state.longitude,
                    gradeV = state.gradeV,
                    gradeFr = state.gradeFr,
                    gradeLevel = state.gradeLevel,
                    notes = state.notes,
                    photos = state.photos
                )
                onSaved(savedId)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.message ?: "Nie udało się zapisać punktu."
                    )
                }
            }
        }
    }

    class Factory(
        private val userId: Long,
        private val spotIdArg: Long,
        private val initialLat: Double,
        private val initialLng: Double,
        private val authRepository: AuthRepository,
        private val spotRepository: SpotRepository,
        private val photoStorage: PhotoStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SpotFormViewModel(
                userId = userId,
                spotIdArg = spotIdArg,
                initialLat = initialLat,
                initialLng = initialLng,
                authRepository = authRepository,
                spotRepository = spotRepository,
                photoStorage = photoStorage
            ) as T
        }
    }
}
