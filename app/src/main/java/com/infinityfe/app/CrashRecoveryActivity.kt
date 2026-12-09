package com.infinityfe.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.diagnostics.CrashRecoveryCoordinator
import com.infinityfe.app.diagnostics.CrashSnapshot
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import java.text.DateFormat
import java.util.Date

/**
 * Isolated OLED Console OS Crash Recovery screen running inside `:crash`.
 * Has zero dependency on AppContainer, Room, DataStore, Keystore, or ViewModel so it renders
 * reliably even when primary application initialization fails.
 */
class CrashRecoveryActivity : ComponentActivity() {

    private var cachedSnapshot: CrashSnapshot? = null
    private var statusBanner by mutableStateOf<String?>(null)
    private var showStackTrace by mutableStateOf(false)
    private var showResetConfirm by mutableStateOf(false)

    private val exportReportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        val snap = cachedSnapshot ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        val report = CrashRecoveryCoordinator.buildExportText(this, snap)
        val ok = runCatching {
            contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(report.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
            true
        }.getOrDefault(false)
        statusBanner = if (ok) {
            getString(R.string.crash_recovery_saved_ok)
        } else {
            getString(R.string.crash_recovery_save_failed)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.BLACK),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.BLACK)
        )
        super.onCreate(savedInstanceState)

        cachedSnapshot = CrashRecoveryCoordinator.loadLatestSnapshot(this)
            ?: CrashSnapshot(
                id = "UNKNOWN",
                timestampMs = System.currentTimeMillis(),
                threadName = "main",
                exceptionClass = "StartupInterruption",
                message = "The application closed unexpectedly before startup completed.",
                stackTrace = "",
                appVersionName = BuildConfig.VERSION_NAME,
                appVersionCode = BuildConfig.VERSION_CODE.toLong(),
                buildType = BuildConfig.BUILD_TYPE,
                deviceManufacturer = Build.MANUFACTURER.orEmpty(),
                deviceModel = Build.MODEL.orEmpty(),
                androidRelease = Build.VERSION.RELEASE.orEmpty(),
                apiLevel = Build.VERSION.SDK_INT,
                supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
                processName = packageName
            )

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    showResetConfirm -> showResetConfirm = false
                    showStackTrace -> showStackTrace = false
                    else -> finish()
                }
            }
        })

        setContent {
            val snap = cachedSnapshot!!
            CrashRecoveryTheme {
                CrashRecoveryScreen(
                    snapshot = snap,
                    statusBanner = statusBanner,
                    showStackTrace = showStackTrace,
                    showResetConfirm = showResetConfirm,
                    onToggleStackTrace = { showStackTrace = !showStackTrace },
                    onRelaunch = { relaunchMainApp(resetUiPrefs = false) },
                    onCopyReport = { copyReportToClipboard(snap) },
                    onShareReport = { shareReport(snap) },
                    onExportReport = {
                        exportReportLauncher.launch("infinity-fe-crash-${snap.id.lowercase()}.txt")
                    },
                    onClearCache = { clearCachesSafely() },
                    onRequestResetUiPrefs = { showResetConfirm = true },
                    onDismissResetConfirm = { showResetConfirm = false },
                    onConfirmResetUiPrefs = {
                        showResetConfirm = false
                        relaunchMainApp(resetUiPrefs = true)
                    },
                    onDismissStatus = { statusBanner = null }
                )
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            if (event.keyCode == KeyEvent.KEYCODE_BUTTON_B) {
                when {
                    showResetConfirm -> {
                        showResetConfirm = false
                        return true
                    }
                    showStackTrace -> {
                        showStackTrace = false
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun copyReportToClipboard(snapshot: CrashSnapshot) {
        val text = CrashRecoveryCoordinator.buildExportText(this, snapshot)
        val ok = runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Infinity-FE Crash Report", text))
            cm != null
        }.getOrDefault(false)
        statusBanner = if (ok) {
            getString(R.string.crash_recovery_copied)
        } else {
            getString(R.string.crash_recovery_copy_failed)
        }
    }

    private fun shareReport(snapshot: CrashSnapshot) {
        val text = CrashRecoveryCoordinator.buildExportText(this, snapshot)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Infinity-FE Crash Report (${snapshot.id})")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            startActivity(Intent.createChooser(intent, getString(R.string.crash_recovery_share)))
        }.onFailure {
            statusBanner = getString(R.string.crash_recovery_share_unavailable)
        }
    }

    private fun clearCachesSafely() {
        val freedBytes = CrashRecoveryCoordinator.clearTemporaryCaches(this)
        statusBanner = getString(R.string.crash_recovery_cache_cleared, formatReadableBytes(freedBytes))
    }

    private fun relaunchMainApp(resetUiPrefs: Boolean) {
        if (resetUiPrefs) {
            CrashRecoveryCoordinator.markPendingUiReset(this)
        }
        CrashRecoveryCoordinator.storage(this).clearLatestSnapshot()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        startActivity(intent)
        finish()
    }
}

@Composable
private fun CrashRecoveryTheme(content: @Composable () -> Unit) {
    val displayFont = remember {
        runCatching {
            FontFamily(
                Font(R.font.space_grotesk, FontWeight.Normal),
                Font(R.font.space_grotesk, FontWeight.SemiBold),
                Font(R.font.space_grotesk, FontWeight.Bold)
            )
        }.getOrDefault(FontFamily.SansSerif)
    }
    val bodyFont = remember {
        runCatching {
            FontFamily(
                Font(R.font.plus_jakarta_sans, FontWeight.Normal),
                Font(R.font.plus_jakarta_sans, FontWeight.Medium),
                Font(R.font.plus_jakarta_sans, FontWeight.SemiBold)
            )
        }.getOrDefault(FontFamily.SansSerif)
    }
    val monoFont = remember {
        runCatching {
            FontFamily(
                Font(R.font.jetbrains_mono, FontWeight.Normal),
                Font(R.font.jetbrains_mono, FontWeight.Medium),
                Font(R.font.jetbrains_mono, FontWeight.Bold)
            )
        }.getOrDefault(FontFamily.Monospace)
    }

    val typography = remember(displayFont, bodyFont, monoFont) {
        Typography(
            headlineSmall = TextStyle(
                fontFamily = displayFont,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold
            ),
            titleMedium = TextStyle(
                fontFamily = displayFont,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold
            ),
            bodyMedium = TextStyle(
                fontFamily = bodyFont,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Normal
            ),
            bodySmall = TextStyle(
                fontFamily = bodyFont,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Normal
            ),
            labelLarge = TextStyle(
                fontFamily = displayFont,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold
            ),
            labelSmall = TextStyle(
                fontFamily = monoFont,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }

    val colorScheme = remember {
        darkColorScheme(
            primary = InfinityColors.Danger,
            onPrimary = InfinityColors.TextPrimary,
            secondary = InfinityColors.Warning,
            background = InfinityColors.ObsidianBase,
            onBackground = InfinityColors.TextPrimary,
            surface = InfinityColors.ObsidianContainer,
            onSurface = InfinityColors.TextPrimary,
            surfaceVariant = InfinityColors.ObsidianElevated,
            onSurfaceVariant = InfinityColors.TextSecondary,
            outline = InfinityColors.HairlineBorder,
            error = InfinityColors.Danger,
            onError = InfinityColors.TextPrimary
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        content = content
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrashRecoveryScreen(
    snapshot: CrashSnapshot,
    statusBanner: String?,
    showStackTrace: Boolean,
    showResetConfirm: Boolean,
    onToggleStackTrace: () -> Unit,
    onRelaunch: () -> Unit,
    onCopyReport: () -> Unit,
    onShareReport: () -> Unit,
    onExportReport: () -> Unit,
    onClearCache: () -> Unit,
    onRequestResetUiPrefs: () -> Unit,
    onDismissResetConfirm: () -> Unit,
    onConfirmResetUiPrefs: () -> Unit,
    onDismissStatus: () -> Unit
) {
    val relaunchFocusRequester = remember { FocusRequester() }
    val cancelResetFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        runCatching { relaunchFocusRequester.requestFocus() }
    }
    LaunchedEffect(showResetConfirm) {
        if (showResetConfirm) {
            runCatching { cancelResetFocusRequester.requestFocus() }
        }
    }

    val formattedTime = remember(snapshot.timestampMs) {
        runCatching {
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM)
                .format(Date(snapshot.timestampMs))
        }.getOrDefault(snapshot.timestampMs.toString())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InfinityColors.ObsidianBase)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            InfinityColors.Danger.copy(alpha = 0.22f),
                            InfinityColors.ObsidianContainer.copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.28f, size.height * 0.14f),
                        radius = maxOf(size.width, size.height) * 0.80f
                    )
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp
            val horizontalPad = if (isWide) 24.dp else 16.dp
            val viewportWidthDp = maxWidth.value.toInt()
            val viewportHeightDp = maxHeight.value.toInt()

            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = horizontalPad, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Alert Badge & Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = InfinityColors.Danger.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, InfinityColors.Danger.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = stringResource(R.string.crash_recovery_badge),
                                        tint = InfinityColors.Danger,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.crash_recovery_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.Danger
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = InfinityColors.ObsidianElevated,
                                border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
                            ) {
                                Text(
                                    text = "ID ${snapshot.id} • $formattedTime",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.crash_recovery_heading),
                            style = MaterialTheme.typography.headlineSmall,
                            color = InfinityColors.TextPrimary
                        )

                        Text(
                            text = stringResource(R.string.crash_recovery_subheading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary
                        )

                        AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = InfinityColors.Warning.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, InfinityColors.Warning.copy(alpha = 0.50f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDismissStatus() }
                                    .testTag("crash_status_banner")
                            ) {
                                Text(
                                    text = statusBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InfinityColors.Warning,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }

                        // Exception & Device Telemetry Summary Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InfinityColors.ObsidianContainer,
                            border = BorderStroke(1.dp, InfinityColors.Danger.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("crash_summary_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BugReport,
                                        contentDescription = null,
                                        tint = InfinityColors.Danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = snapshot.exceptionClass.substringAfterLast('.'),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = snapshot.threadName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.Warning
                                    )
                                }

                                Text(
                                    text = snapshot.message.ifBlank { snapshot.exceptionClass },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InfinityColors.TextSecondary
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TelemetryPill("v${snapshot.appVersionName} (${snapshot.buildType})")
                                    TelemetryPill("${snapshot.deviceManufacturer} ${snapshot.deviceModel}".trim())
                                    TelemetryPill("Android ${snapshot.androidRelease} • API ${snapshot.apiLevel}")
                                    TelemetryPill("${viewportWidthDp}×${viewportHeightDp}dp")
                                    if (snapshot.supportedAbis.isNotBlank()) {
                                        TelemetryPill(snapshot.supportedAbis.substringBefore(',').trim())
                                    }
                                }
                            }
                        }

                        // Expandable Redacted Stack Trace Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InfinityColors.ObsidianContainer,
                            border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                CrashFocusButton(
                                    label = if (showStackTrace) {
                                        stringResource(R.string.crash_recovery_hide_trace)
                                    } else {
                                        stringResource(R.string.crash_recovery_show_trace)
                                    },
                                    icon = if (showStackTrace) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    accent = InfinityColors.Warning,
                                    primary = false,
                                    onClick = onToggleStackTrace,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("crash_toggle_trace_button")
                                )

                                AnimatedVisibility(
                                    visible = showStackTrace,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 10.dp)
                                            .fillMaxWidth()
                                            .heightIn(max = 240.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(InfinityColors.OledBlack)
                                            .padding(10.dp)
                                            .verticalScroll(rememberScrollState())
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        Text(
                                            text = snapshot.stackTrace.ifBlank { "(No stack trace captured)" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfinityColors.TextSecondary,
                                            modifier = Modifier.testTag("crash_stack_trace_text")
                                        )
                                    }
                                }
                            }
                        }

                        // Primary Relaunch & Report Sharing Row
                        CrashFocusButton(
                            label = stringResource(R.string.crash_recovery_relaunch),
                            icon = Icons.Rounded.Refresh,
                            accent = InfinityColors.Danger,
                            primary = true,
                            focusRequester = relaunchFocusRequester,
                            onClick = onRelaunch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("crash_relaunch_button")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CrashFocusButton(
                                label = stringResource(R.string.crash_recovery_copy),
                                icon = Icons.Rounded.ContentCopy,
                                accent = InfinityColors.NeonCyan,
                                primary = false,
                                onClick = onCopyReport,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crash_copy_button")
                            )
                            CrashFocusButton(
                                label = stringResource(R.string.crash_recovery_share),
                                icon = Icons.Rounded.Share,
                                accent = InfinityColors.NeonCyan,
                                primary = false,
                                onClick = onShareReport,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crash_share_button")
                            )
                            CrashFocusButton(
                                label = stringResource(R.string.crash_recovery_export),
                                icon = Icons.Rounded.SaveAlt,
                                accent = InfinityColors.NeonCyan,
                                primary = false,
                                onClick = onExportReport,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crash_export_button")
                            )
                        }

                        // Safe Recovery Maintenance Tools
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InfinityColors.ObsidianContainer,
                            border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.crash_recovery_tools_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InfinityColors.TextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.crash_recovery_tools_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CrashFocusButton(
                                        label = stringResource(R.string.crash_recovery_clear_cache),
                                        icon = Icons.Rounded.CleaningServices,
                                        accent = InfinityColors.Warning,
                                        primary = false,
                                        onClick = onClearCache,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("crash_clear_cache_button")
                                    )
                                    CrashFocusButton(
                                        label = stringResource(R.string.crash_recovery_reset_ui),
                                        icon = Icons.Rounded.RestartAlt,
                                        accent = InfinityColors.Danger,
                                        primary = false,
                                        onClick = onRequestResetUiPrefs,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("crash_reset_ui_button")
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Console Controller Prompt Strip
                Surface(
                    color = InfinityColors.ObsidianContainer.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PromptChip("D-Pad", "Navigate")
                        PromptChip("A", "Select")
                        PromptChip("B", if (showStackTrace || showResetConfirm) "Close" else "Exit")
                    }
                }
            }
        }

        // Confirmation Overlay for Display/UI Reset
        AnimatedVisibility(
            visible = showResetConfirm,
            enter = ConsoleMotion.backdropEnterTransition(),
            exit = ConsoleMotion.backdropExitTransition()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .clickable(onClick = onDismissResetConfirm)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = InfinityColors.ObsidianElevated,
                    border = BorderStroke(1.5.dp, InfinityColors.Warning.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .clickable(enabled = false) {}
                        .testTag("crash_reset_confirm_dialog")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.crash_recovery_reset_confirm_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = InfinityColors.TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.crash_recovery_reset_confirm_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CrashFocusButton(
                                label = stringResource(R.string.crash_recovery_cancel),
                                icon = null,
                                accent = InfinityColors.NeonCyan,
                                primary = false,
                                focusRequester = cancelResetFocusRequester,
                                onClick = onDismissResetConfirm,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crash_reset_cancel_button")
                            )
                            CrashFocusButton(
                                label = stringResource(R.string.crash_recovery_confirm_reset),
                                icon = Icons.Rounded.RestartAlt,
                                accent = InfinityColors.Danger,
                                primary = true,
                                onClick = onConfirmResetUiPrefs,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crash_reset_confirm_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = InfinityColors.ObsidianElevated,
        border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = InfinityColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PromptChip(glyph: String, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = InfinityColors.ObsidianElevated,
            border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
        ) {
            Text(
                text = glyph,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = InfinityColors.TextSecondary
        )
    }
}

@Composable
private fun CrashFocusButton(
    label: String,
    icon: ImageVector?,
    accent: Color,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() }
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1.0f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "crashButtonScale"
    )
    val containerColor = when {
        primary && isFocused -> accent
        primary -> accent.copy(alpha = 0.86f)
        isFocused -> InfinityColors.ObsidianElevated
        else -> InfinityColors.SurfaceCard
    }
    val contentColor = if (primary) InfinityColors.OledBlack else InfinityColors.TextPrimary
    val borderColor = if (isFocused) {
        InfinityColors.TextPrimary
    } else if (primary) {
        accent
    } else {
        InfinityColors.HairlineBorder
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .onKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                if (native.action == KeyEvent.ACTION_DOWN &&
                    native.repeatCount == 0 &&
                    native.keyCode == KeyEvent.KEYCODE_BUTTON_A
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (primary) contentColor else accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatReadableBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(java.util.Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(java.util.Locale.US, "%.1f MB", mb)
}
