package com.moussaid.ultra8k.data

import android.content.Context
import com.moussaid.ultra8k.model.AppSettings
import com.moussaid.ultra8k.model.PlaylistType
import com.moussaid.ultra8k.model.StreamFormat
import com.moussaid.ultra8k.model.SubtitleSettings
import com.moussaid.ultra8k.model.XtreamPlaylist
import org.json.JSONArray
import org.json.JSONObject

class LocalStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("moussaid_native_prefs", Context.MODE_PRIVATE)

    fun loadPlaylists(): List<XtreamPlaylist> {
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    if (id.isBlank()) continue
                    val name = o.optString("name").ifBlank { "Ma liste" }
                    val type = runCatching {
                        PlaylistType.valueOf(o.optString("type", PlaylistType.XTREAM.name))
                    }.getOrDefault(PlaylistType.XTREAM)
                    add(
                        XtreamPlaylist(
                            id = id,
                            name = name,
                            type = type,
                            serverUrl = o.optString("serverUrl"),
                            username = o.optString("username"),
                            password = o.optString("password"),
                            m3uUrl = o.optString("m3uUrl"),
                            expDate = o.optString("expDate"),
                            status = o.optString("status")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePlaylists(playlists: List<XtreamPlaylist>) {
        val arr = JSONArray()
        playlists.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("type", p.type.name)
                    put("serverUrl", p.serverUrl)
                    put("username", p.username)
                    put("password", p.password)
                    put("m3uUrl", p.m3uUrl)
                    put("expDate", p.expDate)
                    put("status", p.status)
                }
            )
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    fun getActivePlaylistId(): String? = prefs.getString(KEY_ACTIVE_ID, null)

    fun setActivePlaylistId(id: String?) {
        prefs.edit().putString(KEY_ACTIVE_ID, id).apply()
    }

    fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching {
            val o = JSONObject(raw)
            val fmt = runCatching {
                StreamFormat.valueOf(o.optString("streamFormat", StreamFormat.AUTO.name))
            }.getOrDefault(StreamFormat.AUTO)
            val sub = o.optJSONObject("subtitles")
            val subtitles = if (sub != null) {
                SubtitleSettings(
                    enabled = sub.optBoolean("enabled", false),
                    sizePt = sub.optInt("sizePt", 16).coerceIn(12, 28),
                    colorHex = sub.optLong("colorHex", 0xFFFFFFFFL),
                    backgroundHex = sub.optLong("backgroundHex", 0x99000000L)
                )
            } else {
                SubtitleSettings()
            }
            AppSettings(streamFormat = fmt, subtitles = subtitles)
        }.getOrDefault(AppSettings())
    }

    fun saveSettings(settings: AppSettings) {
        val o = JSONObject().apply {
            put("streamFormat", settings.streamFormat.name)
            put(
                "subtitles",
                JSONObject().apply {
                    put("enabled", settings.subtitles.enabled)
                    put("sizePt", settings.subtitles.sizePt.coerceIn(12, 28))
                    put("colorHex", settings.subtitles.colorHex)
                    put("backgroundHex", settings.subtitles.backgroundHex)
                }
            )
        }
        prefs.edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    fun loadFavorites(): Set<String> {
        return runCatching {
            prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
        }.getOrDefault(emptySet())
    }

    fun saveFavorites(favorites: Set<String>) {
        prefs.edit().putStringSet(KEY_FAVORITES, favorites.toSet()).apply()
    }

    companion object {
        private const val KEY_PLAYLISTS = "playlists_json_v1"
        private const val KEY_ACTIVE_ID = "active_playlist_id_v1"
        private const val KEY_SETTINGS = "settings_json_v1"
        private const val KEY_FAVORITES = "favorites_set_v1"
    }
}
