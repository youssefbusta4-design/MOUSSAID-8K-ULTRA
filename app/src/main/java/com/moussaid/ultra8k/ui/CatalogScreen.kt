package com.moussaid.ultra8k.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moussaid.ultra8k.R
import com.moussaid.ultra8k.model.CatalogData
import com.moussaid.ultra8k.model.MediaItem
import com.moussaid.ultra8k.model.MediaSection
import com.moussaid.ultra8k.model.PlayerRequest
import com.moussaid.ultra8k.model.SeriesEpisode
import com.moussaid.ultra8k.model.XtreamPlaylist

@Composable
fun CatalogScreen(
    section: MediaSection,
    playlist: XtreamPlaylist?,
    catalog: CatalogData,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onLoadSeriesEpisodes: suspend (XtreamPlaylist, String) -> Result<List<SeriesEpisode>>,
    onPlay: (PlayerRequest) -> Unit,
    onBackHome: () -> Unit
) {
    val categories = remember(catalog, section) { catalog.categoriesFor(section) }
    val allItems = remember(catalog, section) { catalog.itemsFor(section) }
    var selectedCategoryId by remember(section) { mutableStateOf("ALL") }
    var searchQuery by remember(section) { mutableStateOf("") }
    var onlyFavorites by remember(section) { mutableStateOf(false) }

    val filteredItems = remember(allItems, selectedCategoryId, searchQuery, onlyFavorites, favorites) {
        val q = searchQuery.trim()
        allItems.filter { item ->
            val catOk = selectedCategoryId == "ALL" || item.categoryId == selectedCategoryId
            val favOk = !onlyFavorites || item.id in favorites
            val searchOk = q.isEmpty() || item.name.contains(q, ignoreCase = true)
            catOk && favOk && searchOk
        }
    }

    var selectedItem by remember(section, filteredItems) {
        mutableStateOf(filteredItems.firstOrNull())
    }
    var activeSeries by remember { mutableStateOf<MediaItem?>(null) }

    val isLiveMode = section == MediaSection.LIVE || section == MediaSection.SPORTS

    MoussaidBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Color(0xE6050D1A))
                    .border(0.5.dp, MoussaidColors.BorderSubtle)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FixedFocusBox(
                    modifier = Modifier
                        .width(106.dp)
                        .height(36.dp),
                    normalBackground = Color(0xFF0C223B),
                    focusedBackground = Color(0xFF163A63),
                    onClick = onBackHome
                ) {
                    Text(
                        text = "‹ Domicile",
                        color = MoussaidColors.TextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = section.title,
                    color = MoussaidColors.Gold,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                // Non-clickable decorative logo
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.moussaid_native_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(36.dp)
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Rechercher...", color = MoussaidColors.TextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MoussaidColors.Gold,
                        unfocusedBorderColor = MoussaidColors.BorderCard,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF06111F),
                        unfocusedContainerColor = Color(0xFF06111F)
                    ),
                    modifier = Modifier
                        .width(190.dp)
                        .height(52.dp)
                )

                FixedFocusBox(
                    modifier = Modifier
                        .width(96.dp)
                        .height(36.dp),
                    normalBackground = if (onlyFavorites) Color(0xFF6B5009) else Color(0xFF0C223B),
                    normalBorder = if (onlyFavorites) MoussaidColors.Gold else MoussaidColors.BorderCard,
                    onClick = { onlyFavorites = !onlyFavorites }
                ) {
                    Text(
                        text = "★ Favoris",
                        color = if (onlyFavorites) MoussaidColors.Gold else MoussaidColors.TextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Main content area: attached columns
            Row(modifier = Modifier.fillMaxSize()) {
                // LEFT: Categories column (attached rows, gold counts)
                LazyColumn(
                    modifier = Modifier
                        .width(215.dp)
                        .fillMaxHeight()
                        .background(Color(0xEB061121))
                        .border(0.5.dp, MoussaidColors.BorderSubtle)
                ) {
                    itemsIndexed(categories, key = { idx, c -> "${c.id}_$idx" }) { idx, cat ->
                        val isSelected = cat.id == selectedCategoryId
                        var isFocused by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .background(
                                    when {
                                        isFocused -> MoussaidColors.RowFocused
                                        isSelected -> Color(0xFF102A49)
                                        idx % 2 == 0 -> MoussaidColors.RowBase
                                        else -> MoussaidColors.RowAlt
                                    }
                                )
                                .border(
                                    width = if (isFocused || isSelected) 1.dp else 0.5.dp,
                                    color = if (isFocused || isSelected) MoussaidColors.Gold else MoussaidColors.BorderSubtle,
                                    shape = RectangleShape
                                )
                                .onFocusChanged { isFocused = it.isFocused }
                                .clickable { selectedCategoryId = cat.id }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cat.name,
                                color = if (isSelected || isFocused) MoussaidColors.Gold else MoussaidColors.TextWhite,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${cat.count}",
                                color = MoussaidColors.Gold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isLiveMode) {
                    // MIDDLE: Attached channel list rows (small clean circular logo + gold number)
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .background(Color(0xD9050F1E))
                            .border(0.5.dp, MoussaidColors.BorderSubtle)
                    ) {
                        if (filteredItems.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Aucune chaîne trouvée",
                                        color = MoussaidColors.TextMuted,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(filteredItems, key = { idx, row -> "${row.id}_$idx" }) { idx, item ->
                                val isSelected = selectedItem?.id == item.id
                                var isFocused by remember { mutableStateOf(false) }
                                val isFav = item.id in favorites
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .background(
                                            when {
                                                isFocused -> MoussaidColors.RowFocused
                                                isSelected -> Color(0xFF102A49)
                                                idx % 2 == 0 -> MoussaidColors.RowBase
                                                else -> MoussaidColors.RowAlt
                                            }
                                        )
                                        .border(
                                            width = if (isFocused || isSelected) 1.5.dp else 0.5.dp,
                                            color = if (isFocused || isSelected) MoussaidColors.Gold else MoussaidColors.BorderSubtle,
                                            shape = RectangleShape
                                        )
                                        .onFocusChanged {
                                            isFocused = it.isFocused
                                            if (it.isFocused) selectedItem = item
                                        }
                                        .clickable {
                                            selectedItem = item
                                            onPlay(
                                                PlayerRequest(
                                                    title = item.name,
                                                    section = section,
                                                    primaryUrl = item.streamUrl,
                                                    fallbackUrl = item.fallbackUrl,
                                                    logoUrl = item.iconUrl,
                                                    queue = filteredItems,
                                                    currentIndex = idx
                                                )
                                            )
                                        }
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.num}",
                                        color = MoussaidColors.Gold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(34.dp)
                                    )
                                    // Compact circular channel icon (NOT big white box)
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0B1F38))
                                            .border(1.dp, Color(0x664A81B5), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SafeRemoteImage(
                                            url = item.iconUrl,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Text(
                                                text = item.name.take(2).uppercase(),
                                                color = MoussaidColors.GoldSoft,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = item.name,
                                        color = if (isSelected || isFocused) MoussaidColors.Gold else MoussaidColors.TextWhite,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (isFav) "★" else "☆",
                                        color = if (isFav) MoussaidColors.Gold else MoussaidColors.TextMuted,
                                        fontSize = 16.sp,
                                        modifier = Modifier
                                            .clickable { onToggleFavorite(item.id) }
                                            .padding(horizontal = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // RIGHT: Selected channel info & direct fullscreen launch
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val current = selectedItem
                        if (current != null) {
                            val idx = filteredItems.indexOfFirst { it.id == current.id }.coerceAtLeast(0)
                            FixedFocusBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                normalBackground = Color(0xE6040B16),
                                focusedBackground = Color(0xF00B1D36),
                                normalBorder = MoussaidColors.GoldDim,
                                focusedBorder = MoussaidColors.Gold,
                                onClick = {
                                    onPlay(
                                        PlayerRequest(
                                            title = current.name,
                                            section = section,
                                            primaryUrl = current.streamUrl,
                                            fallbackUrl = current.fallbackUrl,
                                            logoUrl = current.iconUrl,
                                            queue = filteredItems,
                                            currentIndex = idx
                                        )
                                    )
                                }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(96.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF0A1D35))
                                            .border(1.dp, MoussaidColors.GoldDim, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SafeRemoteImage(
                                            url = current.iconUrl,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.moussaid_native_logo),
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .fillMaxWidth(0.85f)
                                                    .padding(4.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = current.name,
                                        color = MoussaidColors.TextWhite,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Format: ${current.extension.uppercase()} • Auto TS ↔ HLS",
                                        color = MoussaidColors.GoldSoft,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MoussaidColors.Gold)
                                            .padding(horizontal = 20.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "▶ LIRE EN PLEIN ÉCRAN",
                                            color = Color.Black,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FixedFocusBox(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp),
                                    normalBackground = Color(0xFF0C223B),
                                    onClick = { onToggleFavorite(current.id) }
                                ) {
                                    Text(
                                        text = if (current.id in favorites) "★ Retirer des favoris" else "☆ Ajouter aux favoris",
                                        color = MoussaidColors.GoldSoft,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Sélectionnez une chaîne", color = MoussaidColors.TextMuted, fontSize = 14.sp)
                            }
                        }
                    }
                } else {
                    // Movies / Series Poster Grid
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 132.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        itemsIndexed(filteredItems, key = { idx, row -> "${row.id}_$idx" }) { idx, item ->
                            FixedFocusBox(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                normalBackground = Color(0xE0071324),
                                focusedBackground = Color(0xF0123052),
                                onClick = {
                                    if (section == MediaSection.SERIES) {
                                        activeSeries = item
                                    } else {
                                                                                onPlay(
                                            PlayerRequest(
                                                title = item.name,
                                                section = section,
                                                primaryUrl = item.streamUrl,
                                                fallbackUrl = item.fallbackUrl,
                                                logoUrl = item.iconUrl,
                                                queue = filteredItems,
                                                currentIndex = idx
                                            )
                                        )
                                    }
                                },
                                contentAlignment = Alignment.TopStart
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.68f)
                                            .background(Color(0xFF0A1D35)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SafeRemoteImage(
                                            url = item.iconUrl,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.moussaid_native_logo),
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .fillMaxWidth(0.75f)
                                                    .padding(8.dp)
                                            )
                                        }
                                        if (item.rating.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xCC000000))
                                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "★ ${item.rating}",
                                                    color = MoussaidColors.Gold,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = item.name,
                                        color = MoussaidColors.TextWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val seriesItem = activeSeries
    if (seriesItem != null && playlist != null) {
        SeriesEpisodesDialog(
            series = seriesItem,
            playlist = playlist,
            onLoadEpisodes = onLoadSeriesEpisodes,
            onDismiss = { activeSeries = null },
            onSelectEpisode = { ep ->
                activeSeries = null
                onPlay(
                    PlayerRequest(
                        title = "${seriesItem.name} - S${ep.season}E${ep.episodeNum} ${ep.title}",
                        section = MediaSection.SERIES,
                        primaryUrl = ep.streamUrl,
                        logoUrl = seriesItem.iconUrl
                    )
                )
            }
        )
    }
}

@Composable
private fun SeriesEpisodesDialog(
    series: MediaItem,
    playlist: XtreamPlaylist,
    onLoadEpisodes: suspend (XtreamPlaylist, String) -> Result<List<SeriesEpisode>>,
    onDismiss: () -> Unit,
    onSelectEpisode: (SeriesEpisode) -> Unit
) {
    var loading by remember(series.id) { mutableStateOf(true) }
    var error by remember(series.id) { mutableStateOf<String?>(null) }
    var episodes by remember(series.id) { mutableStateOf<List<SeriesEpisode>>(emptyList()) }

    LaunchedEffect(series.id) {
        loading = true
        error = null
        val res = onLoadEpisodes(playlist, series.id)
        loading = false
        res.onSuccess { episodes = it }
            .onFailure { error = it.message ?: "Impossible de charger les épisodes" }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .fillMaxHeight(0.84f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xF5071220))
                .border(1.5.dp, MoussaidColors.GoldDim, RoundedCornerShape(14.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = series.name,
                    color = MoussaidColors.Gold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                FixedFocusBox(
                    modifier = Modifier.size(34.dp),
                    normalBackground = Color(0xFF0D2138),
                    onClick = onDismiss
                ) {
                    Text(text = "×", color = Color.White, fontSize = 20.sp)
                }
            }
            if (series.plot.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = series.plot,
                    color = MoussaidColors.TextMuted,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            when {
                loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MoussaidColors.Gold)
                    }
                }
                error != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = error.orEmpty(), color = Color(0xFFFF8F8F), fontSize = 13.sp)
                    }
                }
                episodes.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "Aucun épisode disponible", color = MoussaidColors.TextMuted, fontSize = 13.sp)
                    }
                }
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(episodes, key = { idx, e -> "${e.id}_$idx" }) { _, ep ->
                            FixedFocusBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                normalBackground = MoussaidColors.RowBase,
                                focusedBackground = MoussaidColors.RowFocused,
                                onClick = { onSelectEpisode(ep) },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "S${ep.season}E${ep.episodeNum}",
                                        color = MoussaidColors.Gold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(64.dp)
                                    )
                                    Text(
                                        text = ep.title,
                                        color = MoussaidColors.TextWhite,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(text = "▶", color = MoussaidColors.Gold, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
