package com.moussaid.ultra8k.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moussaid.ultra8k.R
import com.moussaid.ultra8k.model.APP_VERSION_LABEL
import com.moussaid.ultra8k.model.AppSettings
import com.moussaid.ultra8k.model.StreamFormat

private val SUB_TEXT_COLORS = listOf(
    "Blanc" to 0xFFFFFFFFL,
    "Jaune" to 0xFFFFD600L,
    "Cyan" to 0xFF00E5FFL,
    "Vert" to 0xFF69F0AEL,
    "Rose" to 0xFFFF80ABL,
    "Orange" to 0xFFFFAB40L
)

private val SUB_BG_COLORS = listOf(
    "Aucun" to 0x00000000L,
    "Noir 60%" to 0x99000000L,
    "Noir 100%" to 0xFF000000L,
    "Bleu nuit" to 0xCC0A1D35L
)

@Composable
fun SettingsScreen(
    settings: AppSettings,
    favoritesCount: Int,
    onUpdateSettings: (AppSettings) -> Unit,
    onClearFavorites: () -> Unit,
    onChangePlaylist: () -> Unit,
    onBackHome: () -> Unit
) {
    var clearedBanner by remember { mutableStateOf(false) }
    val sub = settings.subtitles

    MoussaidBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(Color(0xE6050D1A))
                    .border(0.5.dp, MoussaidColors.BorderSubtle)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FixedFocusBox(
                    modifier = Modifier
                        .width(106.dp)
                        .height(36.dp),
                    normalBackground = Color(0xFF0C223B),
                    onClick = onBackHome
                ) {
                    Text("‹ Domicile", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = "Paramètres",
                    color = MoussaidColors.Gold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.moussaid_native_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(36.dp)
                    )
                }
                Text(
                    text = APP_VERSION_LABEL,
                    color = MoussaidColors.GoldSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Subtitle Settings Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoussaidColors.PanelDark)
                        .border(1.dp, MoussaidColors.GoldDim, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Paramètres des sous-titres",
                        color = MoussaidColors.Gold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Enable toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Activer les sous-titres", color = Color.White, fontSize = 14.sp)
                        FixedFocusBox(
                            modifier = Modifier
                                .width(110.dp)
                                .height(36.dp),
                            normalBackground = if (sub.enabled) Color(0xFF1A6B40) else Color(0xFF1B2B40),
                            normalBorder = if (sub.enabled) MoussaidColors.Success else MoussaidColors.BorderCard,
                            onClick = {
                                onUpdateSettings(settings.copy(subtitles = sub.copy(enabled = !sub.enabled)))
                            }
                        ) {
                            Text(
                                text = if (sub.enabled) "ACTIVÉ" else "DÉSACTIVÉ",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Size - 12pt +
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Taille des sous-titres", color = Color.White, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FixedFocusBox(
                                modifier = Modifier.size(38.dp),
                                normalBackground = Color(0xFF0C223B),
                                onClick = {
                                    onUpdateSettings(settings.copy(subtitles = sub.copy(sizePt = (sub.sizePt - 2).coerceAtLeast(12))))
                                }
                            ) { Text("−", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF071525))
                                    .border(1.dp, MoussaidColors.BorderCard, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${sub.sizePt}pt", color = MoussaidColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            FixedFocusBox(
                                modifier = Modifier.size(38.dp),
                                normalBackground = Color(0xFF0C223B),
                                onClick = {
                                    onUpdateSettings(settings.copy(subtitles = sub.copy(sizePt = (sub.sizePt + 2).coerceAtMost(28))))
                                }
                            ) { Text("+", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                        }
                    }

                    // Color swatches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Couleur des sous-titres", color = Color.White, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SUB_TEXT_COLORS.forEach { (_, hex) ->
                                val selected = sub.colorHex == hex
                                FixedFocusBox(
                                    modifier = Modifier.size(32.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    normalBackground = Color(hex),
                                    focusedBackground = Color(hex),
                                    normalBorder = if (selected) MoussaidColors.Gold else Color(0x66FFFFFF),
                                    borderWidth = if (selected) 2.5.dp else 1.dp,
                                    onClick = { onUpdateSettings(settings.copy(subtitles = sub.copy(colorHex = hex))) }
                                ) {}
                            }
                        }
                    }

                    // Background swatches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Arrière-plan des sous-titres", color = Color.White, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SUB_BG_COLORS.forEach { (label, hex) ->
                                val selected = sub.backgroundHex == hex
                                FixedFocusBox(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .padding(horizontal = 0.dp),
                                    normalBackground = if (selected) Color(0xFF173A61) else Color(0xFF0A1B31),
                                    normalBorder = if (selected) MoussaidColors.Gold else MoussaidColors.BorderCard,
                                    onClick = { onUpdateSettings(settings.copy(subtitles = sub.copy(backgroundHex = hex))) }
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) MoussaidColors.Gold else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Live preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF040911))
                            .border(0.5.dp, MoussaidColors.BorderSubtle, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(sub.backgroundHex))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Aperçu sous-titre MOUSSAID 8K ULTRA",
                                color = Color(sub.colorHex),
                                fontSize = sub.sizePt.coerceIn(12, 24).sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Stream Format Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoussaidColors.PanelDark)
                        .border(1.dp, MoussaidColors.BorderCard, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Format de flux (Live / Sports)",
                        color = MoussaidColors.Gold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StreamFormat.entries.forEach { fmt ->
                            val selected = settings.streamFormat == fmt
                            FixedFocusBox(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                normalBackground = if (selected) Color(0xFF173A61) else Color(0xFF0A1B31),
                                normalBorder = if (selected) MoussaidColors.Gold else MoussaidColors.BorderCard,
                                onClick = { onUpdateSettings(settings.copy(streamFormat = fmt)) }
                            ) {
                                Text(
                                    text = fmt.label,
                                    color = if (selected) MoussaidColors.Gold else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Actions Panel
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    FixedFocusBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        normalBackground = Color(0xFF0C223B),
                        onClick = onChangePlaylist
                    ) {
                        Text("Changer de liste", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    FixedFocusBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        normalBackground = Color(0xFF331518),
                        normalBorder = Color(0x88D94A4A),
                        onClick = {
                            onClearFavorites()
                            clearedBanner = true
                        }
                    ) {
                        Text(
                            text = if (clearedBanner) "Favoris effacés ✓" else "Effacer les favoris ($favoritesCount)",
                            color = Color(0xFFFFB5B5),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
