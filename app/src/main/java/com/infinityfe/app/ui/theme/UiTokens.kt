package com.infinityfe.app.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.infinityfe.app.display.ThorDisplayMetrics

/**
 * Shared layout constants and UI tokens across Infinity-FE.
 */
object UiTokens {
    /** Settings item layout constants */
    val SettingsItemVerticalPadding: Dp = 4.dp
    val SettingsItemHorizontalPadding: Dp = 10.dp
    val SettingsItemMinHeight: Dp = 40.dp
    val SettingsItemSpacing: Dp = 5.dp
    val SettingsListHorizontalPadding: Dp = 14.dp
    val SettingsListVerticalPadding: Dp = 6.dp
    val SettingsSectionHeaderTopPadding: Dp = 3.dp
    val SettingsSectionHeaderBottomPadding: Dp = 1.dp

    /** Level 1 Settings Category 2D Grid responsive layout tokens */
    const val SettingsCategoryCardFocusedScale: Float = 1.05f
    val SettingsCategoryCardCornerRadius: Dp = 16.dp

    fun settingsCategoryGridColumns(metrics: ThorDisplayMetrics): Int =
        if (metrics.isCompactDisplay) 2 else 3

    fun settingsCategoryGridHorizontalPadding(metrics: ThorDisplayMetrics): Dp =
        if (metrics.isCompactDisplay) 12.dp else 16.dp

    fun settingsCategoryGridVerticalPadding(metrics: ThorDisplayMetrics): Dp =
        if (metrics.isCompactDisplay) 8.dp else 10.dp

    fun settingsCategoryGridSpacing(metrics: ThorDisplayMetrics): Dp =
        if (metrics.isCompactDisplay) 10.dp else 12.dp

    fun settingsCategoryCardAspectRatio(metrics: ThorDisplayMetrics): Float =
        if (metrics.isCompactDisplay) 1.54f else 1.72f

    fun settingsCategoryCardMinHeight(metrics: ThorDisplayMetrics): Dp =
        if (metrics.isCompactDisplay) 114.dp else 112.dp

    fun settingsCategoryCardMaxHeight(metrics: ThorDisplayMetrics): Dp =
        if (metrics.isCompactDisplay) 138.dp else 142.dp

    fun settingsCategoryLabelFontSize(metrics: ThorDisplayMetrics): TextUnit =
        if (metrics.isCompactDisplay) 12.5.sp else 13.5.sp

    fun settingsCategoryLabelLineHeight(metrics: ThorDisplayMetrics): TextUnit =
        if (metrics.isCompactDisplay) 15.sp else 16.5.sp

    /** Game list compact layout & focus pop-out constants */
    val GameListHorizontalInset: Dp = 16.dp
    val GameListFocusInset: Dp = 4.dp
    val GameListVerticalPadding: Dp = 6.dp
    val GameListItemSpacing: Dp = 5.dp
    val GameListRowHorizontalPadding: Dp = 10.dp
    val GameListRowVerticalPadding: Dp = 5.dp
    val GameListRowCompactVerticalPadding: Dp = 4.dp
    val GameListRowMinHeight: Dp = 52.dp
    val GameListThumbWidth: Dp = 38.dp
    val GameListThumbHeight: Dp = 50.dp
    val GameListThumbCompactWidth: Dp = 32.dp
    val GameListThumbCompactHeight: Dp = 42.dp
    const val GameListFocusedScale: Float = 1.02f

    /** Top header & library sub-header alignment tokens */
    val TopHeaderHorizontalPadding: Dp = 14.dp
    val TopHeaderHorizontalPaddingCompact: Dp = 10.dp
    val TopHeaderHorizontalPaddingUltraCompact: Dp = 6.dp
    val TopHeaderVerticalPadding: Dp = 7.dp
    val TopHeaderVerticalPaddingCompact: Dp = 5.dp
    val TopHeaderSlotSpacing: Dp = 8.dp
    val LibrarySubHeaderVerticalPadding: Dp = 4.dp

    /** Console carousel motion & layout tokens (Local Library & RomM Server) */
    const val CarouselFocusedScale: Float = 1.20f
    const val CarouselFloatAmplitudeDp: Float = 6.0f
    const val CarouselFloatDurationMs: Int = 2700
    const val CarouselTiltAmplitudeDeg: Float = 3.2f
    const val CarouselTiltDurationMs: Int = 3600

    /** Secondary bottom dock layout & slot bounds (fixed bar width across 2–6 slots) */
    const val MIN_DOCK_SLOTS: Int = 2
    const val MAX_DOCK_SLOTS: Int = 6
    const val DEFAULT_DOCK_SLOTS: Int = 5
    val BottomDockMaxWidth: Dp = 444.dp
    val BottomDockHeight: Dp = 68.dp
    val BottomDockHorizontalPadding: Dp = 12.dp
    val BottomDockVerticalPadding: Dp = 8.dp
    val BottomDockIconSize: Dp = 50.dp
    val BottomDockIconSizeCompact: Dp = 48.dp
    val BottomDockInnerIconSize: Dp = 34.dp
    val BottomDockInnerIconSizeCompact: Dp = 32.dp

    /** Touch target accessibility bounds */
    val TouchTargetMinSize: Dp = 48.dp
    val TouchTargetMinSizeCompact: Dp = 44.dp

    /** Responsive display scaling helpers (6.0" Top 16:9 vs 3.92" Bottom 31:27) */
    fun touchTargetSize(metrics: ThorDisplayMetrics): Dp =
        if (metrics.isCompactDisplay) TouchTargetMinSizeCompact else TouchTargetMinSize

    fun carouselVisibleCount(metrics: ThorDisplayMetrics): Float =
        if (metrics.isCompactDisplay) 3.24f else 4.78f

    fun carouselCardWidth(maxWidth: Dp, metrics: ThorDisplayMetrics): Dp {
        val visibleCount = carouselVisibleCount(metrics)
        val inset = if (metrics.isCompactDisplay) 16.dp else 24.dp
        return ((maxWidth - inset) / visibleCount).coerceIn(
            if (metrics.isCompactDisplay) 90.dp else 110.dp,
            if (metrics.isCompactDisplay) 160.dp else 210.dp
        )
    }

    fun carouselCardAspect(metrics: ThorDisplayMetrics): Float = 1.0f

    fun carouselSidePadding(maxWidth: Dp, cardSize: Dp): Dp =
        ((maxWidth - cardSize) / 2f).coerceAtLeast(8.dp)

    fun carouselPageSpacing(cardSize: Dp, metrics: ThorDisplayMetrics): Dp =
        (cardSize * (if (metrics.isCompactDisplay) 0.12f else 0.148f)).coerceIn(
            if (metrics.isCompactDisplay) 8.dp else 11.dp,
            if (metrics.isCompactDisplay) 18.dp else 26.dp
        )

    fun typographyScale(metrics: ThorDisplayMetrics): Float =
        if (metrics.isCompactDisplay) 0.90f else 1.0f

    fun bottomGlyphBarHorizontalPadding(metrics: ThorDisplayMetrics): Dp =
        if (metrics.isCompactDisplay) 10.dp else 20.dp

    fun bottomGlyphBarItemSpacing(metrics: ThorDisplayMetrics): Dp =
        if (metrics.isCompactDisplay) 6.dp else 10.dp

    fun bottomGlyphCapSize(metrics: ThorDisplayMetrics): Dp =
        if (metrics.isCompactDisplay) 12.dp else 14.dp

    /** Ordered primary bottom button glyph groups: left [L1/R1, L2/R2, Select], right [Start, Y, X, B, A] */
    val PrimaryBottomLeftGlyphs: List<String> = listOf(
        "L1/R1",
        "L2/R2",
        "Select"
    )
    val PrimaryBottomRightGlyphs: List<String> = listOf(
        "Start",
        "Y",
        "X",
        "B",
        "A"
    )
    val PrimaryBottomButtonGlyphs: List<String> = PrimaryBottomLeftGlyphs + PrimaryBottomRightGlyphs

    /** RomM Server URL placeholder */
    const val RommUrlPlaceholder: String = "http://192.168.1.100:8080"
}
