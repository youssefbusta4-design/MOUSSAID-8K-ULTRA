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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moussaid.ultra8k.R
import com.moussaid.ultra8k.model.APP_VERSION_LABEL
import com.moussaid.ultra8k.model.PlaylistType
import com.moussaid.ultra8k.model.XtreamPlaylist
import java.util.UUID

@Composable
fun PlaylistScreen(
    playlists: List<XtreamPlaylist>,
    activePlaylistId: String?,
    isConnecting: Boolean,
    errorMessage: String?,
    onSelectPlaylist: (XtreamPlaylist) -> Unit,
    onSavePlaylist: (XtreamPlaylist) -> Unit,
    onDeletePlaylist: (XtreamPlaylist) -> Unit,
    onClearError: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<XtreamPlaylist?>(null) }

    MoussaidBackground {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalAlignment = Alignment.Top
        ) {
            // LEFT AREA: Title + TOP-LEFT playlist cards directly under "| Playlist"
            Column(
                modifier = Modifier
                    .weight(0.66f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(26.dp)
                            .background(MoussaidColors.Gold, RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Playlist",
                        color = MoussaidColors.TextWhite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = APP_VERSION_LABEL,
                        color = MoussaidColors.GoldSoft,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (!errorMessage.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC3B1114))
                            .border(1.dp, MoussaidColors.Danger, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = errorMessage,
                                color = Color(0xFFFFD5D5),
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "×",
                                color = Color.White,
                                fontSize = 18.sp,
                                modifier = Modifier
                                    .clickable { onClearError() }
                                    .padding(horizontal = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (isConnecting) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC0C223B))
                            .border(1.dp, MoussaidColors.GoldDim, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = MoussaidColors.Gold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Connexion au serveur en cours...",
                            color = MoussaidColors.GoldSoft,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // TOP-LEFT aligned grid — starts directly beneath the "| Playlist" title
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 190.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        val isActive = pl.id == activePlaylistId
                        FixedFocusBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp),
                            normalBackground = if (isActive) Color(0xEB0E2744) else MoussaidColors.PanelDark,
                            focusedBackground = MoussaidColors.RowFocused,
                            normalBorder = if (isActive) MoussaidColors.GoldDim else MoussaidColors.BorderCard,
                            focusedBorder = MoussaidColors.Gold,
                            onClick = { onSelectPlaylist(pl) },
                            contentAlignment = Alignment.TopStart
                        ) { _ ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF102A47)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_playlist),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            color = MoussaidColors.TextWhite,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = pl.type.label,
                                            color = MoussaidColors.GoldSoft,
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = if (pl.type == PlaylistType.M3U) pl.m3uUrl else pl.serverUrl,
                                    color = MoussaidColors.TextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (pl.expDate.isNotBlank()) "Exp: ${pl.expDate}" else "Entrer",
                                        color = MoussaidColors.Gold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Modifier",
                                            color = MoussaidColors.TextMuted,
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .clickable {
                                                    editingPlaylist = pl
                                                    showDialog = true
                                                }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                        Text(
                                            text = "Suppr.",
                                            color = Color(0xFFFF8F8F),
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .clickable { onDeletePlaylist(pl) }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Always keep "+ Ajouter une liste de lecture" card visible
                    item(key = "add_playlist_card") {
                        FixedFocusBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp),
                            normalBackground = Color(0xD908192C),
                            focusedBackground = Color(0xF0123357),
                            normalBorder = MoussaidColors.GoldDim,
                            focusedBorder = MoussaidColors.Gold,
                            onClick = {
                                editingPlaylist = null
                                showDialog = true
                            },
                            contentAlignment = Alignment.Center
                        ) { _ ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x33FFC400))
                                        .border(1.5.dp, MoussaidColors.Gold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+",
                                        color = MoussaidColors.Gold,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Ajouter une liste de lecture",
                                    color = MoussaidColors.TextWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(18.dp))

            // RIGHT PANEL: Straight horizontal gold MOUSSAID 8K ULTRA logo (non-clickable decoration)
            Box(
                modifier = Modifier
                    .weight(0.34f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xC703060C))
                    .border(1.dp, MoussaidColors.GoldDim, RoundedCornerShape(14.dp))
                    .padding(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.moussaid_native_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth(0.92f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "100% Gratuit • Sans publicité",
                        color = MoussaidColors.GoldSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    if (showDialog) {
        AddEditPlaylistDialog(
            initial = editingPlaylist,
            onDismiss = { showDialog = false },
            onSubmit = { playlist ->
                showDialog = false
                onSavePlaylist(playlist)
            }
        )
    }
}

@Composable
private fun AddEditPlaylistDialog(
    initial: XtreamPlaylist?,
    onDismiss: () -> Unit,
    onSubmit: (XtreamPlaylist) -> Unit
) {
    var type by remember { mutableStateOf(initial?.type ?: PlaylistType.XTREAM) }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var serverUrl by remember { mutableStateOf(initial?.serverUrl ?: "") }
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var password by remember { mutableStateOf(initial?.password ?: "") }
    var m3uUrl by remember { mutableStateOf(initial?.m3uUrl ?: "") }
    var formError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MoussaidColors.Gold,
        unfocusedBorderColor = MoussaidColors.BorderCard,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = MoussaidColors.Gold,
        focusedLabelColor = MoussaidColors.GoldSoft,
        unfocusedLabelColor = MoussaidColors.TextMuted,
        focusedContainerColor = Color(0xFF06111F),
        unfocusedContainerColor = Color(0xFF050E1A)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xF5071220))
                .border(1.5.dp, MoussaidColors.GoldDim, RoundedCornerShape(14.dp))
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (initial == null) "Ajouter une liste de lecture" else "Modifier la liste",
                    color = MoussaidColors.TextWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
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

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                PlaylistType.entries.forEach { tab ->
                    val selected = tab == type
                    FixedFocusBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        normalBackground = if (selected) Color(0xFF173A61) else Color(0xFF091728),
                        focusedBackground = Color(0xFF1E4875),
                        normalBorder = if (selected) MoussaidColors.Gold else MoussaidColors.BorderCard,
                        onClick = {
                            type = tab
                            formError = null
                        }
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selected) MoussaidColors.Gold else MoussaidColors.TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom de la liste") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (type == PlaylistType.XTREAM) {
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("URL serveur + Port (ex: http://serveur:8080)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                OutlinedTextField(
                    value = m3uUrl,
                    onValueChange = { m3uUrl = it },
                    label = { Text("URL M3U (http://...)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!formError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = formError.orEmpty(), color = Color(0xFFFF8F8F), fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                FixedFocusBox(
                    modifier = Modifier
                        .width(120.dp)
                        .height(42.dp),
                    normalBackground = Color(0xFF102236),
                    onClick = onDismiss
                ) {
                    Text(text = "ANNULER", color = MoussaidColors.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(12.dp))
                FixedFocusBox(
                    modifier = Modifier
                        .width(140.dp)
                        .height(42.dp),
                    normalBackground = Color(0xFF8A6708),
                    focusedBackground = Color(0xFFB5890E),
                    normalBorder = MoussaidColors.Gold,
                    onClick = {
                        val trimmedName = name.trim().ifBlank { "Ma liste" }
                        if (type == PlaylistType.XTREAM) {
                            if (serverUrl.isBlank() || username.isBlank() || password.isBlank()) {
                                formError = "Veuillez remplir URL, Username et Password."
                                return@FixedFocusBox
                            }
                            onSubmit(
                                XtreamPlaylist(
                                    id = initial?.id ?: UUID.randomUUID().toString(),
                                    name = trimmedName,
                                    type = PlaylistType.XTREAM,
                                    serverUrl = serverUrl.trim(),
                                    username = username.trim(),
                                    password = password.trim()
                                )
                            )
                        } else {
                            if (m3uUrl.isBlank()) {
                                formError = "Veuillez entrer une URL M3U valide."
                                return@FixedFocusBox
                            }
                            onSubmit(
                                XtreamPlaylist(
                                    id = initial?.id ?: UUID.randomUUID().toString(),
                                    name = trimmedName,
                                    type = PlaylistType.M3U,
                                    m3uUrl = m3uUrl.trim()
                                )
                            )
                        }
                    }
                ) {
                    Text(
                        text = if (initial == null) "AJOUTER" else "ENREGISTRER",
                        color = Color.Black,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
