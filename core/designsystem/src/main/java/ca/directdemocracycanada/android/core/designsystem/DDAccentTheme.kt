package ca.directdemocracycanada.android.core.designsystem

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

enum class DDAppThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(raw: String?): DDAppThemeMode =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

/**
 * Port of iOS ProfileAvatarStyle (ProfileAvatarStyle.swift) & AccentPalette (AccentTheme.swift).
 * Unlockable civic avatar looks that also tint the app-wide brand accent with WCAG contrast.
 */
enum class DDProfileAvatarStyle(
    val storageKey: String,
    val displayName: String,
    val unlockHint: String,
    val lightBase: Color,
    val lightDeep: Color,
    val lightDarkest: Color,
    val darkBase: Color,
    val darkDeep: Color,
    val darkDarkest: Color,
) {
    CLASSIC(
        storageKey = "classic",
        displayName = "Classic",
        unlockHint = "Finish riding + age, work & you",
        lightBase = Color(0xFF635BFF),
        lightDeep = Color(0xFF4F46E5),
        lightDarkest = Color(0xFF4338CA),
        darkBase = Color(0xFF7B75FF),
        darkDeep = Color(0xFFA5B4FC),
        darkDarkest = Color(0xFFC4B5FD),
    ),
    PURPLE_GLOW(
        storageKey = "purpleGlow",
        displayName = "Purple glow",
        unlockHint = "Cast 5 bill votes",
        lightBase = Color(0xFF4F46E5),
        lightDeep = Color(0xFF4338CA),
        lightDarkest = Color(0xFF3730A3),
        darkBase = Color(0xFFA5B4FC),
        darkDeep = Color(0xFFC4B5FD),
        darkDarkest = Color(0xFFDDD6FE),
    ),
    MAPLE(
        storageKey = "maple",
        displayName = "Maple",
        unlockHint = "Cast 15 bill votes",
        lightBase = Color(0xFFDC2626),
        lightDeep = Color(0xFFB91C1C),
        lightDarkest = Color(0xFF991B1B),
        darkBase = Color(0xFFF87171),
        darkDeep = Color(0xFFFCA5A5),
        darkDarkest = Color(0xFFFECACA),
    ),
    GOLD(
        storageKey = "gold",
        displayName = "Gold",
        unlockHint = "Reach a 7-day streak or 50 credits",
        lightBase = Color(0xFFB8860B),
        lightDeep = Color(0xFF8B6914),
        lightDarkest = Color(0xFF6E5310),
        darkBase = Color(0xFFD4AF37),
        darkDeep = Color(0xFFB8963C),
        darkDarkest = Color(0xFF9C7A2E),
    ),
    MIDNIGHT(
        storageKey = "midnight",
        displayName = "Midnight",
        unlockHint = "Add interests + verify phone",
        lightBase = Color(0xFF1E293B),
        lightDeep = Color(0xFF0F172A),
        lightDarkest = Color(0xFF020617),
        darkBase = Color(0xFF93C5FD),
        darkDeep = Color(0xFF7DD3FC),
        darkDarkest = Color(0xFFE0F2FE),
    );

    fun base(isDark: Boolean): Color = if (isDark) darkBase else lightBase
    fun deep(isDark: Boolean): Color = if (isDark) darkDeep else lightDeep
    fun darkest(isDark: Boolean): Color = if (isDark) darkDarkest else lightDarkest

    fun onInk(isDark: Boolean): Color = DDAccentContrast.onInk(base(isDark))

    companion object {
        fun fromKey(raw: String?): DDProfileAvatarStyle =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: CLASSIC

        fun isUnlocked(
            style: DDProfileAvatarStyle,
            profileAvatarUnlocked: Boolean,
            hasInterests: Boolean,
            phoneVerified: Boolean,
            votesCast: Int,
            streakDays: Int,
            civicCredits: Int,
        ): Boolean = when (style) {
            CLASSIC -> profileAvatarUnlocked
            PURPLE_GLOW -> votesCast >= 5
            MAPLE -> votesCast >= 15
            GOLD -> streakDays >= 7 || civicCredits >= 50
            MIDNIGHT -> hasInterests && phoneVerified
        }
    }
}

object DDAccentContrast {
    private fun channel(value: Double): Double =
        if (value <= 0.03928) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)

    fun relativeLuminance(color: Color): Double =
        0.2126 * channel(color.red.toDouble()) +
            0.7152 * channel(color.green.toDouble()) +
            0.0722 * channel(color.blue.toDouble())

    /** White on dark fills, navy (#0F172A) on bright fills (gold / moonlight Midnight). */
    fun onInk(fill: Color): Color =
        if (relativeLuminance(fill) > 0.32) Color(0xFF0F172A) else Color.White
}
