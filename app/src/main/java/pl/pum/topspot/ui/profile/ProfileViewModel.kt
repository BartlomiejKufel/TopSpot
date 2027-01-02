package pl.pum.topspot.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.pum.topspot.data.local.BackupManager
import pl.pum.topspot.data.model.GradeScale
import pl.pum.topspot.data.repository.AuthRepository
import pl.pum.topspot.data.repository.AuthResult
import pl.pum.topspot.data.repository.SpotRepository

data class ChangePasswordState(
    val isDialogVisible: Boolean = false,
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

data class ProfileUiState(
    val username: String = "",
    val preferredScale: GradeScale = GradeScale.V_SCALE,
    val spotCount: Int = 0,
    val totalTops: Int = 0,
    val isBackupBusy: Boolean = false,
    val passwordDialog: ChangePasswordState = ChangePasswordState(),
    val statusMessage: String? = null
) {
    val initials: String
        get() {
            val parts = username.trim().split("_", "-", " ").filter { it.isNotEmpty() }
            return when {
                parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
                username.length >= 2 -> username.take(2).uppercase()
                username.isNotEmpty() -> username.take(1).uppercase()
                else -> "TS"
            }
        }
}

class ProfileViewModel(
    private val userId: Long,
    private val authRepository: AuthRepository,
    spotRepository: SpotRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    private val passwordDialogState = MutableStateFlow(ChangePasswordState())
    private val statusMessage = MutableStateFlow<String?>(null)
    private val isBackupBusy = MutableStateFlow(false)

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.currentUser,
        spotRepository.observeSpotCount(userId),
        spotRepository.observeTotalTops(userId),
        passwordDialogState,
        combine(statusMessage, isBackupBusy) { msg, busy -> msg to busy }
    ) { user, spotCount, totalTops, dialog, statusPair ->
        ProfileUiState(
            username = user?.username.orEmpty(),
            preferredScale = user?.preferredScale ?: GradeScale.V_SCALE,
            spotCount = spotCount,
            totalTops = totalTops,
            isBackupBusy = statusPair.second,
            passwordDialog = dialog,
            statusMessage = statusPair.first
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun onScaleSelected(scale: GradeScale) {
        viewModelScope.launch {
            authRepository.updatePreferredScale(userId, scale)
        }
    }

    fun openChangePasswordDialog() {
        passwordDialogState.value = ChangePasswordState(isDialogVisible = true)
    }

    fun dismissChangePasswordDialog() {
        passwordDialogState.value = ChangePasswordState(isDialogVisible = false)
    }

    fun onCurrentPasswordChange(value: String) {
        passwordDialogState.update { it.copy(currentPassword = value, errorMessage = null) }
    }

    fun onNewPasswordChange(value: String) {
        passwordDialogState.update { it.copy(newPassword = value, errorMessage = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        passwordDialogState.update { it.copy(confirmPassword = value, errorMessage = null) }
    }

    fun submitChangePassword() {
        val state = passwordDialogState.value
        if (state.isSaving) return

        viewModelScope.launch {
            passwordDialogState.update { it.copy(isSaving = true, errorMessage = null) }
            when (
                val result = authRepository.changePassword(
                    userId = userId,
                    currentPassword = state.currentPassword,
                    newPassword = state.newPassword,
                    confirmPassword = state.confirmPassword
                )
            ) {
                is AuthResult.Success -> {
                    passwordDialogState.value = ChangePasswordState(isDialogVisible = false)
                    statusMessage.value = "Hasło zostało zmienione."
                }
                is AuthResult.Error -> {
                    passwordDialogState.update {
                        it.copy(isSaving = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun exportBackup(targetUri: Uri) {
        if (isBackupBusy.value) return
        viewModelScope.launch {
            isBackupBusy.value = true
            try {
                val result = backupManager.exportBackup(userId, targetUri)
                statusMessage.value =
                    "Zapisano kopię: ${result.spotCount} punktów."
            } catch (e: Exception) {
                statusMessage.value = e.message ?: "Nie udało się zapisać kopii zapasowej."
            } finally {
                isBackupBusy.value = false
            }
        }
    }

    fun importBackup(sourceUri: Uri) {
        if (isBackupBusy.value) return
        viewModelScope.launch {
            isBackupBusy.value = true
            try {
                val result = backupManager.importBackup(userId, sourceUri)
                statusMessage.value = buildString {
                    append("Zaimportowano ${result.importedSpots} punktów.")
                    if (result.skippedDuplicates > 0) {
                        append(", pominiętych duplikatów: ${result.skippedDuplicates}")
                    }
                    append(".")
                }
            } catch (e: Exception) {
                statusMessage.value = e.message ?: "Nie udało się zaimportować kopii zapasowej."
            } finally {
                isBackupBusy.value = false
            }
        }
    }

    fun consumeStatusMessage() {
        statusMessage.value = null
    }

    fun logout() {
        authRepository.logout()
    }

    class Factory(
        private val userId: Long,
        private val authRepository: AuthRepository,
        private val spotRepository: SpotRepository,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel(userId, authRepository, spotRepository, backupManager) as T
        }
    }
}
