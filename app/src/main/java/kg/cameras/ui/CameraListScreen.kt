package kg.cameras.ui

import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import androidx.core.os.LocaleListCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kg.cameras.R
import kg.cameras.data.Camera
import kg.cameras.data.CameraRepository
import kg.cameras.data.Region
import kg.cameras.data.StreamType

/** Текущий язык интерфейса: "ru", "ky" или "en". */
@Composable
fun currentLang(): String {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
    return when (locale?.language) {
        "ky" -> "ky"
        "ru" -> "ru"
        else -> "en"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraListScreen(state: UiState, viewModel: MainViewModel) {
    val lang = currentLang()
    var showLanguage by rememberSaveable { mutableStateOf(false) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }

    val regionsPresent = remember(state.cameras) {
        Region.entries.filter { r -> state.cameras.any { it.region == r } }
    }
    val visible = remember(state.cameras, state.filter, state.favorites, state.query, lang) {
        state.cameras
            .filter {
                when (val f = state.filter) {
                    Filter.All -> true
                    Filter.Favorites -> it.id in state.favorites
                    is Filter.ByRegion -> it.region.key == f.regionKey
                }
            }
            .filter { cam ->
                state.query.isBlank() || cam.names.values.any { it.contains(state.query.trim(), ignoreCase = true) }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = {
                        showSearch = !showSearch
                        if (!showSearch) viewModel.setQuery("")
                    }) {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search))
                    }
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                    IconButton(onClick = { showLanguage = true }) {
                        Icon(Icons.Filled.Language, contentDescription = stringResource(R.string.language))
                    }
                    IconButton(onClick = { showAbout = true }) {
                        Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.about))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            val upd = state.update
            if (upd is UpdateState.Available && !state.updateBannerDismissed) {
                UpdateBanner(upd.info, onLater = viewModel::dismissUpdateBanner)
            }
            if (state.offline && !state.loading) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.offline_notice),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (showSearch) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setQuery("") }) { Icon(Icons.Filled.Clear, null) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }

            FilterRow(state.filter, regionsPresent, viewModel::setFilter)

            if (visible.isEmpty() && !state.loading) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(if (state.filter == Filter.Favorites) R.string.no_favorites else R.string.no_cameras),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 170.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(visible, key = { it.id }) { cam ->
                        CameraCard(
                            camera = cam,
                            lang = lang,
                            isFavorite = cam.id in state.favorites,
                            onClick = { viewModel.select(cam.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(cam.id) },
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) { SourcesCredit() }
                }
            }
        }
    }

    if (showLanguage) {
        LanguageDialog(onDismiss = { showLanguage = false })
    }
    if (showAbout) {
        AboutDialog(
            update = state.update,
            onCheckUpdates = { viewModel.checkForUpdates() },
            onDismiss = { showAbout = false },
        )
    }
}

@Composable
private fun FilterRow(current: Filter, regions: List<Region>, onSelect: (Filter) -> Unit) {
    val all: List<Pair<Filter, String>> = buildList {
        add(Filter.All to stringResource(R.string.filter_all))
        add(Filter.Favorites to stringResource(R.string.filter_favorites))
        regions.forEach { add(Filter.ByRegion(it.key) to stringResource(it.title)) }
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(all) { (filter, label) ->
            FilterChip(
                selected = filter == current,
                onClick = { onSelect(filter) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun CameraCard(
    camera: Camera,
    lang: String,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF263238)),
        ) {
            if (camera.previewUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(camera.previewUrl)
                        .apply { camera.referer?.let { addHeader("Referer", it) } }
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    Icons.Filled.Videocam, null,
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Badge(
                text = stringResource(if (camera.type == StreamType.HLS) R.string.live else R.string.photo),
                color = if (camera.type == StreamType.HLS) Color(0xFFE53935) else Color(0xFF546E7A),
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
            )
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.remove_favorite else R.string.add_favorite),
                    tint = if (isFavorite) Color(0xFFFF5252) else Color.White,
                )
            }
        }
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                camera.displayName(lang),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(camera.region.title) + " · " + camera.sourceName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun Badge(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(color, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(text, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

/** Подписи источников внизу списка. */
@Composable
fun SourcesCredit() {
    Column {
        KtCredit()
        CreditLink(stringResource(R.string.elcat_credit), CameraRepository.ELCAT_SITE)
    }
}

/** Ссылка на источник: условие Кыргызтелекома при ретрансляции. */
@Composable
fun KtCredit(modifier: Modifier = Modifier) {
    CreditLink(stringResource(R.string.kt_credit), CameraRepository.KT_BASE, modifier)
}

@Composable
fun CreditLink(text: String, url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
            .padding(12.dp),
    )
}

@Composable
private fun LanguageDialog(onDismiss: () -> Unit) {
    val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    val options = listOf(
        "" to stringResource(R.string.language_system),
        "ru" to "Русский",
        "ky" to "Кыргызча",
        "en" to "English",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column {
                options.forEach { (tag, label) ->
                    val selected = current == tag || (tag.isNotEmpty() && current.startsWith(tag))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = selected, role = Role.RadioButton) {
                                onDismiss()
                                AppCompatDelegate.setApplicationLocales(
                                    if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList()
                                    else LocaleListCompat.forLanguageTags(tag)
                                )
                            }
                            .padding(vertical = 10.dp),
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Text(label, Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
fun CenteredProgress() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
