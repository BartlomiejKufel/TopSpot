package pl.pum.topspot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import pl.pum.topspot.ui.navigation.TopSpotNavGraph
import pl.pum.topspot.ui.theme.TopSpotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as TopSpotApplication).container
        lifecycleScope.launch {
            container.authRepository.validateSavedSession()
        }

        setContent {
            TopSpotTheme {
                TopSpotNavGraph(container = container)
            }
        }
    }
}
