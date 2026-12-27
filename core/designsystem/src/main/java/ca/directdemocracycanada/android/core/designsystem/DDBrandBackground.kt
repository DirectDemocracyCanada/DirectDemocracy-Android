package ca.directdemocracycanada.android.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Port of iOS BrandLogoTile (AuthChrome.swift):
 * White tile in both appearances so the navy check and red maple leaf always read cleanly.
 */
@Composable
fun DDBrandLogoTile(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val corner = size * 0.24f
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, Color.Black.copy(alpha = 0.08f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.dd_brand_logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size * 1.08f),
        )
    }
}

/**
 * Port of iOS BrandWordmark: heavy "DirectDemocracy" over tracked bold "CANADA".
 */
@Composable
fun DDBrandWordmark(
    nameSize: TextUnit = 16.sp,
    alignment: Alignment.Horizontal = Alignment.Start,
    nameColor: Color = DDTheme.colors.textPrimary,
    countryColor: Color = DDTheme.colors.textSecondary,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = alignment,
    ) {
        Text(
            text = "DirectDemocracy",
            fontSize = nameSize,
            fontWeight = FontWeight.ExtraBold,
            color = nameColor,
            maxLines = 1,
            lineHeight = nameSize * 1.05f,
        )
        Text(
            text = "CANADA",
            fontSize = nameSize * 0.58f,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            color = countryColor,
            maxLines = 1,
            lineHeight = nameSize * 0.72f,
        )
    }
}

/**
 * Port of iOS WebBrandRootBackground (WebBrandBackground.swift):
 * Soft monochrome gradient + soft ambient circles + centered rotated hero mark
 * + 8x5 staggered tiled grayscale maple logo pattern rotated -12 degrees.
 */
@Composable
fun DDBrandWatermarkBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = DDTheme.colors
    val gradient = if (colors.isDark) {
        Brush.linearGradient(listOf(Color(0xFF000000), Color(0xFF101012)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFF5F5F5), Color(0xFFFAFAFA)))
    }
    val grayscale = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val logoPainter = painterResource(id = R.drawable.dd_brand_logo)

    Box(modifier = modifier.fillMaxSize().background(gradient).clipToBounds()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = if (colors.isDark) 0.25f else 0.04f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.16f),
                    radius = size.width * 0.65f,
                ),
                center = Offset(size.width * 0.22f, size.height * 0.16f),
                radius = size.width * 0.65f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = if (colors.isDark) 0.18f else 0.03f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.82f, size.height * 0.78f),
                    radius = size.width * 0.75f,
                ),
                center = Offset(size.width * 0.82f, size.height * 0.78f),
                radius = size.width * 0.75f,
            )
        }

        Image(
            painter = logoPainter,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = grayscale,
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.Center)
                .offset(y = (-24).dp)
                .rotate(-12f)
                .alpha(if (colors.isDark) 0.055f else 0.09f),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .rotate(-12f)
                .scale(1.28f)
                .alpha(if (colors.isDark) 0.075f else 0.11f),
            verticalArrangement = Arrangement.spacedBy(52.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            repeat(8) { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(5) { col ->
                        Image(
                            painter = logoPainter,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            colorFilter = grayscale,
                            modifier = Modifier
                                .size(78.dp)
                                .offset(y = if ((row + col) % 2 == 0) 11.dp else 0.dp),
                        )
                    }
                }
            }
        }

        content()
    }
}
