// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import android.app.role.RoleManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.jeancyrilp.gesturesearch.recognition.formatModelSize
import fr.jeancyrilp.gesturesearch.recognition.offlineModelSizeBytes
import fr.jeancyrilp.gesturesearch.search.AliasEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class BackupAction { Export, Import }

private data class LanguageOption(val tag: String, val label: String)

// Langues et libellés viennent de WRITING_LANGUAGE_OPTIONS (SettingsStore).
private val LANGUAGE_OPTIONS = WRITING_LANGUAGE_OPTIONS.map { (tag, label) ->
    LanguageOption(tag, label)
}

private fun encodeBackupParts(parts: Set<BackupPart>): String =
    parts.joinToString(",") { it.name }

private fun parseBackupParts(value: String): Set<BackupPart> =
    value.split(',').mapNotNull { name ->
        BackupPart.entries.firstOrNull { it.name == name }
    }.toSet()

private val APP_LANGUAGE_OPTIONS = listOf(
    LanguageOption("", ""),
    LanguageOption(SettingsStore.APP_LANGUAGE_FRENCH, "Français"),
    LanguageOption(SettingsStore.APP_LANGUAGE_ENGLISH, "English"),
)

@Composable
fun SettingsDialog(
    settings: SettingsSnapshot,
    onSettingsChange: (SettingsSnapshot) -> Unit,
    onClearUsage: () -> Unit,
    aliases: List<AliasEntry>,
    onSetAlias: (String, String?) -> Unit,
    exclusions: List<Pair<String, String>>,
    onRestoreExclusion: (String) -> Unit,
    backupProvider: () -> AppBackup,
    onRestoreBackup: (AppBackup) -> Unit,
    modelEpoch: Int,
    modelReady: Boolean,
    modelPreparing: Boolean,
    onDownloadModel: () -> Unit,
    onDeleteModel: () -> Unit,
    onShowChangelog: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var languageMenu by remember { mutableStateOf(false) }
    var appLanguageMenu by remember { mutableStateOf(false) }
    var aliasListOpen by remember { mutableStateOf(false) }
    var editingAlias by remember { mutableStateOf<AliasEntry?>(null) }
    var exclusionsOpen by remember { mutableStateOf(false) }
    var backupChoice by remember { mutableStateOf<BackupAction?>(null) }
    var backupSettings by remember { mutableStateOf(true) }
    var backupAliases by remember { mutableStateOf(true) }
    var backupUsage by remember { mutableStateOf(true) }
    var backupLearning by remember { mutableStateOf(true) }
    var backupExclusions by remember { mutableStateOf(true) }
    var pendingExportParts by rememberSaveable { mutableStateOf("") }
    var pendingRestoreParts by rememberSaveable { mutableStateOf("") }
    var confirmClearUsage by remember { mutableStateOf(false) }
    fun currentBackupParts(): Set<BackupPart> = buildSet {
        if (backupSettings) add(BackupPart.Settings)
        if (backupAliases) add(BackupPart.Aliases)
        if (backupUsage) add(BackupPart.Usage)
        if (backupLearning) add(BackupPart.Learning)
        if (backupExclusions) add(BackupPart.Exclusions)
    }
    fun resetBackupChoices() {
        backupSettings = true
        backupAliases = true
        backupUsage = true
        backupLearning = true
        backupExclusions = true
    }
    val systemLanguageLabel = stringResource(R.string.language_system)
    fun languageLabel(option: LanguageOption) =
        if (option.tag.isEmpty()) systemLanguageLabel else option.label
    val systemAppLanguageLabel = stringResource(R.string.app_language_system)
    fun appLanguageLabel(option: LanguageOption) =
        if (option.tag.isEmpty()) systemAppLanguageLabel else option.label

    val roleManager = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(RoleManager::class.java)
        } else {
            null
        }
    }
    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }
    val canRequestAssistant = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
        roleManager != null &&
        roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT) &&
        !roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val parts = parseBackupParts(pendingExportParts)
        pendingExportParts = ""
        if (uri == null) return@rememberLauncherForActivityResult
        if (parts.isEmpty()) {
            Toast.makeText(context, R.string.settings_export_failed, Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(encodeBackup(backupProvider(), parts).toByteArray())
                    } ?: error("flux nul")
                }.isSuccess
            }
            Toast.makeText(
                context,
                if (ok) R.string.settings_exported else R.string.settings_export_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val chosen = parseBackupParts(pendingRestoreParts)
        pendingRestoreParts = ""
        if (uri == null) return@rememberLauncherForActivityResult
        if (chosen.isEmpty()) {
            Toast.makeText(context, R.string.settings_import_failed, Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val backup = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                        readBackupText(reader)?.let { decodeBackup(it) }
                    }
                }.getOrNull()
            }
            if (backup == null) {
                Toast.makeText(context, R.string.settings_import_failed, Toast.LENGTH_SHORT).show()
            } else {
                val partsToApply = backup.parts intersect chosen
                if (partsToApply.isEmpty()) {
                    Toast.makeText(context, R.string.settings_restore_nothing, Toast.LENGTH_SHORT).show()
                } else {
                    onRestoreBackup(backup.copy(parts = partsToApply))
                    Toast.makeText(context, R.string.settings_imported, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val modelSize by produceState<Long?>(initialValue = null, key1 = modelEpoch) {
        value = withContext(Dispatchers.IO) { offlineModelSizeBytes(context) }
    }
    val effectiveModelTag = remember(settings.languageTag, settings.appLanguageTag) {
        effectiveModelLanguageTag(settings)
    }
    val effectiveModelLabel = LANGUAGE_OPTIONS.firstOrNull { it.tag == effectiveModelTag }?.label
        ?: effectiveModelTag
    val scrollState = rememberScrollState()
    var viewportHeightPx by remember { mutableStateOf(0) }
    var pauseDraft by remember(settings.pauseMs) { mutableStateOf(settings.pauseMs.toFloat()) }
    var strokeDraft by remember(settings.strokeWidthDp) { mutableStateOf(settings.strokeWidthDp) }

    if (confirmClearUsage) {
        LocalizedAlertDialog(
            onDismissRequest = { confirmClearUsage = false },
            title = { Text(stringResource(R.string.clear_usage_confirm_title)) },
            text = { Text(stringResource(R.string.clear_usage_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearUsage = false
                    onClearUsage()
                    Toast.makeText(context, R.string.usage_cleared, Toast.LENGTH_SHORT).show()
                }) {
                    Text(stringResource(R.string.clear_usage_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearUsage = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
        )
        return
    }

    val aliasToEdit = editingAlias
    if (aliasToEdit != null) {
        AliasEditDialog(
            title = stringResource(R.string.alias_edit_title, aliasToEdit.label),
            initial = aliasToEdit.alias,
            onSave = { alias ->
                onSetAlias(aliasToEdit.id, alias)
                editingAlias = null
            },
            onDismiss = { editingAlias = null },
        )
        return
    }
    if (aliasListOpen) {
        AliasListDialog(
            aliases = aliases,
            onEdit = { editingAlias = it },
            onDelete = { entry -> onSetAlias(entry.id, null) },
            onDismiss = { aliasListOpen = false },
        )
        return
    }
    if (exclusionsOpen) {
        ExclusionsDialog(
            exclusions = exclusions,
            onRestore = onRestoreExclusion,
            onDismiss = { exclusionsOpen = false },
        )
        return
    }
    val action = backupChoice
    if (action != null) {
        val selected = currentBackupParts()
        LocalizedAlertDialog(
            onDismissRequest = { backupChoice = null },
            title = {
                Text(
                    stringResource(
                        if (action == BackupAction.Export) R.string.backup_choose_export_title
                        else R.string.backup_choose_import_title
                    )
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        stringResource(R.string.settings_backup_parts),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    BackupPartRow(
                        label = stringResource(R.string.backup_part_settings),
                        checked = backupSettings,
                        onChange = { backupSettings = it },
                    )
                    BackupPartRow(
                        label = stringResource(R.string.backup_part_aliases),
                        checked = backupAliases,
                        onChange = { backupAliases = it },
                    )
                    BackupPartRow(
                        label = stringResource(R.string.backup_part_usage),
                        checked = backupUsage,
                        onChange = { backupUsage = it },
                    )
                    BackupPartRow(
                        label = stringResource(R.string.backup_part_learning),
                        checked = backupLearning,
                        onChange = { backupLearning = it },
                    )
                    BackupPartRow(
                        label = stringResource(R.string.backup_part_exclusions),
                        checked = backupExclusions,
                        onChange = { backupExclusions = it },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selected.isNotEmpty(),
                    onClick = {
                        val parts = selected
                        backupChoice = null
                        if (action == BackupAction.Export) {
                            pendingExportParts = encodeBackupParts(parts)
                            exportLauncher.launch("gesture-search-settings.txt")
                        } else {
                            pendingRestoreParts = encodeBackupParts(parts)
                            importLauncher.launch(arrayOf("*/*"))
                        }
                    },
                ) {
                    Text(
                        stringResource(
                            if (action == BackupAction.Export) R.string.settings_export
                            else R.string.settings_import
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { backupChoice = null }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
        )
        return
    }

    LocalizedAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.settings_title),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    modifier = Modifier
                        .clickable(onClick = onShowChangelog)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { viewportHeightPx = it.height },
            ) {
                Column(modifier = Modifier.verticalScroll(scrollState).padding(end = 10.dp)) {
                    Text(
                        stringResource(R.string.settings_alias_list),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { aliasListOpen = true }
                            .padding(vertical = 6.dp),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(R.string.settings_exclusions_title),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { exclusionsOpen = true }
                            .padding(vertical = 6.dp),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    SettingsSeparator()

                    Text(stringResource(R.string.settings_pause, snapPauseMs(pauseDraft).toInt()))
                    ThinSlider(
                        value = pauseDraft,
                        onValueChange = { pauseDraft = snapPauseMs(it).toFloat() },
                        onValueChangeFinished = {
                            val newPause = snapPauseMs(pauseDraft)
                            if (newPause != settings.pauseMs) {
                                onSettingsChange(settings.copy(pauseMs = newPause))
                            }
                        },
                        valueRange = SettingsStore.MIN_PAUSE_MS.toFloat()..SettingsStore.MAX_PAUSE_MS.toFloat(),
                    )
                    SettingsSeparator()

                    Text(stringResource(R.string.settings_categories))
                    CategorySwitch(
                        label = stringResource(R.string.category_contacts),
                        checked = settings.contactsEnabled,
                        onChange = { onSettingsChange(settings.copy(contactsEnabled = it)) },
                    )
                    CategorySwitch(
                        label = stringResource(R.string.category_apps),
                        checked = settings.appsEnabled,
                        onChange = { onSettingsChange(settings.copy(appsEnabled = it)) },
                    )
                    CategorySwitch(
                        label = stringResource(R.string.category_settings),
                        checked = settings.settingsEnabled,
                        onChange = { onSettingsChange(settings.copy(settingsEnabled = it)) },
                    )
                    SettingsSeparator()

                    Text(stringResource(R.string.settings_stroke_width, strokeDraft))
                    ThinSlider(
                        value = strokeDraft,
                        onValueChange = { strokeDraft = snapStrokeWidthDp(it) },
                        onValueChangeFinished = {
                            val newStroke = snapStrokeWidthDp(strokeDraft)
                            if (newStroke != settings.strokeWidthDp) {
                                onSettingsChange(settings.copy(strokeWidthDp = newStroke))
                            }
                        },
                        valueRange = SettingsStore.MIN_STROKE_WIDTH_DP..SettingsStore.MAX_STROKE_WIDTH_DP,
                    )
                    SettingsSeparator()

                    Text(stringResource(R.string.settings_theme))
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSettingsChange(settings.copy(themeMode = mode)) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = settings.themeMode == mode,
                                onClick = { onSettingsChange(settings.copy(themeMode = mode)) },
                            )
                            Text(stringResource(mode.labelRes()))
                        }
                    }
                    SettingsSeparator()

                    val currentAppLanguage = APP_LANGUAGE_OPTIONS
                        .firstOrNull { it.tag == settings.appLanguageTag }
                        ?: APP_LANGUAGE_OPTIONS.first()
                    SettingsDropdown(
                        label = stringResource(R.string.settings_app_language),
                        value = appLanguageLabel(currentAppLanguage),
                        selectedTag = settings.appLanguageTag,
                        expanded = appLanguageMenu,
                        onExpand = { appLanguageMenu = true },
                        onDismiss = { appLanguageMenu = false },
                        options = APP_LANGUAGE_OPTIONS.map { it.tag to appLanguageLabel(it) },
                        onSelect = { tag ->
                            appLanguageMenu = false
                            onSettingsChange(settings.copy(appLanguageTag = tag))
                        },
                    )
                    SettingsSeparator()

                    val currentLanguage = LANGUAGE_OPTIONS.firstOrNull { it.tag == settings.languageTag }
                        ?: LanguageOption(settings.languageTag, settings.languageTag)
                    SettingsDropdown(
                        label = stringResource(R.string.settings_language),
                        value = languageLabel(currentLanguage),
                        selectedTag = settings.languageTag,
                        expanded = languageMenu,
                        onExpand = { languageMenu = true },
                        onDismiss = { languageMenu = false },
                        options = LANGUAGE_OPTIONS.map { it.tag to languageLabel(it) },
                        onSelect = { tag ->
                            languageMenu = false
                            onSettingsChange(settings.copy(languageTag = tag))
                        },
                    )
                    Text(
                        stringResource(R.string.settings_model_active, effectiveModelLabel, effectiveModelTag),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SettingsSeparator()

                    Text(stringResource(R.string.settings_model_title))
                    val modelSizeBytes = modelSize
                    Text(
                        when {
                            !modelReady && modelPreparing ->
                                stringResource(R.string.settings_model_preparing)
                            !modelReady -> stringResource(R.string.settings_model_none)
                            modelSizeBytes == null ->
                                stringResource(R.string.settings_model_size_loading)
                            else -> stringResource(
                                R.string.settings_model_size,
                                formatModelSize(
                                    modelSizeBytes,
                                    LocalConfiguration.current.locales[0],
                                    stringResource(R.string.model_unit_mb),
                                    stringResource(R.string.model_unit_kb),
                                    stringResource(R.string.model_unit_byte),
                                ),
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row {
                        if (modelReady) {
                            TextButton(onClick = onDeleteModel) {
                                Text(stringResource(R.string.settings_model_delete))
                            }
                        } else if (!modelPreparing) {
                            TextButton(onClick = onDownloadModel) {
                                Text(stringResource(R.string.settings_model_download))
                            }
                        }
                    }
                    SettingsSeparator()

                    Text(
                        stringResource(R.string.settings_backup_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row {
                        TextButton(onClick = {
                            resetBackupChoices()
                            backupChoice = BackupAction.Export
                        }) {
                            Text(stringResource(R.string.settings_export))
                        }
                        TextButton(onClick = {
                            resetBackupChoices()
                            backupChoice = BackupAction.Import
                        }) {
                            Text(stringResource(R.string.settings_import))
                        }
                    }
                    TextButton(onClick = { confirmClearUsage = true }) {
                        Text(stringResource(R.string.settings_clear_usage))
                    }
                    if (canRequestAssistant) {
                        TextButton(onClick = {
                            roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT)
                                .let { roleLauncher.launch(it) }
                        }) {
                            Text(stringResource(R.string.settings_set_assistant))
                        }
                    }
                }
                VerticalScrollbar(scrollState = scrollState, viewportHeightPx = viewportHeightPx)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_close))
            }
        },
    )
}

@Composable
private fun SettingsSeparator() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 8.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f),
    )
}

@Composable
private fun ThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
) {
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
        .coerceIn(0f, 1f)
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = activeColor.copy(alpha = 0.24f)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, valueRange) }
            .pointerInput(valueRange) {
                awaitEachGesture {
                    val inset = 8.dp.toPx()
                    val usable = (size.width - 2 * inset).coerceAtLeast(1f)
                    fun update(x: Float) {
                        val f = ((x - inset) / usable).coerceIn(0f, 1f)
                        currentOnValueChange(
                            valueRange.start + f * (valueRange.endInclusive - valueRange.start)
                        )
                    }
                    val down = awaitFirstDown(requireUnconsumed = false)
                    update(down.position.x)
                    drag(down.id) { change ->
                        update(change.position.x)
                        change.consume()
                    }
                    currentOnValueChangeFinished()
                }
            },
    ) {
        val inset = 8.dp.toPx()
        val y = size.height / 2f
        val start = Offset(inset, y)
        val end = Offset(size.width - inset, y)
        val thumbX = inset + fraction * (size.width - 2 * inset)
        drawLine(inactiveColor, start, end, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        if (thumbX > inset) {
            drawLine(activeColor, start, Offset(thumbX, y), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        }
        drawCircle(activeColor, radius = 7.dp.toPx(), center = Offset(thumbX, y))
    }
}

@Composable
private fun BoxScope.VerticalScrollbar(scrollState: ScrollState, viewportHeightPx: Int) {
    if (viewportHeightPx <= 0) return
    val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)
    val thumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    Box(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .offset(x = 22.dp)
            .width(4.dp)
            .fillMaxHeight()
            .drawBehind {
                val maxValue = scrollState.maxValue
                if (maxValue <= 0) return@drawBehind
                val minThumbPx = 24.dp.toPx()
                val thumbHeight = (
                    viewportHeightPx.toFloat() * viewportHeightPx /
                        (viewportHeightPx.toFloat() + maxValue)
                    ).coerceAtLeast(minThumbPx).coerceAtMost(size.height)
                val maxOffset = (size.height - thumbHeight).coerceAtLeast(0f)
                val offset = maxOffset * scrollState.value / maxValue
                val radius = CornerRadius(2.dp.toPx())
                drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
                drawRoundRect(
                    color = thumbColor,
                    topLeft = Offset(0f, offset),
                    size = Size(size.width, thumbHeight),
                    cornerRadius = radius,
                )
            },
    )
}

@Composable
private fun BackupPartRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CategorySwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AliasListDialog(
    aliases: List<AliasEntry>,
    onEdit: (AliasEntry) -> Unit,
    onDelete: (AliasEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    LocalizedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_alias_list)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (aliases.isEmpty()) {
                    Text(
                        stringResource(R.string.alias_list_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    for (entry in aliases) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.alias, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    stringResource(R.string.alias_for_item, entry.label),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { onEdit(entry) }) {
                                Text(stringResource(R.string.alias_edit))
                            }
                            TextButton(onClick = { onDelete(entry) }) {
                                Text(stringResource(R.string.alias_delete))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_close))
            }
        },
    )
}

@Composable
private fun SettingsDropdown(
    label: String,
    value: String,
    selectedTag: String,
    expanded: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = onExpand,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(value, style = MaterialTheme.typography.bodyLarge)
            }
            Icon(
                painter = painterResource(R.drawable.ic_arrow_drop_down),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            modifier = Modifier.widthIn(min = 240.dp),
        ) {
            for ((tag, optionLabel) in options) {
                DropdownMenuItem(
                    text = { Text(optionLabel) },
                    onClick = { onSelect(tag) },
                    trailingIcon = if (tag == selectedTag) {
                        { Text("✓") }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
private fun exclusionCategoryLabel(id: String): String = when {
    id.startsWith("contact:") -> stringResource(R.string.category_contact)
    id.startsWith("app:") -> stringResource(R.string.category_app)
    id.startsWith("setting:") -> stringResource(R.string.category_setting)
    else -> stringResource(R.string.category_other)
}

@Composable
private fun ExclusionsDialog(
    exclusions: List<Pair<String, String>>,
    onRestore: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    LocalizedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_exclusions_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (exclusions.isEmpty()) {
                    Text(
                        stringResource(R.string.exclusions_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    for ((id, label) in exclusions) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                )
                                Text(
                                    exclusionCategoryLabel(id),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { onRestore(id) }) {
                                Text(stringResource(R.string.exclusion_restore))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_close))
            }
        },
    )
}

@Composable
fun AliasEditDialog(
    title: String,
    initial: String,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit,
    onExclude: (() -> Unit)? = null,
    onResetUsage: (() -> Unit)? = null,
) {
    var text by remember(title, initial) { mutableStateOf(initial) }
    LocalizedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.alias_field)) },
                    singleLine = true,
                )
                if (initial.isNotBlank()) {
                    TextButton(onClick = {
                        onSave(null)
                        onDismiss()
                    }) {
                        Text(stringResource(R.string.alias_remove))
                    }
                }
                if (onResetUsage != null) {
                    TextButton(onClick = {
                        onResetUsage()
                        onDismiss()
                    }) {
                        Text(stringResource(R.string.usage_reset_action))
                    }
                }
                if (onExclude != null) {
                    TextButton(onClick = {
                        onExclude()
                        onDismiss()
                    }) {
                        Text(stringResource(R.string.exclude_action))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(text)
                onDismiss()
            }) {
                Text(stringResource(R.string.alias_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
    )
}

@Composable
fun ChangelogDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val entries = remember(configuration) {
        val asset = if (configuration.locales[0].language == "en") {
            "changelog-en.md"
        } else {
            "changelog.md"
        }
        parseChangelog(
            context.assets.open(asset).bufferedReader().use { it.readText() }
        )
    }
    LocalizedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.changelog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for (entry in entries) {
                    Text(entry.version, style = MaterialTheme.typography.titleMedium)
                    for (change in entry.changes) {
                        Text("• $change", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_close))
            }
        },
    )
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.System -> R.string.theme_system
    ThemeMode.Light -> R.string.theme_light
    ThemeMode.Dark -> R.string.theme_dark
}
