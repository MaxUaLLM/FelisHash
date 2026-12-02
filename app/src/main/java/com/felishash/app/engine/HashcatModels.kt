package com.felishash.app.engine

enum class AttackMode(val code: Int, val label: String, val shortDesc: String) {
    STRAIGHT(0, "Dictionary", "Wordlist + optional .rule mutations"),
    COMBINATION(1, "Combine", "Concatenate pairs across two wordlists"),
    MASK(3, "Mask / Brute", "Positional charsets (?l?u?d?s) & lengths"),
    HYBRID_WL_MASK(6, "Word + Mask", "Append mask pattern after each word"),
    HYBRID_MASK_WL(7, "Mask + Word", "Prepend mask pattern before each word"),
    ASSOCIATION(9, "Association", "Usernames/salts coupled 1:1 with words")
}

enum class WorkloadProfile(val code: Int, val label: String, val summary: String) {
    LOW(1, "Low (-w 1)", "Cool & responsive UI"),
    DEFAULT(2, "Default (-w 2)", "Balanced mobile thermal"),
    HIGH(3, "High (-w 3)", "Aggressive GPU throughput"),
    NIGHTMARE(4, "Max (-w 4)", "Unthrottled (may lag UI)")
}

enum class ComputeBackend(val label: String) {
    AUTO("GPU + CPU (Auto)"),
    GPU_ONLY("OpenCL GPU Only (-D 2)"),
    CPU_ONLY("CPU Only (-D 1)")
}

enum class SessionState {
    IDLE,
    PREPARING_ASSETS,
    STARTING,
    RUNNING,
    PAUSED,
    COMPLETED,
    EXHAUSTED,
    STOPPED,
    ERROR
}

data class ComputeDevice(
    val id: Int,
    val name: String,
    val type: String,
    val vendor: String,
    val version: String,
    val processors: String,
    val clockMhz: String,
    val globalMemMb: String,
    val isGpu: Boolean
)

data class AttackConfig(
    val modeId: Int = 0,
    val attackMode: AttackMode = AttackMode.STRAIGHT,
    val targetHashes: String = "",
    val wordlistPath: String? = null,
    val wordlistDisplayName: String = "starter_wordlist.txt",
    val secondWordlistPath: String? = null,
    val secondWordlistDisplayName: String = "",
    val rulePath: String? = null,
    val ruleDisplayName: String = "None",
    val maskPattern: String = "?l?l?l?l",
    val incrementMask: Boolean = true,
    val incrementMin: Int = 1,
    val incrementMax: Int = 6,
    val customCharset1: String = "",
    val workload: WorkloadProfile = WorkloadProfile.DEFAULT,
    val backend: ComputeBackend = ComputeBackend.AUTO,
    val optimizedKernel: Boolean = true,
    val usernameIncluded: Boolean = false,
    val ignorePotfile: Boolean = false,
    val showCrackedImmediately: Boolean = true,
    val extraArgs: String = ""
)

data class LiveTelemetry(
    val statusCode: Int = 0,
    val statusText: String = "Idle",
    val speedHps: Double = 0.0,
    val speedHistory: List<Float> = emptyList(),
    val progressDone: Long = 0L,
    val progressTotal: Long = 0L,
    val progressPercent: Float = 0f,
    val recoveredHashes: Int = 0,
    val totalHashes: Int = 0,
    val recoveredSalts: Int = 0,
    val totalSalts: Int = 0,
    val rejectedCount: Long = 0L,
    val gpuUtilPercent: Int = -1,
    val tempCelsius: Int = -1,
    val execRuntimeMs: Double = 0.0,
    val etaText: String = "—",
    val startedAtMs: Long = 0L,
    val elapsedMs: Long = 0L
)

data class CrackedEntry(
    val hash: String,
    val plaintext: String,
    val modeId: Int? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class BenchmarkResult(
    val modeId: Int,
    val modeName: String,
    val speedHps: Double,
    val speedFormatted: String,
    val deviceSummary: String
)

enum class LogLevel {
    INFO,
    CMD,
    CRACK,
    WARN,
    ERROR
}

data class ConsoleLine(
    val id: Long,
    val text: String,
    val level: LogLevel = LogLevel.INFO,
    val timestampMs: Long = System.currentTimeMillis()
)

fun formatHashrate(hps: Double): String {
    if (hps <= 0.0) return "0 H/s"
    return when {
        hps >= 1_000_000_000.0 -> String.format("%.2f GH/s", hps / 1_000_000_000.0)
        hps >= 1_000_000.0 -> String.format("%.2f MH/s", hps / 1_000_000.0)
        hps >= 1_000.0 -> String.format("%.1f kH/s", hps / 1_000.0)
        else -> String.format("%.0f H/s", hps)
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return when {
        h > 0 -> String.format("%d:%02d:%02d", h, m, s)
        else -> String.format("%02d:%02d", m, s)
    }
}
