package id.thuhri.tido.ui.theme

import androidx.compose.ui.text.font.FontFamily

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object TidoColors {
    val BgBase = Color(0xFF0D0F14)
    val BgDeep = Color(0xFF080B14)
    val GlassTop = Color(0x18FFFFFF)
    val GlassBottom = Color(0x610F1724)
    val CardLite = Color(0xE6141926)
    val MiniGlassBg = Color(0xEC0E121C)
    val SheetTop = Color(0xF50E121C)
    val SheetBottom = Color(0xFA0A0E18)
    val Scrim = Color(0xC7050810)
    val BorderGlass = Color(0x24FFFFFF)
    val BorderSoft = Color(0x1FFFFFFF)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xCCF1F5F9)
    val TextMuted = Color(0xCCCBD5E1)
    val TextDim = Color(0x85FFFFFF)
    val AccentDefault = Color(0xFF2563EB)
    val Danger = Color(0xFFEF4444)
}

object TidoDeviceTier {
    @Volatile
    private var cachedLowSpec: Boolean? = null

    fun isLowSpec(context: Context): Boolean {
        cachedLowSpec?.let { return it }
        val low = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am?.isLowRamDevice == true) return@runCatching true
            val cores = Runtime.getRuntime().availableProcessors()
            if (cores in 1..4) return@runCatching true
            val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Build.SOC_MODEL.orEmpty().lowercase()
            } else ""
            val hw = (Build.HARDWARE.orEmpty() + " " + Build.BOARD.orEmpty()).lowercase()
            val probe = "$soc $hw"
            Regex("mt676[2589]|mt675|mt673|helio\\s*g[238]\\d|g88|g85|g80|unisoc|t606|t612|sdm4|sm4").containsMatchIn(probe)
        }.getOrDefault(false)
        cachedLowSpec = low
        return low
    }
}

/**
 * Faux glass ringan tanpa live blur / RenderEffect.
 * Mengandalkan pre-blurred ambient di belakang layar sehingga tetap terasa seperti kaca
 * dengan beban GPU Mali-G52 minimal.
 */
fun Modifier.fauxGlassCard(
    shape: Shape = RoundedCornerShape(15.dp),
    solidLite: Boolean = false
): Modifier = this
    .clip(shape)
    .then(
        if (solidLite) {
            Modifier.background(TidoColors.CardLite, shape)
        } else {
            Modifier.background(
                brush = Brush.verticalGradient(listOf(TidoColors.GlassTop, TidoColors.GlassBottom)),
                shape = shape
            )
        }
    )
    .border(width = 1.dp, color = TidoColors.BorderGlass, shape = shape)

private val TidoDarkScheme = darkColorScheme(
    primary = TidoColors.AccentDefault,
    background = TidoColors.BgBase,
    surface = TidoColors.BgDeep,
    onPrimary = Color.White,
    onBackground = TidoColors.TextPrimary,
    onSurface = TidoColors.TextPrimary,
    onSurfaceVariant = TidoColors.TextMuted
)

private fun Typography.withFontFamily(family: FontFamily): Typography = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family)
)

private val TidoTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.25).sp,
        color = TidoColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.2).sp,
        color = TidoColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        color = TidoColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        color = TidoColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Normal,
        color = TidoColors.TextMuted
    )
).withFontFamily(FontFamily.SansSerif)

@Composable
fun TidoTheme(
    accent: Color = TidoColors.AccentDefault,
    content: @Composable () -> Unit
) {
    val scheme = TidoDarkScheme.copy(primary = accent)
    MaterialTheme(
        colorScheme = scheme,
        typography = TidoTypography,
        content = content
    )
}
