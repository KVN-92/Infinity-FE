package com.infinityfe.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.emulator.LaunchUriMode
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomEmulatorDialog(
    initial: CustomEmulatorEntity? = null,
    onDismiss: () -> Unit,
    onSave: (CustomEmulatorEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var packageName by remember { mutableStateOf(initial?.packageName ?: "") }
    var activityName by remember { mutableStateOf(initial?.activityName ?: "") }
    var action by remember { mutableStateOf(initial?.action ?: "android.intent.action.VIEW") }
    var uriMode by remember {
        mutableStateOf(
            runCatching { LaunchUriMode.valueOf(initial?.uriMode ?: "CONTENT_URI_DATA") }
                .getOrDefault(LaunchUriMode.CONTENT_URI_DATA)
        )
    }
    var pathExtraKey by remember { mutableStateOf(initial?.pathExtraKey ?: "") }
    var corePath by remember { mutableStateOf(initial?.corePath ?: "") }
    var platformsCsv by remember { mutableStateOf(initial?.supportedPlatformIdsCsv ?: "") }
    var usesDualScreen by remember { mutableStateOf(initial?.usesDualScreen ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Custom Emulator" else "Edit Custom Emulator") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    label = { Text("Android Package Name") },
                    placeholder = { Text("e.g. dev.eden.eden_emulator") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = activityName,
                    onValueChange = { activityName = it },
                    label = { Text("Activity Class (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = action,
                    onValueChange = { action = it },
                    label = { Text("Intent Action") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("URI / Path Mode", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LaunchUriMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uriMode == mode,
                            onClick = { uriMode = mode },
                            label = { Text(mode.name) }
                        )
                    }
                }

                if (uriMode == LaunchUriMode.POSIX_PATH_EXTRA || uriMode == LaunchUriMode.URI_STRING_EXTRA) {
                    OutlinedTextField(
                        value = pathExtraKey,
                        onValueChange = { pathExtraKey = it },
                        label = { Text("Extra Key Name (e.g. AutoStartFile)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (uriMode == LaunchUriMode.RETROARCH_CORE) {
                    OutlinedTextField(
                        value = corePath,
                        onValueChange = { corePath = it },
                        label = { Text("Libretro Core .so Path") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = platformsCsv,
                    onValueChange = { platformsCsv = it },
                    label = { Text("Platform IDs CSV (blank = all)") },
                    placeholder = { Text("e.g. ps2,gc,wii") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Emulator uses both screens", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = usesDualScreen, onCheckedChange = { usesDualScreen = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = CustomEmulatorEntity(
                        id = initial?.id ?: "custom_${UUID.randomUUID().toString().take(8)}",
                        name = name.trim(),
                        packageName = packageName.trim(),
                        activityName = activityName.trim(),
                        action = action.trim().ifEmpty { "android.intent.action.VIEW" },
                        uriMode = uriMode.name,
                        pathExtraKey = pathExtraKey.trim().takeIf { it.isNotEmpty() },
                        corePath = corePath.trim().takeIf { it.isNotEmpty() },
                        supportedPlatformIdsCsv = platformsCsv.trim(),
                        usesDualScreen = usesDualScreen
                    )
                    onSave(entity)
                },
                enabled = name.isNotBlank() && packageName.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
