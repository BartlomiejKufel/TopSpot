package pl.pum.topspot.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MapViewport(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double
)

/**
 * Zarządza sesją użytkownika oraz ostatnim widokiem mapy w SharedPreferences.
 */
class SessionManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _currentUserId = MutableStateFlow(loadRememberedUserId())
    val currentUserId: StateFlow<Long?> = _currentUserId.asStateFlow()

    fun startSession(userId: Long, rememberMe: Boolean) {
        _currentUserId.value = userId
        prefs.edit().apply {
            if (rememberMe) {
                putLong(KEY_REMEMBERED_USER_ID, userId)
            } else {
                remove(KEY_REMEMBERED_USER_ID)
            }
            apply()
        }
    }

    fun clearSession() {
        _currentUserId.value = null
        prefs.edit()
            .remove(KEY_REMEMBERED_USER_ID)
            .apply()
    }

    fun saveMapViewport(latitude: Double, longitude: Double, zoom: Double) {
        prefs.edit()
            .putString(KEY_LAST_MAP_LAT, latitude.toString())
            .putString(KEY_LAST_MAP_LNG, longitude.toString())
            .putFloat(KEY_LAST_MAP_ZOOM, zoom.toFloat())
            .apply()
    }

    fun loadMapViewport(): MapViewport? {
        val lat = prefs.getString(KEY_LAST_MAP_LAT, null)?.toDoubleOrNull() ?: return null
        val lng = prefs.getString(KEY_LAST_MAP_LNG, null)?.toDoubleOrNull() ?: return null
        val zoom = prefs.getFloat(KEY_LAST_MAP_ZOOM, DEFAULT_ZOOM).toDouble()
        return MapViewport(lat, lng, zoom)
    }

    private fun loadRememberedUserId(): Long? {
        val id = prefs.getLong(KEY_REMEMBERED_USER_ID, NO_USER_ID)
        return if (id != NO_USER_ID) id else null
    }

    companion object {
        private const val PREFS_NAME = "topspot_session_prefs"
        private const val KEY_REMEMBERED_USER_ID = "remembered_user_id"
        private const val KEY_LAST_MAP_LAT = "last_map_lat"
        private const val KEY_LAST_MAP_LNG = "last_map_lng"
        private const val KEY_LAST_MAP_ZOOM = "last_map_zoom"
        private const val NO_USER_ID = -1L
        private const val DEFAULT_ZOOM = 13.0f
    }
}
