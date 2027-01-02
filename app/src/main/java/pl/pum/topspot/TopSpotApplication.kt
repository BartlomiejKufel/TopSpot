package pl.pum.topspot

import android.app.Application
import org.osmdroid.config.Configuration
import pl.pum.topspot.data.local.BackupManager
import pl.pum.topspot.data.local.PhotoStorage
import pl.pum.topspot.data.local.SessionManager
import pl.pum.topspot.data.local.TopSpotDatabase
import pl.pum.topspot.data.repository.AuthRepository
import pl.pum.topspot.data.repository.SpotRepository


class AppContainer(application: Application) {
    val database: TopSpotDatabase = TopSpotDatabase.getInstance(application)
    val sessionManager: SessionManager = SessionManager(application)
    val photoStorage: PhotoStorage = PhotoStorage(application)
    val authRepository: AuthRepository = AuthRepository(database.userDao(), sessionManager)
    val spotRepository: SpotRepository = SpotRepository(database, photoStorage)
    val backupManager: BackupManager = BackupManager(application, database, photoStorage)
}

class TopSpotApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Wymagany User-Agent dla OpenStreetMap (osmdroid) oraz cache kafelków pod offline
        Configuration.getInstance().apply {
            userAgentValue = packageName
            load(this@TopSpotApplication, getSharedPreferences("osmdroid_prefs", MODE_PRIVATE))
        }
        container = AppContainer(this)
    }
}
