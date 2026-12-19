package kg.cameras.ui

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                // Хранит состояние экрана списка (позицию прокрутки, поиск),
                // пока открыта камера, чтобы вернуться на то же место.
                val screenStates = rememberSaveableStateHolder()
                val selected = state.cameras.firstOrNull { it.id == state.selectedId }
                if (selected != null) {
                    BackHandler { viewModel.select(null) }
                    PlayerScreen(
                        camera = selected,
                        isFavorite = selected.id in state.favorites,
                        viewModel = viewModel,
                        onToggleFavorite = { viewModel.toggleFavorite(selected.id) },
                        onBack = { viewModel.select(null) },
                    )
                } else {
                    screenStates.SaveableStateProvider("camera_list") {
                        CameraListScreen(state = state, viewModel = viewModel)
                    }
                }
            }
        }
    }
}

private val KgRed = Color(0xFFE53935)
private val KgBlue = Color(0xFF1565C0)
private val KgYellow = Color(0xFFFFC107)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(primary = Color(0xFF90CAF9), secondary = KgYellow, tertiary = KgRed)
    } else {
        lightColorScheme(primary = KgBlue, secondary = KgYellow, tertiary = KgRed)
    }
    MaterialTheme(colorScheme = colors, content = content)
}
