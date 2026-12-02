package com.felishash.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.felishash.app.engine.FelisHashViewModel
import com.felishash.app.ui.components.ExpressiveWavyBar
import com.felishash.app.ui.theme.FelisColors
import kotlin.math.ln

@Composable
fun BenchmarkScreen(
    vm: FelisHashViewModel,
    modifier: Modifier = Modifier
) {
    val devices by vm.devices.collectAsState()
    val probeDone by vm.deviceProbeDone.collectAsState()
    val benchmarks by vm.benchmarks.collectAsState()
    val isBenchmarking by vm.isBenchmarking.collectAsState()

    val maxLogSpeed = benchmarks.maxOfOrNull { ln(it.speedHps.coerceAtLeast(10.0)) } ?: 1.0

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = FelisColors.SlateCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = FelisColors.OpenClCyanDim,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Memory,
                                    contentDescription = null,
                                    tint = FelisColors.OpenClCyan,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "OpenCL GPU Lab",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = FelisColors.TextPrimary
                                )
                                Text(
                                    text = if (!probeDone) "Scanning vendor OpenCL..." else "${devices.size} compute device(s) detected",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FelisColors.TextSecondary
                                )
                            }
                        }
                        IconButton(onClick = { vm.probeHardware() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Re-probe GPU", tint = FelisColors.LynxGold)
                        }
                    }

                    if (devices.isEmpty() && probeDone) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = FelisColors.DangerBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No OpenCL devices returned by libOpenCL.so. Check Terminal diagnostics tab for vendor library details.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FelisColors.DangerCoral,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        items(devices, key = { it.id }) { dev ->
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
                            text = "#${dev.id} • ${dev.name}",
                            style = MaterialTheme.typography.titleLarge,
                            color = FelisColors.OpenClCyan
                        )
                        Surface(shape = CircleShape, color = FelisColors.LynxAmberContainer) {
                            Text(
                                text = dev.type,
                                style = MaterialTheme.typography.labelLarge,
                                color = FelisColors.LynxGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Vendor: ${dev.vendor}", style = MaterialTheme.typography.bodyMedium, color = FelisColors.TextPrimary)
                    Text("Runtime: ${dev.version}", style = MaterialTheme.typography.labelSmall, color = FelisColors.TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SpecBadge("Cores", dev.processors)
                        SpecBadge("Clock", dev.clockMhz)
                        SpecBadge("Memory", dev.globalMemMb)
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = FelisColors.SlateCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Mobile Benchmarks (-b)",
                        style = MaterialTheme.typography.titleLarge,
                        color = FelisColors.TextPrimary
                    )
                    Text(
                        text = "Tests real OpenCL kernels compiled directly on this phone's GPU.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FelisColors.TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))

                    if (isBenchmarking) {
                        ExpressiveWavyBar(
                            progress = 0f,
                            indeterminate = true,
                            isRunning = true
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { vm.stopJob() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FelisColors.DangerCoral,
                                contentColor = FelisColors.Obsidian
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Stop Benchmark")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { vm.runBenchmarkSuite(listOf(0, 100, 1400)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FelisColors.LynxAmber,
                                    contentColor = FelisColors.Obsidian
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Fast Hashes")
                            }
                            FilledTonalButton(
                                onClick = { vm.runBenchmarkSuite(listOf(1000, 3200, 22000)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Auth / WPA2")
                            }
                        }
                    }
                }
            }
        }

        items(benchmarks, key = { it.modeId }) { item ->
            val ratio = (ln(item.speedHps.coerceAtLeast(10.0)) / maxLogSpeed.coerceAtLeast(1.0)).toFloat().coerceIn(0.08f, 1f)
            val animRatio by animateFloatAsState(targetValue = ratio, label = "benchBar")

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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "-m ${item.modeId} • ${item.modeName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = FelisColors.TextPrimary
                            )
                            Text(
                                text = item.deviceSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = FelisColors.TextSecondary
                            )
                        }
                        Text(
                            text = item.speedFormatted,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = FelisColors.OpenClCyan
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(FelisColors.Obsidian)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animRatio)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(FelisColors.LynxAmber, FelisColors.OpenClCyan)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecBadge(label: String, value: String) {
    Surface(shape = MaterialTheme.shapes.small, color = FelisColors.ObsidianElevated) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = FelisColors.TextMuted)
            Text(value, style = MaterialTheme.typography.labelLarge, color = FelisColors.TextPrimary)
        }
    }
}
