package com.moussaid.ultra8k.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moussaid.ultra8k.R
import com.moussaid.ultra8k.model.CatalogData
import com.moussaid.ultra8k.model.MediaSection
import com.moussaid.ultra8k.model.XtreamPlaylist

@Composable
fun HomeScreen(
    playlist: XtreamPlaylist?,
    catalog: CatalogData,
    isReloading: Boolean,
    onOpenSection: (MediaSection) -> Unit,
    onChangePlaylist: () -> Unit,
    onOpenSettings: () -> Unit,
    onReload: () -> Unit,
    onExit: () -> Unit
) {
    MoussaidBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            // Top bar: non-clickable centered logo + playlist/expiry on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist?.name ?: "MOUSSAID",
                        color = MoussaidColors.TextWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isReloading) "Actualisation..." else "Connecté",
                        color = MoussaidColors.GoldSoft,
                        fontSize = 11.sp
                    )
                }
                Box(
                    modifier = Modifier.weight(1.3f),
                    contentAlignment = Alignment.Center
                ) {
                    // Decoration only — NOT clickable or focusable
                    Image(
                        painter = painterResource(id = R.drawable.moussaid_native_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(50.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Expiration",
                        color = MoussaidColors.TextMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = catalog.expDate.ifBlank { playlist?.expDate.orEmpty().ifBlank { "Illimité" } },
                        color = MoussaidColors.Gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main fixed bento layout: Left fixed buttons + Right banner panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Row 1: En direct + Films
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.15f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeTile(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            title = "En direct",
                            countText = "${catalog.liveItems.size}",
                            iconRes = R.drawable.ic_live_tv,
                            bg = MoussaidColors.HomeGreen,
                            bgFocus = MoussaidColors.HomeGreenFocus,
                            onClick = { onOpenSection(MediaSection.LIVE) }
                        )
                        HomeTile(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            title = "Films",
                            countText = "${catalog.movieItems.size}",
                            iconRes = R.drawable.ic_movie,
                            bg = MoussaidColors.HomeGreen,
                            bgFocus = MoussaidColors.HomeGreenFocus,
                            onClick = { onOpenSection(MediaSection.MOVIES) }
                        )
                    }

                    // Row 2: Séries + Sports
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.15f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeTile(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            title = "Séries",
                            countText = "${catalog.seriesItems.size}",
                            iconRes = R.drawable.ic_series,
                            bg = MoussaidColors.HomeGreen,
                            bgFocus = MoussaidColors.HomeGreenFocus,
                            onClick = { onOpenSection(MediaSection.SERIES) }
                        )
                        HomeTile(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            title = "Sports",
                            countText = "${catalog.sportsItems.size}",
                            iconRes = R.drawable.ic_sports,
                            bg = MoussaidColors.HomeGreen,
                            bgFocus = MoussaidColors.HomeGreenFocus,
                            onClick = { onOpenSection(MediaSection.SPORTS) }
                        )
                    }

                    // Row 3: Utility buttons — fixed size/place, subtle light + gold border on focus
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.55f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeUtilityButton(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            label = "Modifier la liste",
                            onClick = onChangePlaylist
                        )
                        HomeUtilityButton(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            label = "Paramètres",
                            onClick = onOpenSettings
                        )
                        HomeUtilityButton(
                            modifier = Modifier.weight(0.85f).fillMaxHeight(),
                            label = if (isReloading) "..." else "Recharger",
                            onClick = onReload
                        )
                        HomeUtilityButton(
                            modifier = Modifier.weight(0.75f).fillMaxHeight(),
                            label = "SORTIR",
                            textColor = Color(0xFFFFB5B5),
                            onClick = onExit
                        )
                    }
                }

                // Right logo/banner panel (decoration only)
                Box(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black)
                        .border(1.dp, MoussaidColors.GoldDim, RoundedCornerShape(14.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.moussaid_native_home_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.72f,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x55000000), Color(0x99000000), Color(0xDD000000))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.moussaid_native_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth(0.92f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "${catalog.liveItems.size} chaînes • ${catalog.movieItems.size} films • ${catalog.seriesItems.size} séries",
                            color = MoussaidColors.GoldSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTile(
    modifier: Modifier,
    title: String,
    countText: String,
    iconRes: Int,
    bg: Color,
    bgFocus: Color,
    onClick: () -> Unit
) {
    FixedFocusBox(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        normalBackground = bg,
        focusedBackground = bgFocus,
        normalBorder = Color(0x552E7D54),
        focusedBorder = MoussaidColors.Gold,
        onClick = onClick
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                color = MoussaidColors.TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = countText,
                color = MoussaidColors.Gold,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun HomeUtilityButton(
    modifier: Modifier,
    label: String,
    textColor: Color = MoussaidColors.TextWhite,
    onClick: () -> Unit
) {
    FixedFocusBox(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        normalBackground = MoussaidColors.HomeTeal,
        focusedBackground = MoussaidColors.HomeTealFocus,
        normalBorder = Color(0x552F6A7A),
        focusedBorder = MoussaidColors.Gold,
        onClick = onClick
    ) { _ ->
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
