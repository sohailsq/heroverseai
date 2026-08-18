package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.HeroCharacter
import com.example.data.model.MediaItem
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceVariantDark
import com.example.ui.theme.accentFor

/**
 * Artwork rendering with a three-step fallback:
 *
 *  1. remote key art from the server (`posterUrl` / `backdropUrl` / `portraitUrl`)
 *  2. a bundled drawable, where the offline dataset has one
 *  3. a generated gradient plate built from the title's own palette
 *
 * Step 3 is what renders before the network answers and whenever the app is
 * offline, so a card is never an empty grey box.
 */

@Composable
private fun GradientPlate(
    seed: Long,
    label: String,
    modifier: Modifier = Modifier,
    shimmer: Boolean = false
) {
    val base = Color(seed)
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(
                    base.copy(alpha = 0.95f),
                    base.copy(alpha = 0.55f).compositeOver(SurfaceVariantDark),
                    SurfaceDark
                )
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        if (shimmer) {
            val transition = rememberInfiniteTransition(label = "plate_shimmer")
            val alpha by transition.animateFloat(
                initialValue = 0.05f,
                targetValue = 0.16f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "plate_shimmer_alpha"
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = alpha))
            )
        }
        Text(
            text = label.take(1).uppercase(),
            style = MaterialTheme.typography.displayLarge,
            color = Color.White.copy(alpha = 0.22f),
            fontWeight = FontWeight.Black
        )
    }
}

private fun Color.compositeOver(background: Color): Color {
    val a = alpha
    return Color(
        red = red * a + background.red * (1 - a),
        green = green * a + background.green * (1 - a),
        blue = blue * a + background.blue * (1 - a),
        alpha = 1f
    )
}

@Composable
private fun RemoteOrFallback(
    url: String,
    fallbackResId: Int?,
    seed: Long,
    label: String,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    if (url.isNotEmpty()) {
        val painter = rememberAsyncImagePainter(
            model = ImageRequest.Builder(LocalContext.current)
                .data(url)
                .crossfade(true)
                .build()
        )
        // Backed by mutableStateOf inside the painter, so reading it here is observable.
        val state = painter.state

        Box(modifier) {
            // Keep the plate underneath while loading, and permanently if the
            // request fails, so a dropped connection never leaves a blank card.
            if (state !is AsyncImagePainter.State.Success) {
                GradientPlate(
                    seed = seed,
                    label = label,
                    modifier = Modifier.fillMaxSize(),
                    shimmer = state is AsyncImagePainter.State.Loading
                )
            }
            Image(
                painter = painter,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    if (fallbackResId != null) {
        Image(
            painter = painterResource(id = fallbackResId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
        return
    }

    GradientPlate(seed = seed, label = label, modifier = modifier)
}

@Composable
fun MediaPoster(
    media: MediaItem,
    modifier: Modifier = Modifier,
    contentDescription: String? = media.title
) = RemoteOrFallback(
    url = media.posterUrl,
    fallbackResId = media.backdropResId,
    seed = media.posterColorSeed,
    label = media.title,
    contentDescription = contentDescription,
    modifier = modifier
)

@Composable
fun MediaBackdrop(
    media: MediaItem,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) = RemoteOrFallback(
    url = media.backdropUrl,
    fallbackResId = media.backdropResId,
    seed = media.posterColorSeed,
    label = media.title,
    contentDescription = contentDescription,
    modifier = modifier
)

/** Portrait key art for the featured pager. */
@Composable
fun MediaHero(
    media: MediaItem,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) = RemoteOrFallback(
    url = media.heroUrl.ifEmpty { media.backdropUrl },
    fallbackResId = media.backdropResId,
    seed = media.posterColorSeed,
    label = media.title,
    contentDescription = contentDescription,
    modifier = modifier
)

@Composable
fun CharacterPortrait(
    character: HeroCharacter,
    modifier: Modifier = Modifier,
    contentDescription: String? = character.name
) = RemoteOrFallback(
    url = character.portraitUrl,
    fallbackResId = null,
    seed = character.accentColor,
    label = character.name,
    contentDescription = contentDescription,
    modifier = modifier
)

/** Universe accent for a media item, used for chips and rules on cards. */
@Composable
fun getUniverseColor(universe: com.example.data.model.UniverseType): Color = accentFor(universe)
