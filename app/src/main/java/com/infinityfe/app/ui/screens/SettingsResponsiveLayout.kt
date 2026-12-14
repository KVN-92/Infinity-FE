package com.infinityfe.app.ui.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infinityfe.app.ui.theme.UiTokens

/**
 * True while the user pressed Confirm ([A]) on a slider or stepper in a 2-column Settings menu
 * to lock D-pad Left/Right onto adjusting that control's value.
 */
val LocalSettingsAdjustingControl = compositionLocalOf { false }

/**
 * True when the enclosing Settings sub-page is rendering in 2-column widescreen layout.
 */
val LocalSettingsTwoColumnMode = compositionLocalOf { false }

internal data class SettingsLayoutParentData(
    val fullWidth: Boolean = false,
    val isFocusableTile: Boolean = false,
    val focusableSlots: Int = 0
)

private class SettingsParentDataModifier(
    private val overrideIfPresent: Boolean,
    private val data: SettingsLayoutParentData
) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any {
        val existing = parentData as? SettingsLayoutParentData
        return if (!overrideIfPresent && existing != null) existing else data
    }
}

/**
 * Marks a Settings child (header, info banner, preview card, or custom multi-column Row)
 * to span the full available width. Set [focusableSlots] to the number of focusable
 * items contained inside it (e.g., 0 for headers/banners, 1 for a wide connect bar,
 * 2 for a side-by-side 2-card Row).
 */
fun Modifier.settingsFullWidthSpan(focusableSlots: Int = 0): Modifier =
    this.then(
        SettingsParentDataModifier(
            overrideIfPresent = true,
            data = SettingsLayoutParentData(
                fullWidth = true,
                isFocusableTile = false,
                focusableSlots = focusableSlots.coerceAtLeast(0)
            )
        )
    )

/**
 * Fallback tag applied at the root of [com.infinityfe.app.ui.components.ConsoleFocusRowShell]
 * and [com.infinityfe.app.ui.components.ControllerTextFieldRow] so every standard Settings row
 * (Action, Toggle, Stepper, Slider, TextField, Permission) automatically participates in
 * 2-column pairing unless explicitly marked [settingsFullWidthSpan].
 */
fun Modifier.settingsFocusableTileFallback(): Modifier =
    this.then(
        SettingsParentDataModifier(
            overrideIfPresent = false,
            data = SettingsLayoutParentData(
                fullWidth = false,
                isFocusableTile = true,
                focusableSlots = 1
            )
        )
    )

private data class MeasuredRow(
    val left: Placeable,
    val right: Placeable?,
    val height: Int
)

/**
 * Responsive Settings container that auto-pairs consecutive focusable setting cards
 * side-by-side in 2 full-width columns on landscape displays (`>= 600.dp`) and collapses
 * cleanly to 1 column on narrow displays, reporting exact `(row, col)` focus coordinates
 * to [onGridPositionsChanged] for seamless 2D D-pad navigation.
 */
@Composable
internal fun SettingsResponsiveTwoColumnContainer(
    paneKey: Any,
    isActivePane: Boolean,
    onGridPositionsChanged: (Map<Int, Pair<Int, Int>>?) -> Unit,
    modifier: Modifier = Modifier,
    singleColumn: Boolean = true,
    twoColumnBreakpoint: Dp = 600.dp,
    horizontalSpacing: Dp = 10.dp,
    verticalSpacing: Dp = UiTokens.SettingsItemSpacing,
    content: @Composable () -> Unit
) {
    val gridReportState = remember(paneKey) {
        object {
            var measuredValue: Map<Int, Pair<Int, Int>>? = null
        }
    }
    var reportedGridPositions by remember(paneKey) {
        mutableStateOf<Map<Int, Pair<Int, Int>>?>(null)
    }
    val latestOnGridPositionsChanged by rememberUpdatedState(onGridPositionsChanged)

    LaunchedEffect(paneKey, isActivePane, reportedGridPositions) {
        if (isActivePane) {
            latestOnGridPositionsChanged(reportedGridPositions)
        }
    }

    DisposableEffect(paneKey, isActivePane) {
        onDispose {
            if (isActivePane) {
                latestOnGridPositionsChanged(null)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isTwoColumn = !singleColumn && maxWidth >= twoColumnBreakpoint
        val columns = if (isTwoColumn) 2 else 1

        CompositionLocalProvider(LocalSettingsTwoColumnMode provides isTwoColumn) {
            Layout(
                content = content,
                modifier = Modifier
                    .fillMaxWidth()
                    .onPlaced {
                        val measured = gridReportState.measuredValue
                        if (reportedGridPositions != measured) {
                            reportedGridPositions = measured
                        }
                    }
            ) { measurables, constraints ->
                val maxW = constraints.maxWidth
                val hGapPx = horizontalSpacing.roundToPx()
                val vGapPx = verticalSpacing.roundToPx()
                val halfW = ((maxW - hGapPx) / 2).coerceAtLeast(1)

                val fullWidthConstraints = Constraints(
                    minWidth = maxW,
                    maxWidth = maxW,
                    minHeight = 0,
                    maxHeight = Constraints.Infinity
                )
                val halfWidthConstraints = Constraints(
                    minWidth = halfW,
                    maxWidth = halfW,
                    minHeight = 0,
                    maxHeight = Constraints.Infinity
                )

                val rows = ArrayList<MeasuredRow>(measurables.size)
                val gridPositions = LinkedHashMap<Int, Pair<Int, Int>>()
                var focusIdx = 0
                var gridRow = 0
                var i = 0

                while (i < measurables.size) {
                    val m = measurables[i]
                    val pd = m.parentData as? SettingsLayoutParentData
                    val isPairable = columns == 2 && pd != null && pd.isFocusableTile && !pd.fullWidth

                    if (isPairable) {
                        val nextM = measurables.getOrNull(i + 1)
                        val nextPd = nextM?.parentData as? SettingsLayoutParentData
                        val nextPairable = nextM != null && nextPd != null && nextPd.isFocusableTile && !nextPd.fullWidth

                        if (nextPairable) {
                            val pLeft = m.measure(halfWidthConstraints)
                            val pRight = nextM.measure(halfWidthConstraints)
                            val rowH = maxOf(pLeft.height, pRight.height)
                            rows.add(MeasuredRow(left = pLeft, right = pRight, height = rowH))
                            gridPositions[focusIdx] = Pair(gridRow, 0)
                            gridPositions[focusIdx + 1] = Pair(gridRow, 1)
                            focusIdx += 2
                            gridRow += 1
                            i += 2
                        } else {
                            // Unpaired single tile at the end of a section spans full width cleanly
                            val pFull = m.measure(fullWidthConstraints)
                            rows.add(MeasuredRow(left = pFull, right = null, height = pFull.height))
                            gridPositions[focusIdx] = Pair(gridRow, 0)
                            focusIdx += 1
                            gridRow += 1
                            i += 1
                        }
                    } else {
                        val pFull = m.measure(fullWidthConstraints)
                        rows.add(MeasuredRow(left = pFull, right = null, height = pFull.height))
                        val slots = pd?.focusableSlots ?: 0
                        if (slots > 0) {
                            for (c in 0 until slots) {
                                gridPositions[focusIdx + c] = Pair(gridRow, c)
                            }
                            focusIdx += slots
                            gridRow += 1
                        }
                        i += 1
                    }
                }

                gridReportState.measuredValue = if (isTwoColumn && gridPositions.isNotEmpty()) {
                    gridPositions
                } else {
                    null
                }

                val totalHeight = if (rows.isEmpty()) {
                    0
                } else {
                    rows.sumOf { it.height } + vGapPx * (rows.size - 1)
                }

                layout(maxW, totalHeight) {
                    var y = 0
                    rows.forEach { row ->
                        val leftY = y + (row.height - row.left.height) / 2
                        row.left.placeRelative(0, leftY)
                        if (row.right != null) {
                            val rightY = y + (row.height - row.right.height) / 2
                            row.right.placeRelative(halfW + hGapPx, rightY)
                        }
                        y += row.height + vGapPx
                    }
                }
            }
        }
    }
}
