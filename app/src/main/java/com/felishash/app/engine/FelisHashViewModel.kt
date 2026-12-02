package com.felishash.app.engine

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.StateFlow

class FelisHashViewModel(application: Application) : AndroidViewModel(application) {
    private val repo: HashcatRepository = (application as com.felishash.app.FelisHashApp).repository

    val assetsReady: StateFlow<Boolean> = repo.assetsReady
    val modes: StateFlow<List<HashMode>> = repo.modes
    val devices: StateFlow<List<ComputeDevice>> = repo.devices
    val deviceProbeDone: StateFlow<Boolean> = repo.deviceProbeDone
    val wordlists: StateFlow<List<BundledPresetFile>> = repo.wordlists
    val rules: StateFlow<List<BundledPresetFile>> = repo.rules
    val masks: StateFlow<List<BundledPresetFile>> = repo.masks
    val config: StateFlow<AttackConfig> = repo.config
    val hashGuesses: StateFlow<List<HashGuess>> = repo.hashGuesses
    val sessionState: StateFlow<SessionState> = repo.sessionState
    val telemetry: StateFlow<LiveTelemetry> = repo.telemetry
    val crackedThisRun: StateFlow<List<CrackedEntry>> = repo.crackedThisRun
    val potfileEntries: StateFlow<List<CrackedEntry>> = repo.potfileEntries
    val benchmarks: StateFlow<List<BenchmarkResult>> = repo.benchmarks
    val isBenchmarking: StateFlow<Boolean> = repo.isBenchmarking
    val logs: StateFlow<List<ConsoleLine>> = repo.logs
    val kernelCacheBytes: StateFlow<Long> = repo.kernelCacheBytes

    val sharedDirPath: String get() = repo.assets.sharedDir.absolutePath
    val nativeLibDirPath: String get() = repo.assets.nativeLibDir.absolutePath

    fun probeHardware() = repo.probeHardware()
    fun updateHashes(text: String) = repo.updateHashes(text)
    fun selectMode(mode: HashMode) = repo.selectMode(mode)
    fun selectModeId(modeId: Int) {
        val m = modes.value.firstOrNull { it.id == modeId } ?: return
        repo.selectMode(m)
    }

    fun loadSelfTestHashForSelectedMode() = repo.loadSelfTestHashForSelectedMode()
    fun updateConfig(transform: (AttackConfig) -> AttackConfig) = repo.updateConfig(transform)
    fun importWordlist(uri: Uri) = repo.importWordlist(uri)
    fun importSecondWordlist(uri: Uri) = repo.importSecondWordlist(uri)
    fun importRuleFile(uri: Uri) = repo.importRuleFile(uri)
    fun importHashFile(uri: Uri) = repo.importHashFile(uri)
    fun startAttack() = repo.startAttack()
    fun togglePause() = repo.togglePause()
    fun stopJob() = repo.stopJob()
    fun runBenchmarkSuite(modeIds: List<Int>) = repo.runBenchmarkSuite(modeIds)
    fun commandPreview(): String = repo.commandPreview()
    fun clearPotfile() = repo.clearPotfile()
    fun clearKernelCache() = repo.clearKernelCache()
    fun clearLogs() = repo.clearLogs()
}
