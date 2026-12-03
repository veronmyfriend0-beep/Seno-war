package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.ui.theme.ObsidianNight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

@DrawableRes
fun arenaDrawableRes(mapId: String): Int = when (mapId) {
    "desert_battlefield" -> R.drawable.img_arena_desert
    "abandoned_base" -> R.drawable.img_arena_base
    "dense_forest" -> R.drawable.img_arena_forest
    "industrial_city" -> R.drawable.img_arena_industrial
    "snow_zone" -> R.drawable.img_arena_snow
    "underground_bunker" -> R.drawable.img_arena_bunker
    "ancient_dungeon" -> R.drawable.img_arena_bunker
    "ruined_castle" -> R.drawable.img_arena_base
    "underground_lab" -> R.drawable.img_arena_industrial
    "volcanic_arena" -> R.drawable.img_arena_desert
    else -> R.drawable.img_arena_desert
}

private object AsyncDrawableCache {
    val bitmaps = ConcurrentHashMap<Long, ImageBitmap>()

    fun cacheKey(@DrawableRes resId: Int, sampleSize: Int, rgb565: Boolean): Long =
        (resId.toLong() shl 16) or ((sampleSize.coerceAtLeast(1) and 0x7FFF).toLong() shl 1) or (if (rgb565) 1L else 0L)
}

@Composable
fun rememberAsyncDrawableBitmap(
    @DrawableRes resId: Int,
    sampleSize: Int = 1,
    rgb565: Boolean = false
): ImageBitmap? {
    val context = LocalContext.current
    val key = remember(resId, sampleSize, rgb565) {
        AsyncDrawableCache.cacheKey(resId, sampleSize, rgb565)
    }
    val cachedNow = AsyncDrawableCache.bitmaps[key]
    val state by produceState<ImageBitmap?>(initialValue = cachedNow, key1 = key) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                AsyncDrawableCache.bitmaps[key] ?: runCatching {
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize.coerceAtLeast(1)
                        inPreferredConfig = if (rgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
                    }
                    BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()?.also {
                        AsyncDrawableCache.bitmaps[key] = it
                    }
                }.getOrNull()
            }
        }
    }
    return state
}

@Composable
fun AsyncDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    alpha: Float = 1f,
    sampleSize: Int = 1,
    rgb565: Boolean = false,
    placeholderColor: Color = ObsidianNight
) {
    val bitmap = rememberAsyncDrawableBitmap(resId = resId, sampleSize = sampleSize, rgb565 = rgb565)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            alpha = alpha,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(placeholderColor))
    }
}

