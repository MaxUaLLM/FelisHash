package com.felishash.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.felishash.app.engine.AttackMode
import com.felishash.app.engine.ComputeBackend
import com.felishash.app.engine.FelisHashViewModel
import com.felishash.app.engine.SessionState
import com.felishash.app.engine.WorkloadProfile
import com.felishash.app.engine.formatDuration
import com.felishash.app.engine.formatHashrate
import com.felishash.app.ui.components.ExpressiveWavyBar
import com.felishash.app.ui.components.FelisLynxLogo
import com.felishash.app.ui.components.HashModePickerSheet
import com.felishash.app.ui.components.HashrateSparkline
import com.felishash.app.ui.components.StatusPill
import com.felishash.app.ui.theme.FelisColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttackScreen(
    vm: FelisHashViewModel,
    onNavigateToResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val assetsReady by vm.assetsReady.collectAsState()
    val modes by vm.modes.collectAsState()
    val devices by vm.devices.collectAsState()
    val probeDone by vm.deviceProbeDone.collectAsState()
    val wordlists by vm.wordlists.collectAsState()
    val rules by vm.rules.collectAsState()
    val masks by vm.masks.collectAsState()
    val config by vm.config.collectAsState()
    val guesses by vm.hashGuesses.collectAsState()
    val sessionState by vm.sessionState.collectAsState()
    val telemetry by vm.telemetry.collectAsState()
    val crackedThisRun by vm.crackedThisRun.collectAsState()

    var showModeSheet by remember { mutableStateOf(false) }
    var showTuning by remember { mutableStateOf(false) }
    var showRulePicker by remember { mutableStateOf(false) }
    var showCmdPreview by remember { mutableStateOf(false) }

    val hashFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importHashFile(uri)
    }
    val wordlistPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importWordlist(uri)
    }
    val secondWordlistPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importSecondWordlist(uri)
    }
    val rulePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importRuleFile(uri)
    }

    val selectedMode = remember(modes, config.modeId) {
        modes.firstOrNull { it.id == config.modeId }
    }

    val isActive = sessionState == SessionState.RUNNING ||
        sessionState == SessionState.STARTING ||
        sessionState == SessionState.PAUSED ||
        sessionState == SessionState.PREPARING_ASSETS

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Hero Expressive Header & Live GPU Telemetry
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = FelisColors.SlateCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        FelisColors.SlateHigh.copy(alpha = 0.85f),
                                        FelisColors.SlateCard,
                                        FelisColors.ObsidianElevated
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FelisLynxLogo(
                                isActive = sessionState == SessionState.RUNNING,
                                size = 48.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "FelisHash",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = FelisColors.TextPrimary
                                )
                                val gpuText = when {
                                    !probeDone -> "Probing OpenCL compute..."
                                    devices.isNotEmpty() -> {
                                        val primary = devices.firstOrNull { it.isGpu } ?: devices.first()
                                        "${primary.name} • ${primary.version}"
                                    }
                                    else -> "OpenCL unavailable — inspect logs"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Memory,
                                        contentDescription = null,
                                        tint = if (devices.any { it.isGpu }) FelisColors.OpenClCyan else FelisColors.LynxAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = gpuText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (devices.any { it.isGpu }) FelisColors.OpenClCyan else FelisColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            StatusPill(
                                text = when (sessionState) {
                                    SessionState.IDLE -> if (assetsReady) "Ready" else "Unpacking"
                                    SessionState.PREPARING_ASSETS -> "Setup"
                                    SessionState.STARTING -> "Booting"
                                    SessionState.RUNNING -> "Cracking"
                                    SessionState.PAUSED -> "Paused"
                                    SessionState.COMPLETED -> "Done"
                                    SessionState.EXHAUSTED -> "Exhausted"
                                    SessionState.STOPPED -> "Stopped"
                                    SessionState.ERROR -> "Error"
                                },
                                dotColor = when (sessionState) {
                                    SessionState.RUNNING -> FelisColors.OpenClCyan
                                    SessionState.COMPLETED -> FelisColors.CrackEmerald
                                    SessionState.PAUSED, SessionState.STARTING -> FelisColors.LynxAmber
                                    SessionState.ERROR -> FelisColors.DangerCoral
                                    else -> FelisColors.TextMuted
                                }
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "THROUGHPUT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FelisColors.TextMuted
                                )
                                Text(
                                    text = if (telemetry.speedHps > 0.0) formatHashrate(telemetry.speedHps) else "0 H/s",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = if (sessionState == SessionState.RUNNING) FelisColors.OpenClCyan else FelisColors.TextPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (crackedThisRun.isNotEmpty()) "${crackedThisRun.size} CRACKED" else "RECOVERED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (crackedThisRun.isNotEmpty()) FelisColors.CrackEmerald else FelisColors.TextMuted
                                )
                                Text(
                                    text = "${telemetry.recoveredHashes}/${telemetry.totalHashes.coerceAtLeast(if (config.targetHashes.isBlank()) 0 else 1)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (crackedThisRun.isNotEmpty()) FelisColors.CrackEmerald else FelisColors.LynxGold
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        HashrateSparkline(
                            samples = telemetry.speedHistory,
                            accentColor = if (sessionState == SessionState.COMPLETED) FelisColors.CrackEmerald else FelisColors.OpenClCyan
                        )

                        Spacer(Modifier.height(10.dp))

                        ExpressiveWavyBar(
                            progress = telemetry.progressPercent,
                            indeterminate = isActive && telemetry.progressTotal <= 0L,
                            isRunning = sessionState == SessionState.RUNNING
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val pct = (telemetry.progressPercent * 100f).roundToInt().coerceIn(0, 100)
                            Text(
                                text = "Progress $pct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = FelisColors.TextSecondary
                            )
                            Text(
                                text = "Elapsed ${formatDuration(telemetry.elapsedMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FelisColors.TextSecondary
                            )
                            Text(
                                text = "ETA ${telemetry.etaText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FelisColors.TextSecondary
                            )
                        }

                        if (crackedThisRun.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = FelisColors.CrackEmeraldBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToResults() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "Cracked: ${crackedThisRun.first().plaintext}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FelisColors.CrackEmerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Open Vault",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FelisColors.TextPrimary
                                    )
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = FelisColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Target Hash Input + Auto Detector
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = FelisColors.SlateCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Target Hashes",
                                style = MaterialTheme.typography.titleLarge,
                                color = FelisColors.TextPrimary
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                        if (clip.isNotBlank()) vm.updateHashes(clip)
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste hash", tint = FelisColors.OpenClCyan)
                                }
                                IconButton(
                                    onClick = { hashFilePicker.launch(arrayOf("*/*")) }
                                ) {
                                    Icon(Icons.Rounded.FileOpen, contentDescription = "Load hash file", tint = FelisColors.LynxAmber)
                                }
                                if (config.targetHashes.isNotBlank()) {
                                    IconButton(onClick = { vm.updateHashes("") }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = FelisColors.TextMuted)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = config.targetHashes,
                            onValueChange = { vm.updateHashes(it) },
                            placeholder = {
                                Text(
                                    "Paste hex hashes, \$2b\$..., WPA*02*..., or tap Sample",
                                    fontFamily = FontFamily.Monospace
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                color = FelisColors.TextPrimary
                            ),
                            minLines = 2,
                            maxLines = 5,
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FelisColors.LynxAmber,
                                unfocusedBorderColor = FelisColors.SlateStroke,
                                focusedContainerColor = FelisColors.ObsidianElevated,
                                unfocusedContainerColor = FelisColors.ObsidianElevated
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (guesses.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(guesses) { guess ->
                                    val applied = config.modeId == guess.modeId
                                    AssistChip(
                                        onClick = { vm.selectModeId(guess.modeId) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = if (applied) "Matched -m ${guess.modeId}" else "Auto: ${guess.reason} (-m ${guess.modeId})",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        },
                                        shape = CircleShape,
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = if (applied) FelisColors.OpenClCyanDim else FelisColors.SlateHigh,
                                            labelColor = if (applied) FelisColors.OpenClCyan else FelisColors.LynxGold,
                                            leadingIconContentColor = FelisColors.OpenClCyan
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Hash Mode Selector Pill Card
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = FelisColors.ObsidianElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showModeSheet = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = FelisColors.LynxAmberContainer
                                ) {
                                    Text(
                                        text = "-m ${config.modeId}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = FontFamily.Monospace,
                                        color = FelisColors.LynxGold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedMode?.name ?: "Select Hash Mode",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FelisColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = selectedMode?.let { "${it.category} • ${it.recipe}" } ?: "${modes.size} algorithms",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FelisColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selectedMode?.stHash?.isNotBlank() == true) {
                                    FilledTonalButton(
                                        onClick = { vm.loadSelfTestHashForSelectedMode() },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Science, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Sample", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FelisColors.TextSecondary)
                            }
                        }
                    }
                }
            }

            // 3. Attack Strategy Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = FelisColors.SlateCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Attack Strategy",
                            style = MaterialTheme.typography.titleLarge,
                            color = FelisColors.TextPrimary
                        )
                        Text(
                            text = config.attackMode.shortDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FelisColors.TextSecondary
                        )

                        Spacer(Modifier.height(10.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AttackMode.entries) { am ->
                                val selected = config.attackMode == am
                                FilterChip(
                                    selected = selected,
                                    onClick = { vm.updateConfig { it.copy(attackMode = am) } },
                                    label = { Text("${am.label} (-a ${am.code})") },
                                    shape = CircleShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FelisColors.LynxAmberContainer,
                                        selectedLabelColor = FelisColors.LynxGold
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Wordlist section (used for Straight, Combination, Hybrid, Association)
                        if (config.attackMode != AttackMode.MASK) {
                            Text(
                                text = "Primary Wordlist",
                                style = MaterialTheme.typography.labelLarge,
                                color = FelisColors.TextSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    items(wordlists) { wl ->
                                        val selected = config.wordlistPath == wl.path
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                vm.updateConfig {
                                                    it.copy(wordlistPath = wl.path, wordlistDisplayName = wl.name)
                                                }
                                            },
                                            label = { Text(wl.name) },
                                            shape = MaterialTheme.shapes.small,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = FelisColors.OpenClCyanDim,
                                                selectedLabelColor = FelisColors.OpenClCyan
                                            )
                                        )
                                    }
                                }
                                FilledTonalButton(onClick = { wordlistPicker.launch(arrayOf("text/*", "*/*")) }) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import")
                                }
                            }
                        }

                        // Second wordlist for Combinator (-a 1)
                        if (config.attackMode == AttackMode.COMBINATION) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Right Wordlist: ${config.secondWordlistDisplayName.ifBlank { "Same as primary" }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FelisColors.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(onClick = { secondWordlistPicker.launch(arrayOf("text/*", "*/*")) }) {
                                    Text("Pick 2nd")
                                }
                            }
                        }

                        // Mutation Rules for Straight (-a 0)
                        if (config.attackMode == AttackMode.STRAIGHT) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Text(
                                        text = "Mutation Rule (-r)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FelisColors.TextSecondary
                                    )
                                    Text(
                                        text = config.ruleDisplayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FelisColors.OpenClCyan
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(onClick = { showRulePicker = !showRulePicker }) {
                                        Text(if (showRulePicker) "Hide Rules" else "Browse (${rules.size})")
                                    }
                                    FilledTonalButton(onClick = { rulePicker.launch(arrayOf("*/*")) }) {
                                        Text("+File")
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showRulePicker) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    item {
                                        FilterChip(
                                            selected = config.rulePath == null,
                                            onClick = {
                                                vm.updateConfig { it.copy(rulePath = null, ruleDisplayName = "None") }
                                            },
                                            label = { Text("None") }
                                        )
                                    }
                                    items(rules) { rule ->
                                        FilterChip(
                                            selected = config.rulePath == rule.path,
                                            onClick = {
                                                vm.updateConfig { it.copy(rulePath = rule.path, ruleDisplayName = rule.name) }
                                            },
                                            label = { Text(rule.name) }
                                        )
                                    }
                                }
                            }
                        }

                        // Mask Builder for Mask / Hybrid modes
                        if (config.attackMode == AttackMode.MASK ||
                            config.attackMode == AttackMode.HYBRID_WL_MASK ||
                            config.attackMode == AttackMode.HYBRID_MASK_WL
                        ) {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Mask Pattern",
                                style = MaterialTheme.typography.labelLarge,
                                color = FelisColors.TextSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = config.maskPattern,
                                onValueChange = { v -> vm.updateConfig { it.copy(maskPattern = v) } },
                                textStyle = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    color = FelisColors.LynxGold
                                ),
                                singleLine = true,
                                trailingIcon = {
                                    if (config.maskPattern.isNotEmpty()) {
                                        IconButton(onClick = { vm.updateConfig { it.copy(maskPattern = "") } }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "Clear mask")
                                        }
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(Modifier.height(8.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val tokens = listOf(
                                    "?l" to "?l lower",
                                    "?u" to "?u UPPER",
                                    "?d" to "?d digit",
                                    "?s" to "?s symbol",
                                    "?a" to "?a all",
                                    "?1" to "?1 custom"
                                )
                                tokens.forEach { (tok, label) ->
                                    AssistChip(
                                        onClick = {
                                            vm.updateConfig { it.copy(maskPattern = it.maskPattern + tok) }
                                        },
                                        label = { Text(label, fontFamily = FontFamily.Monospace) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val presets = listOf(
                                    "?d?d?d?d" to "4-digit PIN",
                                    "?l?l?l?l" to "4 lower",
                                    "?u?l?l?l?d?d" to "Cap+3+2dig",
                                    "?d?d?d?d?d?d" to "6-digit PIN"
                                )
                                items(presets) { (mask, title) ->
                                    FilterChip(
                                        selected = config.maskPattern == mask,
                                        onClick = { vm.updateConfig { it.copy(maskPattern = mask) } },
                                        label = { Text("$title ($mask)") }
                                    )
                                }
                                items(masks.take(8)) { hcmask ->
                                    FilterChip(
                                        selected = config.maskPattern == hcmask.path,
                                        onClick = { vm.updateConfig { it.copy(maskPattern = hcmask.path) } },
                                        label = { Text(hcmask.name) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Text(
                                        text = "Incremental Lengths (-i)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FelisColors.TextPrimary
                                    )
                                    Text(
                                        text = if (config.incrementMask) "Test lengths ${config.incrementMin}..${config.incrementMax}" else "Exact mask length only",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FelisColors.TextSecondary
                                    )
                                }
                                Switch(
                                    checked = config.incrementMask,
                                    onCheckedChange = { checked ->
                                        vm.updateConfig { it.copy(incrementMask = checked) }
                                    }
                                )
                            }

                            AnimatedVisibility(visible = config.incrementMask) {
                                RangeSlider(
                                    value = config.incrementMin.toFloat()..config.incrementMax.toFloat(),
                                    onValueChange = { range ->
                                        vm.updateConfig {
                                            it.copy(
                                                incrementMin = range.start.roundToInt().coerceIn(1, 16),
                                                incrementMax = range.endInclusive.roundToInt().coerceIn(1, 16)
                                            )
                                        }
                                    },
                                    valueRange = 1f..12f,
                                    steps = 10
                                )
                            }
                        }
                    }
                }
            }

            // 4. Engine Tuning & CLI Preview
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = FelisColors.SlateCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showTuning = !showTuning }
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = FelisColors.LynxAmber)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Engine Tuning & Flags",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FelisColors.TextPrimary
                                )
                                Text(
                                    text = "${config.workload.label} • ${if (config.optimizedKernel) "-O" else "Pure"} • ${config.backend.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FelisColors.TextSecondary
                                )
                            }
                            Icon(
                                imageVector = if (showTuning) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = FelisColors.TextSecondary
                            )
                        }

                        AnimatedVisibility(visible = showTuning) {
                            Column(modifier = Modifier.padding(top = 14.dp)) {
                                Text("Thermal & GPU Workload", style = MaterialTheme.typography.labelLarge, color = FelisColors.TextSecondary)
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 6.dp)
                                ) {
                                    items(WorkloadProfile.entries) { wp ->
                                        FilterChip(
                                            selected = config.workload == wp,
                                            onClick = { vm.updateConfig { it.copy(workload = wp) } },
                                            label = { Text(wp.label) }
                                        )
                                    }
                                }

                                Spacer(Modifier.height(6.dp))
                                Text("Compute Backend", style = MaterialTheme.typography.labelLarge, color = FelisColors.TextSecondary)
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 6.dp)
                                ) {
                                    items(ComputeBackend.entries) { bk ->
                                        FilterChip(
                                            selected = config.backend == bk,
                                            onClick = { vm.updateConfig { it.copy(backend = bk) } },
                                            label = { Text(bk.label) }
                                        )
                                    }
                                }

                                ToggleRow(
                                    title = "Optimized Kernels (-O)",
                                    subtitle = "Higher mobile GPU hashrate (password max 31 chars)",
                                    checked = config.optimizedKernel,
                                    onCheckedChange = { v -> vm.updateConfig { it.copy(optimizedKernel = v) } }
                                )
                                ToggleRow(
                                    title = "Ignore Potfile (--potfile-disable)",
                                    subtitle = "Always crack hashes even if previously recovered",
                                    checked = config.ignorePotfile,
                                    onCheckedChange = { v -> vm.updateConfig { it.copy(ignorePotfile = v) } }
                                )
                                ToggleRow(
                                    title = "User:Hash Format (--username)",
                                    subtitle = "Strip username prefix before matching",
                                    checked = config.usernameIncluded,
                                    onCheckedChange = { v -> vm.updateConfig { it.copy(usernameIncluded = v) } }
                                )

                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = config.extraArgs,
                                    onValueChange = { v -> vm.updateConfig { it.copy(extraArgs = v) } },
                                    label = { Text("Extra CLI flags (optional)") },
                                    placeholder = { Text("--force --self-test-disable") },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextButton(onClick = { showCmdPreview = !showCmdPreview }) {
                                        Text(if (showCmdPreview) "Hide CLI Command" else "Show Generated Command")
                                    }
                                    TextButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("FelisHash Command", vm.commandPreview()))
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy CLI")
                                    }
                                }
                                if (showCmdPreview) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = FelisColors.Obsidian,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = vm.commandPreview(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FelisColors.OpenClCyan,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Expressive Floating Control Bar docked above navigation bar
        Surface(
            shape = CircleShape,
            color = FelisColors.ObsidianElevated.copy(alpha = 0.96f),
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(8.dp)
            ) {
                if (!isActive) {
                    Button(
                        onClick = { vm.startAttack() },
                        enabled = assetsReady && config.targetHashes.isNotBlank(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FelisColors.LynxAmber,
                            contentColor = FelisColors.Obsidian
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (assetsReady) "Launch OpenCL Attack" else "Unpacking Engine...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = { vm.togglePause() },
                        shape = CircleShape,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (sessionState == SessionState.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (sessionState == SessionState.PAUSED) "Resume" else "Pause")
                    }
                    Button(
                        onClick = { vm.stopJob() },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FelisColors.DangerCoral,
                            contentColor = FelisColors.Obsidian
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Stop")
                    }
                }
            }
        }
    }

    if (showModeSheet) {
        HashModePickerSheet(
            modes = modes,
            selectedModeId = config.modeId,
            onSelect = { vm.selectMode(it) },
            onDismiss = { showModeSheet = false }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = FelisColors.TextPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = FelisColors.TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
