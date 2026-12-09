package yos.music.player.ui.widgets.basic

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import yos.music.player.ui.widgets.backdrop.Backdrop
import yos.music.player.ui.widgets.backdrop.drawBackdrop
import yos.music.player.ui.widgets.backdrop.effects.blur
import yos.music.player.ui.widgets.backdrop.effects.colorControls
import yos.music.player.ui.widgets.backdrop.effects.lens
import yos.music.player.ui.widgets.backdrop.highlight.Highlight
import yos.music.player.ui.widgets.backdrop.shadow.Shadow

/**
 * The backdrop content (app UI) that a liquid glass surface samples from.
 */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * The backdrop blur pipeline requires [android.graphics.RenderEffect] on a
 * [android.graphics.RenderNode], available from Android 12 (API 31).
 */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

/**
 * Applies BitChord / Kyant0-style Apple Liquid Glass (frosted blur + refraction lens +
 * specular highlight rim + soft shadow) when [LocalAppBackdrop] is provided on API 31+,
 * falling back to a translucent frosted surface with a hairline rim otherwise.
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    blurRadius: Dp = 12.dp,
    tintAlpha: Float = 0.42f,
    enableLens: Boolean = true,
): Modifier {
    val backdrop = LocalAppBackdrop.current
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val tintColor = if (isLight) Color.White.copy(alpha = tintAlpha) else Color(0xFF1C1C1E).copy(alpha = tintAlpha + 0.12f)
    val rimColor = if (isLight) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f)

    if (backdrop != null && isGlassSupported()) {
        return this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                colorControls(brightness = if (isLight) 0.04f else -0.04f, saturation = 1.25f)
                blur(blurRadius.toPx())
                if (enableLens && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && size.isSpecified && size.minDimension > 0f) {
                    lens(
                        refractionHeight = 20.dp.toPx(),
                        refractionAmount = 24.dp.toPx(),
                        depthEffect = true,
                    )
                }
            },
            highlight = {
                Highlight.Default.copy(width = 0.75.dp)
            },
            shadow = {
                Shadow(radius = 12.dp, color = Color.Black.copy(alpha = 0.18f))
            },
            onDrawSurface = {
                drawRect(tintColor)
            },
        )
    }

    return this
        .clip(shape)
        .background(tintColor)
        .border(0.75.dp, rimColor, shape)
}
