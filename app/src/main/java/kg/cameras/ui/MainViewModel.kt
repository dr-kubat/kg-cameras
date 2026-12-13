package kg.cameras.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kg.cameras.data.Camera
import kg.cameras.data.CameraRepository
import kg.cameras.data.FavoritesStore
import kg.cameras.data.Weather
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Фильтр списка: все, избранное или конкретный регион (по ключу). */
sealed interface Filter {
    data object All : Filter
    data object Favorites : Filter
    data class ByRegion(val regionKey: String) : Filter
}

data class UiState(
    val cameras: List<Camera> = emptyList(),
    val loading: Boolean = true,
    val offline: Boolean = false,
    val favorites: Set<String> = emptySet(),
    val filter: Filter = Filter.All,
    val query: String = "",
    val selectedId: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = CameraRepository(app)
    private val favoritesStore = FavoritesStore(app)

    private val _state = MutableStateFlow(UiState(favorites = favoritesStore.load()))
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            val result = runCatching { repo.load() }.getOrNull()
            _state.update {
                it.copy(
                    cameras = result?.cameras ?: it.cameras,
                    offline = result?.offline ?: true,
                    loading = false,
                )
            }
        }
    }

    fun setFilter(filter: Filter) = _state.update { it.copy(filter = filter) }

    fun setQuery(query: String) = _state.update { it.copy(query = query) }

    fun select(id: String?) = _state.update { it.copy(selectedId = id) }

    fun toggleFavorite(id: String) {
        _state.update {
            val updated = if (id in it.favorites) it.favorites - id else it.favorites + id
            favoritesStore.save(updated)
            it.copy(favorites = updated)
        }
    }

    suspend fun weather(camera: Camera): Weather? = repo.weather(camera)
}
