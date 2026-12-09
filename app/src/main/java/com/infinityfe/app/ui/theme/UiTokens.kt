package com.infinityfe.app.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
