package com.moussaid.ultra8k.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moussaid.ultra8k.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object MoussaidColors {
    val BlackBg = Color(0xFF000000)
    val DeepNavy = Color(0xFF040914)
    val PanelDark = Color(0xCC091322)
    val PanelHeader = Color(0xFF0A1B31)
    val RowBase = Color(0xE00A1B31)
    val RowAlt = Color(0xE0071426)
    val RowFocused = Color(0xF0123052)
    val Gold = Color(0xFFFFC400)
    val GoldSoft = Color(0xFFF5C451)
    val GoldDim = Color(0xFF8A6B1A)
    val HomeGreen = Color(0xFF0C3B24)
    val HomeGreenFocus = Color(0xFF145435)
    val HomeTeal = Color(0xFF0A2E38)
    val HomeTealFocus = Color(0xFF114554)
    val BorderSubtle = Color(0x443B597A)
    val BorderCard = Color(0x664B6B8F)
    val TextWhite = Color(0xFFFFFFFF)
    val TextMuted = Color(0xFFB4C3D4)
    val Danger = Color(0xFFD94A4A)
    val Success = Color(0xFF35C47A)
}

@Composable
fun MoussaidBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MoussaidColors.BlackBg)
    ) {
        Image(
            painter = painterResource(id = R.drawable.moussaid_native_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.52f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xD902050B),
                            Color(0xB8040B16),
                            Color(0xE602050A)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(4.dp)
        ) {
            content()
        }
    }
}

@Composable
fun FixedFocusBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    normalBackground: Color = MoussaidColors.PanelDark,
    focusedBackground: Color = MoussaidColors.RowFocused,
    normalBorder: Color = MoussaidColors.BorderCard,
    focusedBorder: Color = MoussaidColors.Gold,
    borderWidth: Dp = 1.5.dp,
    onClick: () -> Unit,
    onFocused: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.(Boolean) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bg = if (focused) focusedBackground else normalBackground
    val stroke = if (focused) focusedBorder else normalBorder
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(BorderStroke(if (focused) 2.5.dp else borderWidth, stroke), shape)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused?.invoke()
            }
            .clickable(onClick = onClick),
        contentAlignment = contentAlignment
    ) {
        content(focused)
    }
}

private object ImageMemoryCache {
    private val maxKb: Int = run {
        val maxMemKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt().coerceAtLeast(16384)
        minOf(10 * 1024, (maxMemKb / 10).coerceAtLeast(3072))
    }
    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }
    val fetchLimiter = Semaphore(4)
    fun get(url: String): Bitmap? = cache.get(url)
    fun put(url: String, bmp: Bitmap) {
        cache.put(url, bmp)
    }
}

@Composable
fun SafeRemoteImage(
    url: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    placeholder: @Composable () -> Unit
) {
    var bitmap by remember(url) { mutableStateOf(if (url.startsWith("http")) ImageMemoryCache.get(url) else null) }
    LaunchedEffect(url) {
        if (!url.startsWith("http") || bitmap != null) return@LaunchedEffect
        val loaded = ImageMemoryCache.fetchLimiter.withPermit {
            ImageMemoryCache.get(url)?.let { return@withPermit it }
            withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4500
                        readTimeout = 6500
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "MOUSSAID-8K-ULTRA/1.0")
                    }
                    try {
                        if (conn.responseCode !in 200..299) return@runCatching null
                        val maxBytes = 2 * 1024 * 1024
                        val bytes = conn.inputStream.use { input ->
                            val out = java.io.ByteArrayOutputStream()
                            val buf = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                total += read
                                if (total > maxBytes) return@runCatching null
                                out.write(buf, 0, read)
                            }
                            out.toByteArray()
                        }
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                        var sample = 1
                        while (opts.outWidth / sample > 320 || opts.outHeight / sample > 320) {
                            sample *= 2
                        }
                        val decodeOpts = BitmapFactory.Options().apply {
                            inSampleSize = sample
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
            }
        }
        if (loaded != null) {
            ImageMemoryCache.put(url, loaded)
            bitmap = loaded
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        placeholder()
    }
}
