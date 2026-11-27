package io.github.mohtasimijaz.routinefitness.ui.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Slightly above centre, so faces and plates stay in view when a photo is cropped. */
val PhotoUpperCenter: Alignment = BiasAlignment(0f, -0.25f)

/**
 * A real photo from the app's resources, cropped to fill [modifier]'s size.
 * Decoding happens off the main thread, at about [widthPx] wide (small slots decode a smaller
 * copy), and decoded photos are kept in a memory cache so scrolling doesn't decode them again.
 * Until it is ready the slot shows a soft tint; then the photo fades in.
 */
@Composable
fun RfPhoto(
    @DrawableRes res: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    widthPx: Int = PhotoCache.FULL_WIDTH,
    alignment: Alignment = PhotoUpperCenter,
) {
    val context = LocalContext.current
    val cached = remember(res, widthPx) { PhotoCache.cached(res, widthPx) }
    val bitmap by produceState(initialValue = cached, res, widthPx) {
        if (value == null) value = withContext(Dispatchers.IO) { PhotoCache.load(context, res, widthPx) }
    }
    // A cached photo appears at once; a freshly decoded one fades in.
    val alpha by animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "photoFade",
    )
    Box(modifier = modifier.background(RoutineFitnessTheme.colors.surfaceAlt)) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alignment = alignment,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { this.alpha = alpha },
            )
        }
    }
}

/** Decoded photos, shared by all screens. Holds about 1/8 of the app's memory at most. */
object PhotoCache {
    const val FULL_WIDTH = 900
    const val THUMB_WIDTH = 240

    private val cache = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8 / 1024).toInt()) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4 / 1024
    }

    private fun key(res: Int, widthPx: Int) = "$res@${sampleSizeFor(FULL_WIDTH, widthPx)}"

    fun cached(res: Int, widthPx: Int): ImageBitmap? = cache.get(key(res, widthPx))

    /** Decodes on the calling (background) thread. Returns null if the resource can't be read. */
    fun load(context: Context, res: Int, widthPx: Int): ImageBitmap? {
        cache.get(key(res, widthPx))?.let { return it }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, res, bounds)
        if (bounds.outWidth <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, widthPx)
            inPreferredConfig = if (widthPx <= THUMB_WIDTH) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        val bitmap = BitmapFactory.decodeResource(context.resources, res, options) ?: return null
        bitmap.prepareToDraw() // upload to the GPU now, in the background, not during the first scroll frame
        return bitmap.asImageBitmap().also { cache.put(key(res, widthPx), it) }
    }

}

/** Largest power of two that still keeps the decoded width at or above [targetWidth]. */
internal fun sampleSizeFor(sourceWidth: Int, targetWidth: Int): Int {
    var size = 1
    while (sourceWidth / (size * 2) >= targetWidth) size *= 2
    return size
}
