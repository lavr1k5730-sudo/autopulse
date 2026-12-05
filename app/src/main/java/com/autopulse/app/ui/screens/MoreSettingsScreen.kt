package com.autopulse.app.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autopulse.app.R
import com.autopulse.app.core.model.AppLanguage
import com.autopulse.app.core.model.ThemeMode
import com.autopulse.app.ui.AutoPulseViewModel
import com.autopulse.app.ui.Fmt
import com.autopulse.app.ui.components.ActionCard
import com.autopulse.app.ui.components.PeriodSegmentedRow
import com.autopulse.app.ui.components.PulseCard
import com.autopulse.app.ui.components.ScreenTitle
import com.autopulse.app.ui.components.SectionHeader
import com.autopulse.app.ui.theme.PulseTheme

@Composable
fun MoreSettingsScreen(
    vm: AutoPulseViewModel,
    onOpenGarage: () -> Unit,
    onOpenCalculator: () -> Unit,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val vehicles by vm.vehicles.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val c = PulseTheme.colors

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) vm.exportFullBackup(uri) }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> pendingRestoreUri = uri }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) vm.exportCsv(uri) }

    val importPradoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) vm.importPradoFuelJson(uri) }

    val importLegacyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) vm.importLegacyDb3(uri) }

    val autoBackupTreeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) vm.setAutoBackupFolder(uri) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> vm.setNotificationsEnabled(granted) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.more_title))

        if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

        ActionCard(
            icon = Icons.Outlined.DirectionsCar,
            title = stringResource(R.string.garage_title),
            subtitle = "${vehicles.size} ${if (vehicles.size == 1) "vehicle" else "vehicles"}",
            onClick = onOpenGarage,
        )

        ActionCard(
            icon = Icons.Outlined.Calculate,
            title = stringResource(R.string.calculator_title),
            subtitle = stringResource(R.string.with_tco_title),
            onClick = onOpenCalculator,
        )

        // Theme & Language
        PulseCard {
            SectionHeader(stringResource(R.string.appearance_title))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.themeMode == ThemeMode.SYSTEM,
                    onClick = { vm.setThemeMode(ThemeMode.SYSTEM) },
                    label = { Text(stringResource(R.string.theme_system)) },
                )
                FilterChip(
                    selected = settings.themeMode == ThemeMode.DARK,
                    onClick = { vm.setThemeMode(ThemeMode.DARK) },
                    label = { Text(stringResource(R.string.theme_dark)) },
                )
                FilterChip(
                    selected = settings.themeMode == ThemeMode.LIGHT,
                    onClick = { vm.setThemeMode(ThemeMode.LIGHT) },
                    label = { Text(stringResource(R.string.theme_light)) },
                )
            }
            Spacer(Modifier.height(12.dp))
            SectionHeader(stringResource(R.string.language_title))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.language == AppLanguage.SYSTEM,
                    onClick = { vm.setLanguage(AppLanguage.SYSTEM) },
                    label = { Text(stringResource(R.string.lang_system)) },
                )
                FilterChip(
                    selected = settings.language == AppLanguage.UK,
                    onClick = { vm.setLanguage(AppLanguage.UK) },
                    label = { Text(stringResource(R.string.lang_uk)) },
                )
                FilterChip(
                    selected = settings.language == AppLanguage.EN,
                    onClick = { vm.setLanguage(AppLanguage.EN) },
                    label = { Text(stringResource(R.string.lang_en)) },
                )
            }
        }

        // Default period & Notifications
        PulseCard {
            PeriodSegmentedRow(selected = settings.defaultPeriod, onSelect = vm::setDefaultPeriod)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.notifications_title), fontWeight = FontWeight.Medium, color = c.textPrimary)
                    Text(stringResource(R.string.notifications_subtitle), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = settings.reminderNotificationsEnabled,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            vm.setNotificationsEnabled(enable)
                        }
                    },
                )
            }
        }

        // Backup & Auto-Backup
        SectionHeader(stringResource(R.string.backup_section_title))

        PulseCard {
            Text(
                text = if (settings.lastBackupAt > 0) {
                    stringResource(R.string.last_backup_label, Fmt.dateTime(settings.lastBackupAt))
                } else {
                    stringResource(R.string.no_backup_yet)
                },
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.auto_backup_title), fontWeight = FontWeight.Medium, color = c.textPrimary)
                    Text(stringResource(R.string.auto_backup_subtitle), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = settings.autoBackupEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) autoBackupTreeLauncher.launch(null) else vm.disableAutoBackup()
                    },
                )
            }
        }

        ActionCard(
            icon = Icons.Outlined.FolderOpen,
            title = stringResource(R.string.select_backup_folder),
            subtitle = settings.autoBackupTreeUri ?: "Google Drive / Documents",
            enabled = !busy,
        ) { autoBackupTreeLauncher.launch(null) }

        ActionCard(
            icon = Icons.Outlined.CloudUpload,
            title = stringResource(R.string.save_json_backup),
            subtitle = stringResource(R.string.save_json_subtitle),
            enabled = !busy,
        ) { exportBackupLauncher.launch(vm.backupFileName()) }

        ActionCard(
            icon = Icons.Outlined.Restore,
            title = stringResource(R.string.restore_json_backup),
            subtitle = stringResource(R.string.restore_json_subtitle),
            enabled = !busy,
        ) { restoreBackupLauncher.launch(arrayOf("*/*")) }

        ActionCard(
            icon = Icons.Outlined.TableChart,
            title = stringResource(R.string.export_csv_title),
            subtitle = stringResource(R.string.export_csv_subtitle),
            enabled = !busy && vehicles.isNotEmpty(),
        ) { exportCsvLauncher.launch(vm.csvFileName()) }

        // Importers
        SectionHeader(stringResource(R.string.import_section_title))

        ActionCard(
            icon = Icons.Outlined.FileDownload,
            title = stringResource(R.string.import_prado_title),
            subtitle = stringResource(R.string.import_prado_subtitle),
            tint = c.lpg,
            enabled = !busy,
        ) { importPradoLauncher.launch(arrayOf("*/*")) }

        ActionCard(
            icon = Icons.Outlined.FileDownload,
            title = stringResource(R.string.import_legacy_title),
            subtitle = stringResource(R.string.import_legacy_subtitle),
            tint = c.petrol,
            enabled = !busy,
        ) { importLegacyLauncher.launch(arrayOf("*/*")) }

        Text(
            text = stringResource(R.string.privacy_footer),
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
        )
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text(stringResource(R.string.restore_confirm_title)) },
            text = { Text(stringResource(R.string.restore_confirm_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.restoreFullBackup(uri)
                    pendingRestoreUri = null
                }) { Text(stringResource(R.string.ok), color = c.danger) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
