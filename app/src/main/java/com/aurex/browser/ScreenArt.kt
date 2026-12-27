package com.aurex.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** The user's own pictures behind chosen screens. Kept in app storage only. */
internal object ScreenArt {
    val SLOTS = listOf("player" to "Player", "settings" to "Settings", "downloads" to "Downloads")

    var version by mutableIntStateOf(0)
        private set
    private val cache = HashMap<String, ImageBitmap?>()

    private fun file(ctx: Context, slot: String) = File(ctx.filesDir, "screen_art_$slot.jpg")

    fun has(ctx: Context, slot: String): Boolean = file(ctx, slot).exists()

    fun load(ctx: Context, slot: String): ImageBitmap? {
        if (!cache.containsKey(slot)) {
            cache[slot] = runCatching {
                val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
                BitmapFactory.decodeFile(file(ctx, slot).path, opts)?.asImageBitmap()
            }.getOrNull()
        }
        return cache[slot]
    }

    /** Copies the picked picture into app storage, shrunk to screen size. */
    suspend fun set(ctx: Context, slot: String, uri: Uri): Boolean {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val bmp = decode(ctx, uri) ?: return@runCatching false
                val tmp = File(ctx.filesDir, "screen_art_$slot.tmp")
                tmp.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                tmp.renameTo(file(ctx, slot))
            }.getOrDefault(false)
        }
        changed(slot)
        return ok
    }

    fun remove(ctx: Context, slot: String) {
        file(ctx, slot).delete()
        changed(slot)
    }

    private fun changed(slot: String) {
        cache.remove(slot)
        version++
    }

    private fun decode(ctx: Context, uri: Uri): Bitmap? {
        val max = 2400
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder also applies the photo's rotation.
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val big = maxOf(info.size.width, info.size.height)
                if (big > max) {
                    d.setTargetSize(info.size.width * max / big, info.size.height * max / big)
                }
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > max) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }
}

/** Draws the picture for [slot], faded. Returns false when none is set. */
@Composable
internal fun screenArtLayer(slot: String, dark: Boolean, modifier: Modifier): Boolean {
    val ctx = LocalContext.current.applicationContext
    val version = ScreenArt.version
    val art = remember(slot, version) { ScreenArt.load(ctx, slot) } ?: return false
    val tint = if (dark) Color(0xFF121B3E) else Color.White
    val top = tint.copy(alpha = if (dark) 0.42f else 0.72f)
    val bottom = tint.copy(alpha = if (dark) 0.12f else 0.55f)
    // Settings cards reach low, so zoom that picture from the top to move its subject down.
    val zoom = if (slot == "settings") 1.18f else 1f
    Box(modifier.fillMaxSize().clipToBounds()) {
        Image(
            bitmap = art,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom
                scaleY = zoom
                transformOrigin = TransformOrigin(0.5f, 0f)
            },
            alignment = Alignment.BottomCenter,
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to top, 0.55f to top, 0.75f to bottom, 1f to bottom)
            )
        )
    }
    return true
}
