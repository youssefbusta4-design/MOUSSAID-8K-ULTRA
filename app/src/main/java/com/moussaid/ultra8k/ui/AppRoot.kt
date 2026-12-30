package com.moussaid.ultra8k.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.moussaid.ultra8k.data.LocalStore
import com.moussaid.ultra8k.data.XtreamClient
import com.moussaid.ultra8k.model.AppScreen
import com.moussaid.ultra8k.model.CatalogData
import com.moussaid.ultra8k.model.MediaSection
import com.moussaid.ultra8k.model.XtreamPlaylist
import kotlinx.coroutines.launch

@Composable
fun AppRoot(onExitApp: () -> Unit) {
    val context = LocalContext.current
    val store = remember { LocalStore(context) }
    val client = remember { XtreamClient() }
    val scope = rememberCoroutineScope()

    var screen by remember { mutableStateOf<AppScreen>(AppScreen.Splash) }
    var lastCatalogSection by remember { mutableStateOf(MediaSection.LIVE) }
    var playlists by remember { mutableStateOf(store.loadPlaylists()) }
    var activePlaylistId by remember { mutableStateOf(store.getActivePlaylistId()) }
    var settings by remember { mutableStateOf(store.loadSettings()) }
    var favorites by remember { mutableStateOf(store.loadFavorites()) }
    var catalog by remember { mutableStateOf(CatalogData()) }
    var isConnecting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val activePlaylist = playlists.find { it.id == activePlaylistId }

    fun connectToPlaylist(pl: XtreamPlaylist, navigateHome: Boolean = true) {
        scope.launch {
            isConnecting = true
            errorMessage = null
            val res = client.loadCatalog(pl, settings.streamFormat)
            isConnecting = false
            res.onSuccess { data ->
                catalog = data
                val updated = pl.copy(expDate = data.expDate, status = data.accountStatus)
                val nextList = if (playlists.any { it.id == updated.id }) {
                    playlists.map { if (it.id == updated.id) updated else it }
                } else {
                    playlists + updated
                }
                playlists = nextList
                activePlaylistId = updated.id
                store.savePlaylists(nextList)
                store.setActivePlaylistId(updated.id)
                if (navigateHome) {
                    screen = AppScreen.Home
                }
            }.onFailure { err ->
                errorMessage = err.message ?: "Échec de connexion au serveur"
                if (screen !is AppScreen.Playlist && navigateHome) {
                    screen = AppScreen.Playlist
                }
            }
        }
    }

    BackHandler(enabled = screen !is AppScreen.Splash) {
        screen = when (screen) {
            is AppScreen.Player -> AppScreen.Catalog(lastCatalogSection)
            is AppScreen.Catalog -> AppScreen.Home
            is AppScreen.Settings -> AppScreen.Home
            is AppScreen.Home -> AppScreen.Playlist
            is AppScreen.Playlist -> {
                onExitApp()
                AppScreen.Playlist
            }
            AppScreen.Splash -> AppScreen.Splash
        }
    }

    when (val s = screen) {
        AppScreen.Splash -> {
            SplashScreen(onFinished = {
                screen = AppScreen.Playlist
            })
        }

        AppScreen.Playlist -> {
            PlaylistScreen(
                playlists = playlists,
                activePlaylistId = activePlaylistId,
                isConnecting = isConnecting,
                errorMessage = errorMessage,
                onSelectPlaylist = { pl -> connectToPlaylist(pl, navigateHome = true) },
                onSavePlaylist = { pl ->
                    val nextList = if (playlists.any { it.id == pl.id }) {
                        playlists.map { if (it.id == pl.id) pl else it }
                    } else {
                        playlists + pl
                    }
                    playlists = nextList
                    store.savePlaylists(nextList)
                    connectToPlaylist(pl, navigateHome = true)
                },
                onDeletePlaylist = { pl ->
                    val nextList = playlists.filterNot { it.id == pl.id }
                    playlists = nextList
                    store.savePlaylists(nextList)
                    if (activePlaylistId == pl.id) {
                        activePlaylistId = null
                        store.setActivePlaylistId(null)
                        catalog = CatalogData()
                    }
                },
                onClearError = { errorMessage = null }
            )
        }

        AppScreen.Home -> {
            HomeScreen(
                playlist = activePlaylist,
                catalog = catalog,
                isReloading = isConnecting,
                onOpenSection = { section ->
                    lastCatalogSection = section
                    screen = AppScreen.Catalog(section)
                },
                onChangePlaylist = { screen = AppScreen.Playlist },
                onOpenSettings = { screen = AppScreen.Settings },
                onReload = {
                    if (activePlaylist != null) {
                        connectToPlaylist(activePlaylist, navigateHome = false)
                    } else {
                        screen = AppScreen.Playlist
                    }
                },
                onExit = onExitApp
            )
        }

        is AppScreen.Catalog -> {
            CatalogScreen(
                section = s.section,
                playlist = activePlaylist,
                catalog = catalog,
                favorites = favorites,
                onToggleFavorite = { id ->
                    val next = if (id in favorites) favorites - id else favorites + id
                    favorites = next
                    store.saveFavorites(next)
                },
                onLoadSeriesEpisodes = { pl, seriesId -> client.loadSeriesEpisodes(pl, seriesId) },
                onPlay = { req ->
                    lastCatalogSection = req.section
                    screen = AppScreen.Player(req)
                },
                onBackHome = { screen = AppScreen.Home }
            )
        }

        is AppScreen.Player -> {
            PlayerScreen(
                request = s.request,
                subtitles = settings.subtitles,
                onBack = { screen = AppScreen.Catalog(lastCatalogSection) }
            )
        }

        AppScreen.Settings -> {
            SettingsScreen(
                settings = settings,
                favoritesCount = favorites.size,
                onUpdateSettings = { updated ->
                    settings = updated
                    store.saveSettings(updated)
                },
                onClearFavorites = {
                    favorites = emptySet()
                    store.saveFavorites(emptySet())
                },
                onChangePlaylist = { screen = AppScreen.Playlist },
                onBackHome = { screen = AppScreen.Home }
            )
        }
    }
}
