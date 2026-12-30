package com.moussaid.ultra8k.data

import com.moussaid.ultra8k.model.CatalogData
import com.moussaid.ultra8k.model.MediaCategory
import com.moussaid.ultra8k.model.MediaItem
import com.moussaid.ultra8k.model.MediaSection
import com.moussaid.ultra8k.model.PlaylistType
import com.moussaid.ultra8k.model.SeriesEpisode
import com.moussaid.ultra8k.model.StreamFormat
import com.moussaid.ultra8k.model.XtreamPlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class XtreamClient {
    companion object {
        private val REGEX_GROUP_TITLE = Regex("group-title=\"([^\"]*)\"")
        private val REGEX_TVG_LOGO = Regex("tvg-logo=\"([^\"]*)\"")
    }

    fun normalizeServerUrl(raw: String): String {
        var clean = raw.trim().replace("\\", "/")
        if (clean.isEmpty()) return ""
        if (!clean.startsWith("http://", ignoreCase = true) && !clean.startsWith("https://", ignoreCase = true)) {
            clean = "http://$clean"
        }
        val qIdx = clean.indexOf('?')
        if (qIdx > 0) clean = clean.substring(0, qIdx)
        clean = clean.removeSuffix("/player_api.php").removeSuffix("/get.php").trimEnd('/')
        return clean
    }

    private fun enc(v: String): String = URLEncoder.encode(v.trim(), "UTF-8")

    private fun fetchText(urlString: String, connectTimeoutMs: Int = 12000, readTimeoutMs: Int = 25000): String {
        var currentUrl = urlString
        repeat(4) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("User-Agent", "MOUSSAID-8K-ULTRA/1.0 (Android; IPTV)")
                setRequestProperty("Accept", "*/*")
            }
            try {
                val code = conn.responseCode
                if (code in 301..308) {
                    val loc = conn.getHeaderField("Location")
                    if (!loc.isNullOrBlank()) {
                        currentUrl = URL(URL(currentUrl), loc).toString()
                        return@repeat
                    }
                }
                if (code !in 200..299) {
                    runCatching { conn.errorStream?.close() }
                    throw IllegalStateException("HTTP $code")
                }
                val stream = conn.inputStream
                return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Trop de redirections")
    }

    private fun formatExpDate(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return "Illimité"
        val epoch = raw.toLongOrNull() ?: return raw
        if (epoch <= 0L) return "Illimité"
        val millis = if (epoch > 1_000_000_000_000L) epoch else epoch * 1000L
        return runCatching {
            SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date(millis))
        }.getOrDefault(raw)
    }

    private fun isSportsText(text: String): Boolean {
        val u = text.uppercase(Locale.ROOT)
        return u.contains("SPORT") || u.contains("BEIN") || u.contains("CANAL+ FOOT") ||
            u.contains("FOOT") || u.contains("RMC") || u.contains("EUROSPORT") ||
            u.contains("DAZN") || u.contains("SSC") || u.contains("NBA") ||
            u.contains("UFC") || u.contains("PPV") || u.contains("MATCH") || u.contains("LIGA")
    }

    suspend fun loadCatalog(playlist: XtreamPlaylist, format: StreamFormat): Result<CatalogData> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (playlist.type == PlaylistType.M3U) {
                    loadM3uCatalog(playlist.m3uUrl.trim())
                } else {
                    loadXtreamCatalog(playlist, format)
                }
            }
        }

    private fun loadXtreamCatalog(playlist: XtreamPlaylist, format: StreamFormat): CatalogData {
        val base = normalizeServerUrl(playlist.serverUrl)
        require(base.isNotEmpty()) { "URL serveur vide" }
        val user = enc(playlist.username)
        val pass = enc(playlist.password)
        require(playlist.username.isNotBlank() && playlist.password.isNotBlank()) { "Identifiants requis" }

        val authUrl = "$base/player_api.php?username=$user&password=$pass"
        val authRaw = fetchText(authUrl, readTimeoutMs = 15000)
        if (!authRaw.trimStart().startsWith("{")) {
            throw IllegalStateException("Réponse serveur invalide (format non-JSON)")
        }
        val authJson = JSONObject(authRaw)
        val userInfo = authJson.optJSONObject("user_info")
            ?: throw IllegalStateException("Réponse serveur invalide")
        val authFlag = userInfo.optInt("auth", 0)
        val status = userInfo.optString("status", "")
        if (authFlag == 0) {
            throw IllegalStateException("Identifiants incorrects ou compte expiré")
        }
        val expDate = formatExpDate(userInfo.optString("exp_date"))

        val liveCatsRaw = runCatching { fetchText("$authUrl&action=get_live_categories") }.getOrDefault("[]")
        val liveStreamsRaw = runCatching { fetchText("$authUrl&action=get_live_streams") }.getOrDefault("[]")
        val vodCatsRaw = runCatching { fetchText("$authUrl&action=get_vod_categories") }.getOrDefault("[]")
        val vodStreamsRaw = runCatching { fetchText("$authUrl&action=get_vod_streams") }.getOrDefault("[]")
        val seriesCatsRaw = runCatching { fetchText("$authUrl&action=get_series_categories") }.getOrDefault("[]")
        val seriesRaw = runCatching { fetchText("$authUrl&action=get_series") }.getOrDefault("[]")

        val rawLiveCats = parseCategories(liveCatsRaw)
        val liveCatNames = rawLiveCats.associate { it.id to it.name }
        val primaryExt = if (format == StreamFormat.HLS) "m3u8" else "ts"
        val altExt = if (primaryExt == "ts") "m3u8" else "ts"

        val liveItems = parseLiveStreams(
            raw = liveStreamsRaw,
            base = base,
            user = user,
            pass = pass,
            primaryExt = primaryExt,
            altExt = altExt
        )
        val liveCategories = buildCategoriesWithCounts(rawLiveCats, liveItems)

        val sportsCatIds = rawLiveCats.filter { isSportsText(it.name) }.map { it.id }.toSet()
        val sportsItems = liveItems.filter { item ->
            item.categoryId in sportsCatIds ||
                isSportsText(item.name) ||
                isSportsText(liveCatNames[item.categoryId].orEmpty())
        }.mapIndexed { idx, item -> item.copy(num = idx + 1, section = MediaSection.SPORTS) }
        val sportsCatBase = rawLiveCats.filter { c -> sportsItems.any { it.categoryId == c.id } }
        val sportsCategories = buildCategoriesWithCounts(sportsCatBase, sportsItems)

        val rawMovieCats = parseCategories(vodCatsRaw)
        val movieItems = parseVodStreams(vodStreamsRaw, base, user, pass)
        val movieCategories = buildCategoriesWithCounts(rawMovieCats, movieItems)

        val rawSeriesCats = parseCategories(seriesCatsRaw)
        val seriesItems = parseSeriesList(seriesRaw)
        val seriesCategories = buildCategoriesWithCounts(rawSeriesCats, seriesItems)

        return CatalogData(
            liveCategories = liveCategories,
            liveItems = liveItems,
            movieCategories = movieCategories,
            movieItems = movieItems,
            seriesCategories = seriesCategories,
            seriesItems = seriesItems,
            sportsCategories = sportsCategories,
            sportsItems = sportsItems,
            expDate = expDate,
            accountStatus = status.ifBlank { "Actif" }
        )
    }

    private fun parseCategories(raw: String): List<MediaCategory> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("category_id").trim()
                    if (id.isBlank() || id == "null") continue
                    val name = o.optString("category_name").ifBlank { "Catégorie $id" }
                    add(MediaCategory(id = id, name = name, count = 0))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun buildCategoriesWithCounts(
        baseCats: List<MediaCategory>,
        items: List<MediaItem>
    ): List<MediaCategory> {
        val countMap = items.groupingBy { it.categoryId }.eachCount()
        val withCounts = baseCats.map { it.copy(count = countMap[it.id] ?: 0) }
        return listOf(MediaCategory(id = "ALL", name = "TOUT", count = items.size)) + withCounts
    }

    private fun parseLiveStreams(
        raw: String,
        base: String,
        user: String,
        pass: String,
        primaryExt: String,
        altExt: String
    ): List<MediaItem> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("stream_id").trim()
                    if (id.isBlank() || id == "null") continue
                    val name = o.optString("name").ifBlank { "Chaîne $id" }
                    val catId = o.optString("category_id", "0")
                    val num = o.optInt("num", i + 1).let { if (it <= 0) i + 1 else it }
                    val icon = o.optString("stream_icon").takeIf { it.startsWith("http") }.orEmpty()
                    val primaryUrl = "$base/live/$user/$pass/$id.$primaryExt"
                    val fallbackUrl = "$base/live/$user/$pass/$id.$altExt"
                    add(
                        MediaItem(
                            id = "live_$id",
                            num = num,
                            name = name,
                            categoryId = catId,
                            iconUrl = icon,
                            streamUrl = primaryUrl,
                            fallbackUrl = fallbackUrl,
                            extension = primaryExt,
                            section = MediaSection.LIVE
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseVodStreams(raw: String, base: String, user: String, pass: String): List<MediaItem> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("stream_id").trim()
                    if (id.isBlank() || id == "null") continue
                    val name = o.optString("name").ifBlank { "Film $id" }
                    val catId = o.optString("category_id", "0")
                    val ext = o.optString("container_extension", "mp4").ifBlank { "mp4" }
                    val icon = o.optString("stream_icon").takeIf { it.startsWith("http") }.orEmpty()
                    val rating = o.optString("rating").takeIf { it != "null" && it != "0" }.orEmpty()
                    val primaryUrl = "$base/movie/$user/$pass/$id.$ext"
                    val fallbackUrl = "$base/movie/$user/$pass/$id.mkv"
                    add(
                        MediaItem(
                            id = "vod_$id",
                            num = i + 1,
                            name = name,
                            categoryId = catId,
                            iconUrl = icon,
                            streamUrl = primaryUrl,
                            fallbackUrl = if (ext != "mkv") fallbackUrl else "$base/movie/$user/$pass/$id.mp4",
                            extension = ext,
                            section = MediaSection.MOVIES,
                            rating = rating
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseSeriesList(raw: String): List<MediaItem> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("series_id").trim()
                    if (id.isBlank() || id == "null") continue
                    val name = o.optString("name").ifBlank { "Série $id" }
                    val catId = o.optString("category_id", "0")
                    val cover = o.optString("cover").takeIf { it.startsWith("http") }.orEmpty()
                    val rating = o.optString("rating").takeIf { it != "null" && it != "0" }.orEmpty()
                    val plot = o.optString("plot").takeIf { it != "null" }.orEmpty()
                    val year = o.optString("releaseDate").takeIf { it != "null" }.orEmpty().take(4)
                    add(
                        MediaItem(
                            id = id,
                            num = i + 1,
                            name = name,
                            categoryId = catId,
                            iconUrl = cover,
                            section = MediaSection.SERIES,
                            rating = rating,
                            year = year,
                            plot = plot
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun loadSeriesEpisodes(
        playlist: XtreamPlaylist,
        seriesId: String
    ): Result<List<SeriesEpisode>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(playlist.serverUrl)
            val user = enc(playlist.username)
            val pass = enc(playlist.password)
            val raw = fetchText("$base/player_api.php?username=$user&password=$pass&action=get_series_info&series_id=${enc(seriesId)}")
            val obj = JSONObject(raw)
            val episodesObj = obj.optJSONObject("episodes") ?: return@runCatching emptyList()
            val list = mutableListOf<SeriesEpisode>()
            val keys = episodesObj.keys()
            while (keys.hasNext()) {
                val seasonKey = keys.next()
                val seasonNum = seasonKey.toIntOrNull() ?: 1
                val arr = episodesObj.optJSONArray(seasonKey) ?: continue
                for (i in 0 until arr.length()) {
                    val ep = arr.optJSONObject(i) ?: continue
                    val id = ep.optString("id")
                    if (id.isBlank()) continue
                    val epNum = ep.optInt("episode_num", i + 1)
                    val title = ep.optString("title").ifBlank { "Épisode $epNum" }
                    val ext = ep.optString("container_extension", "mp4").ifBlank { "mp4" }
                    val url = "$base/series/$user/$pass/$id.$ext"
                    list.add(
                        SeriesEpisode(
                            id = id,
                            season = seasonNum,
                            episodeNum = epNum,
                            title = title,
                            streamUrl = url,
                            containerExtension = ext
                        )
                    )
                }
            }
            list.sortedWith(compareBy({ it.season }, { it.episodeNum }))
        }
    }

    private fun loadM3uCatalog(m3uUrl: String): CatalogData {
        require(m3uUrl.startsWith("http://", true) || m3uUrl.startsWith("https://", true)) {
            "URL M3U invalide"
        }
        val text = fetchText(m3uUrl, readTimeoutMs = 30000)
        require(text.contains("#EXTM3U", ignoreCase = true) || text.contains("#EXTINF", ignoreCase = true)) {
            "Fichier M3U invalide"
        }
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val liveItems = mutableListOf<MediaItem>()
        val movieItems = mutableListOf<MediaItem>()
        val groupMap = LinkedHashMap<String, String>()
        var currentName = ""
        var currentGroup = "Général"
        var currentLogo = ""
        var idx = 0

        for (line in lines) {
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                currentName = line.substringAfterLast(',', "").trim().ifBlank { "Flux ${idx + 1}" }
                currentGroup = REGEX_GROUP_TITLE.find(line)?.groupValues?.getOrNull(1)
                    ?.trim().orEmpty().ifBlank { "Général" }
                currentLogo = REGEX_TVG_LOGO.find(line)?.groupValues?.getOrNull(1)
                    ?.trim().orEmpty().takeIf { it.startsWith("http") }.orEmpty()
            } else if (!line.startsWith("#") && (line.startsWith("http://", true) || line.startsWith("https://", true))) {
                idx++
                val gId = groupMap.getOrPut(currentGroup) { "g_${groupMap.size + 1}" }
                val lower = line.lowercase(Locale.ROOT)
                val isMovie = lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".avi") ||
                    currentGroup.contains("film", true) || currentGroup.contains("movie", true) || currentGroup.contains("vod", true)
                val item = MediaItem(
                    id = "m3u_$idx",
                    num = idx,
                    name = currentName.ifBlank { "Flux $idx" },
                    categoryId = gId,
                    iconUrl = currentLogo,
                    streamUrl = line,
                    fallbackUrl = if (line.endsWith(".ts")) line.dropLast(3) + ".m3u8" else if (line.endsWith(".m3u8")) line.dropLast(5) + ".ts" else "",
                    extension = if (lower.endsWith(".m3u8")) "m3u8" else if (lower.endsWith(".mp4")) "mp4" else "ts",
                    section = if (isMovie) MediaSection.MOVIES else MediaSection.LIVE
                )
                if (isMovie) movieItems.add(item) else liveItems.add(item)
                currentName = ""
                currentLogo = ""
            }
        }

        val allCats = groupMap.map { (name, id) -> MediaCategory(id = id, name = name) }
        val liveCats = buildCategoriesWithCounts(allCats.filter { c -> liveItems.any { it.categoryId == c.id } }, liveItems)
        val movieCats = buildCategoriesWithCounts(allCats.filter { c -> movieItems.any { it.categoryId == c.id } }, movieItems)
        val sportsItems = liveItems.filter { isSportsText(it.name) || isSportsText(groupMap.entries.find { e -> e.value == it.categoryId }?.key.orEmpty()) }
            .mapIndexed { i, it -> it.copy(num = i + 1, section = MediaSection.SPORTS) }
        val sportsCats = buildCategoriesWithCounts(allCats.filter { c -> sportsItems.any { it.categoryId == c.id } }, sportsItems)

        return CatalogData(
            liveCategories = liveCats,
            liveItems = liveItems,
            movieCategories = movieCats,
            movieItems = movieItems,
            sportsCategories = sportsCats,
            sportsItems = sportsItems,
            expDate = "M3U",
            accountStatus = "Actif"
        )
    }
}
