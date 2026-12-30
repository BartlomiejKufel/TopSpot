package pl.pum.topspot.data.repository

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import pl.pum.topspot.data.local.SessionManager
import pl.pum.topspot.data.local.dao.UserDao
import pl.pum.topspot.data.local.entity.UserEntity
import pl.pum.topspot.data.model.GradeScale
import pl.pum.topspot.data.security.PasswordHasher

sealed interface AuthResult {
    data class Success(val userId: Long) : AuthResult
    data class Error(val message: String) : AuthResult
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AuthRepository(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) {
    val currentUserId: StateFlow<Long?> = sessionManager.currentUserId

    val currentUser: Flow<UserEntity?> = sessionManager.currentUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(null) else userDao.observeUser(userId)
    }

    suspend fun register(
        username: String,
        password: String,
        confirmPassword: String,
        preferredScale: GradeScale
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanName = username.trim()
        if (cleanName.length < 3) {
            return@withContext AuthResult.Error("Nazwa użytkownika musi mieć min. 3 znaki.")
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return@withContext AuthResult.Error("Hasło musi mieć min. $MIN_PASSWORD_LENGTH znaków.")
        }
        if (password != confirmPassword) {
            return@withContext AuthResult.Error("Hasła nie są takie same.")
        }
        if (userDao.getUserByUsername(cleanName) != null) {
            return@withContext AuthResult.Error("Ta nazwa użytkownika jest już zajęta.")
        }

        val hashed = PasswordHasher.hashPassword(password)
        return@withContext try {
            val newId = userDao.insertUser(
                UserEntity(
                    username = cleanName,
                    passwordHash = hashed.hash,
                    passwordSalt = hashed.salt,
                    preferredScale = preferredScale
                )
            )
            sessionManager.startSession(newId, rememberMe = true)
            AuthResult.Success(newId)
        } catch (_: SQLiteConstraintException) {
            AuthResult.Error("Ta nazwa użytkownika jest już zajęta.")
        }
    }

    suspend fun login(
        username: String,
        password: String,
        rememberMe: Boolean
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanName = username.trim()
        if (cleanName.isEmpty() || password.isEmpty()) {
            return@withContext AuthResult.Error("Wpisz nazwę użytkownika i hasło.")
        }
        val user = userDao.getUserByUsername(cleanName)
            ?: return@withContext AuthResult.Error("Nieprawidłowa nazwa użytkownika lub hasło.")

        val valid = PasswordHasher.verifyPassword(
            password = password,
            storedHash = user.passwordHash,
            storedSalt = user.passwordSalt
        )
        if (!valid) {
            return@withContext AuthResult.Error("Nieprawidłowa nazwa użytkownika lub hasło.")
        }

        sessionManager.startSession(user.id, rememberMe = rememberMe)
        AuthResult.Success(user.id)
    }

    /**
     * Weryfikuje zapamiętaną sesję po uruchomieniu aplikacji (np. jeśli konto zostało usunięte).
     */
    suspend fun validateSavedSession() = withContext(Dispatchers.IO) {
        val savedId = sessionManager.currentUserId.value ?: return@withContext
        if (userDao.getUserById(savedId) == null) {
            sessionManager.clearSession()
        }
    }

    fun logout() {
        sessionManager.clearSession()
    }

    suspend fun updatePreferredScale(userId: Long, scale: GradeScale) = withContext(Dispatchers.IO) {
        userDao.updatePreferredScale(userId, scale)
    }

    suspend fun changePassword(
        userId: Long,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): AuthResult = withContext(Dispatchers.IO) {
        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            return@withContext AuthResult.Error("Nowe hasło musi mieć min. $MIN_PASSWORD_LENGTH znaków.")
        }
        if (newPassword != confirmPassword) {
            return@withContext AuthResult.Error("Nowe hasła nie są takie same.")
        }
        val user = userDao.getUserById(userId)
            ?: return@withContext AuthResult.Error("Nie znaleziono użytkownika.")

        if (!PasswordHasher.verifyPassword(currentPassword, user.passwordHash, user.passwordSalt)) {
            return@withContext AuthResult.Error("Obecne hasło jest nieprawidłowe.")
        }

        val hashed = PasswordHasher.hashPassword(newPassword)
        userDao.updatePassword(userId, hashed.hash, hashed.salt)
        AuthResult.Success(userId)
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 6
    }
}
