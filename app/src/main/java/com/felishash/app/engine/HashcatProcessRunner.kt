package com.felishash.app.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

interface HashcatCallbacks {
    fun onTelemetry(telemetry: LiveTelemetry)
    fun onCracked(entry: CrackedEntry)
    fun onLog(line: String, level: LogLevel)
    fun onFinished(exitCode: Int, wasCancelled: Boolean)
}

class HashcatProcessRunner(
    private val context: Context,
    private val assets: HashcatAssetManager
) {
    private val cancelled = AtomicBoolean(false)

    private fun commonPathArgs(): List<String> = listOf(
        "--profile-dir", assets.profileDir.absolutePath,
        "--cache-path", assets.cacheDir.absolutePath,
        "--plugins-dir", assets.nativeLibDir.absolutePath,
        "--potfile-path", assets.potfile.absolutePath
    )

    suspend fun queryDevices(): Pair<List<ComputeDevice>, List<String>> = withContext(Dispatchers.IO) {
        assets.ensureAssetsExtracted()
        val args = listOf("-I") + commonPathArgs()
        val lines = mutableListOf<String>()
        NativeHashcat.execute(
            args = args,
            sharedDir = assets.sharedDir.absolutePath,
            execPath = assets.binaryFile.absolutePath,
            homeDir = context.filesDir.absolutePath,
            tmpDir = context.cacheDir.absolutePath
        ) { line ->
            lines.add(line)
        }
        parseDevices(lines) to lines
    }

    suspend fun runBenchmark(
        modeIds: List<Int>,
        optimizedKernel: Boolean,
        backend: ComputeBackend,
        onLog: (String, LogLevel) -> Unit,
        onResult: (BenchmarkResult) -> Unit
    ) = withContext(Dispatchers.IO) {
        assets.ensureAssetsExtracted()
        cancelled.set(false)

        val knownModes = HashModeCatalog.loadModes(context).associateBy { it.id }

        for (modeId in modeIds) {
            if (cancelled.get()) break

            val args = buildList {
                add("-b")
                add("-m"); add(modeId.toString())
                add("--machine-readable")
                if (optimizedKernel) add("-O")
                when (backend) {
                    ComputeBackend.AUTO -> Unit
                    ComputeBackend.GPU_ONLY -> { add("-D"); add("2") }
                    ComputeBackend.CPU_ONLY -> { add("-D"); add("1") }
                }
                addAll(commonPathArgs())
            }
            onLog(formatCommandPreview(listOf("hashcat") + args), LogLevel.CMD)

            var currentModeId = modeId
            var lastDevice = "OpenCL Device"

            NativeHashcat.execute(
                args = args,
                sharedDir = assets.sharedDir.absolutePath,
                execPath = assets.binaryFile.absolutePath,
                homeDir = context.filesDir.absolutePath,
                tmpDir = context.cacheDir.absolutePath
            ) { line ->
                onLog(line, classifyLogLine(line))

                if (line.startsWith("* Device #") && line.contains(":")) {
                    lastDevice = line.substringAfter(':').substringBefore(',').trim()
                }
                // Machine-readable benchmark output:
                // <device_id>:<hash_mode>:<corespeed>:<memspeed>:<exec_msec>:<speed_hps>
                val mrMatch = Regex("^\\d+:(\\d+):\\d+:\\d+:[0-9.]+:(\\d+)$").find(line.trim())
                if (mrMatch != null) {
                    val mId = mrMatch.groupValues[1].toIntOrNull() ?: currentModeId
                    val hps = mrMatch.groupValues[2].toDoubleOrNull()
                    if (hps != null) {
                        val mName = knownModes[mId]?.name ?: "Mode $mId"
                        onResult(
                            BenchmarkResult(
                                modeId = mId,
                                modeName = mName,
                                speedHps = hps,
                                speedFormatted = formatHashrate(hps),
                                deviceSummary = lastDevice
                            )
                        )
                    }
                } else if (line.trimStart().startsWith("Speed.#")) {
                    val speedMatch = Regex(":\\s*([0-9.]+)\\s*(kH/s|MH/s|GH/s|H/s)").find(line)
                    if (speedMatch != null) {
                        val value = speedMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                        val unit = speedMatch.groupValues[2]
                        val mult = when (unit) {
                            "GH/s" -> 1_000_000_000.0
                            "MH/s" -> 1_000_000.0
                            "kH/s" -> 1_000.0
                            else -> 1.0
                        }
                        val hps = value * mult
                        onResult(
                            BenchmarkResult(
                                modeId = currentModeId,
                                modeName = knownModes[currentModeId]?.name ?: "Mode $currentModeId",
                                speedHps = hps,
                                speedFormatted = formatHashrate(hps),
                                deviceSummary = lastDevice
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun runAttack(config: AttackConfig, callbacks: HashcatCallbacks) = withContext(Dispatchers.IO) {
        assets.ensureAssetsExtracted { msg -> callbacks.onLog(msg, LogLevel.INFO) }
        cancelled.set(false)

        val targetsFile = assets.writeTargetHashFile(config.targetHashes)
        val sessionName = "fh_${UUID.randomUUID().toString().take(8)}"

        val fullCmd = buildAttackCommand(config, targetsFile.absolutePath, sessionName)
        callbacks.onLog(formatCommandPreview(fullCmd), LogLevel.CMD)

        val args = fullCmd.drop(1) // Drop leading "hashcat" binary token
        val knownHashes = config.targetHashes
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (config.usernameIncluded && it.contains(':')) it.substringAfter(':') else it }
            .toSet()

        val startedAtMs = System.currentTimeMillis()
        val speedSamples = ArrayList<Float>(60)

        val exitCode = NativeHashcat.execute(
            args = args,
            sharedDir = assets.sharedDir.absolutePath,
            execPath = assets.binaryFile.absolutePath,
            homeDir = context.filesDir.absolutePath,
            tmpDir = context.cacheDir.absolutePath
        ) { line ->
            if (line.startsWith("STATUS\t")) {
                val parsed = parseMachineStatus(line, startedAtMs, speedSamples)
                callbacks.onTelemetry(parsed)
            } else {
                val cracked = parseCrackedOutputLine(line, knownHashes, config.modeId)
                if (cracked != null) {
                    callbacks.onCracked(cracked)
                    callbacks.onLog("CRACKED ${cracked.hash} -> ${cracked.plaintext}", LogLevel.CRACK)
                } else {
                    callbacks.onLog(line, classifyLogLine(line))
                }
            }
        }

        callbacks.onFinished(exitCode, cancelled.get())
    }

    fun buildAttackCommand(
        config: AttackConfig,
        targetsFilePath: String,
        sessionName: String = "felishash"
    ): List<String> = buildList {
        add("hashcat")
        add("--session"); add(sessionName)
        add("-m"); add(config.modeId.toString())
        add("-a"); add(config.attackMode.code.toString())
        add("-w"); add(config.workload.code.toString())
        add("--status")
        add("--status-timer=1")
        add("--machine-readable")

        if (config.optimizedKernel) add("-O")
        if (config.usernameIncluded) add("--username")
        if (config.ignorePotfile) add("--potfile-disable")

        when (config.backend) {
            ComputeBackend.AUTO -> Unit
            ComputeBackend.GPU_ONLY -> { add("-D"); add("2") }
            ComputeBackend.CPU_ONLY -> { add("-D"); add("1") }
        }

        if (config.customCharset1.isNotBlank()) {
            add("-1"); add(config.customCharset1.trim())
        }
        if (config.incrementMask && (config.attackMode == AttackMode.MASK || config.attackMode == AttackMode.HYBRID_WL_MASK || config.attackMode == AttackMode.HYBRID_MASK_WL)) {
            add("-i")
            add("--increment-min=${config.incrementMin.coerceAtLeast(1)}")
            add("--increment-max=${config.incrementMax.coerceAtLeast(config.incrementMin)}")
        }

        addAll(commonPathArgs())

        if (!config.rulePath.isNullOrBlank() && config.attackMode == AttackMode.STRAIGHT) {
            add("-r"); add(config.rulePath)
        }

        if (config.extraArgs.isNotBlank()) {
            config.extraArgs.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { add(it) }
        }

        add(targetsFilePath)

        val wl1 = config.wordlistPath ?: assets.defaultWordlistPath()
        when (config.attackMode) {
            AttackMode.STRAIGHT, AttackMode.ASSOCIATION -> add(wl1)
            AttackMode.COMBINATION -> {
                add(wl1)
                add(config.secondWordlistPath ?: wl1)
            }
            AttackMode.MASK -> add(config.maskPattern.ifBlank { "?l?l?l?l" })
            AttackMode.HYBRID_WL_MASK -> {
                add(wl1)
                add(config.maskPattern.ifBlank { "?d?d" })
            }
            AttackMode.HYBRID_MASK_WL -> {
                add(config.maskPattern.ifBlank { "?d?d" })
                add(wl1)
            }
        }
    }

    fun sendPauseToggle() {
        NativeHashcat.pause()
    }

    fun sendResume() {
        NativeHashcat.resume()
    }

    fun stopActive() {
        cancelled.set(true)
        NativeHashcat.quit()
    }

    fun formatCommandPreview(cmd: List<String>): String {
        return cmd.mapIndexed { idx, part ->
            if (idx == 0) "hashcat" else if (part.contains(' ')) "\"$part\"" else part
        }.joinToString(" ")
    }

    private fun parseDevices(lines: List<String>): List<ComputeDevice> {
        val devices = mutableListOf<ComputeDevice>()
        var currentId: Int? = null
        var name = ""
        var type = ""
        var vendor = ""
        var version = ""
        var processors = ""
        var clock = ""
        var mem = ""

        fun flush() {
            val id = currentId ?: return
            if (name.isNotBlank()) {
                devices += ComputeDevice(
                    id = id,
                    name = name,
                    type = type.ifBlank { "OpenCL" },
                    vendor = vendor.ifBlank { "Unknown" },
                    version = version.ifBlank { "OpenCL" },
                    processors = processors.ifBlank { "—" },
                    clockMhz = clock.ifBlank { "—" },
                    globalMemMb = mem.ifBlank { "—" },
                    isGpu = type.contains("GPU", ignoreCase = true)
                )
            }
        }

        for (raw in lines) {
            val line = raw.trim()
            val headerMatch = Regex("^Backend Device ID #(\\d+).*").find(line)
            if (headerMatch != null) {
                flush()
                currentId = headerMatch.groupValues[1].toIntOrNull()
                name = ""; type = ""; vendor = ""; version = ""; processors = ""; clock = ""; mem = ""
                continue
            }
            if (currentId == null) continue
            when {
                line.startsWith("Type") -> type = line.substringAfter(':').trim()
                line.startsWith("Vendor") && !line.startsWith("Vendor.ID") -> vendor = line.substringAfter(':').trim()
                line.startsWith("Name") -> name = line.substringAfter(':').trim()
                line.startsWith("Version") -> version = line.substringAfter(':').trim()
                line.startsWith("Processor(s)") -> processors = line.substringAfter(':').trim()
                line.startsWith("Clock") -> clock = "${line.substringAfter(':').trim()} MHz"
                line.startsWith("Memory.Total") -> mem = line.substringAfter(':').trim()
            }
        }
        flush()
        return devices
    }

    private fun parseMachineStatus(
        line: String,
        startedAtMs: Long,
        speedSamples: MutableList<Float>
    ): LiveTelemetry {
        val tokens = line.split('\t')
        var statusCode = 0
        var speedTotal = 0.0
        var execMs = 0.0
        var progressDone = 0L
        var progressTotal = 0L
        var recHash = 0
        var totHash = 0
        var recSalt = 0
        var totSalt = 0
        var rejected = 0L
        var util = -1
        var temp = -1

        var i = 0
        while (i < tokens.size) {
            when (tokens[i]) {
                "STATUS" -> {
                    statusCode = tokens.getOrNull(i + 1)?.toIntOrNull() ?: 0
                    i += 2
                }
                "SPEED" -> {
                    val v = tokens.getOrNull(i + 1)?.toDoubleOrNull() ?: 0.0
                    val ms = tokens.getOrNull(i + 2)?.toDoubleOrNull() ?: 1000.0
                    speedTotal = if (ms > 0) v * (1000.0 / ms) else v
                    i += 3
                }
                "EXEC_RUNTIME" -> {
                    execMs = tokens.getOrNull(i + 1)?.toDoubleOrNull() ?: 0.0
                    i += 2
                }
                "PROGRESS" -> {
                    progressDone = tokens.getOrNull(i + 1)?.toLongOrNull() ?: 0L
                    progressTotal = tokens.getOrNull(i + 2)?.toLongOrNull() ?: 0L
                    i += 3
                }
                "RECHASH" -> {
                    recHash = tokens.getOrNull(i + 1)?.toIntOrNull() ?: 0
                    totHash = tokens.getOrNull(i + 2)?.toIntOrNull() ?: 0
                    i += 3
                }
                "RECSALT" -> {
                    recSalt = tokens.getOrNull(i + 1)?.toIntOrNull() ?: 0
                    totSalt = tokens.getOrNull(i + 2)?.toIntOrNull() ?: 0
                    i += 3
                }
                "REJECTED" -> {
                    rejected = tokens.getOrNull(i + 1)?.toLongOrNull() ?: 0L
                    i += 2
                }
                "UTIL" -> {
                    util = tokens.getOrNull(i + 1)?.toIntOrNull() ?: -1
                    i += 2
                }
                "TEMP" -> {
                    temp = tokens.getOrNull(i + 1)?.toIntOrNull() ?: -1
                    i += 2
                }
                else -> i += 1
            }
        }

        if (speedSamples.size >= 40) speedSamples.removeAt(0)
        speedSamples.add(speedTotal.toFloat())

        val pct = if (progressTotal > 0L) (progressDone.toDouble() / progressTotal.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
        val etaText = if (speedTotal > 0.0 && progressTotal > progressDone) {
            val remSec = ((progressTotal - progressDone).toDouble() / speedTotal).toLong()
            formatDuration(remSec * 1000L)
        } else {
            "—"
        }

        val statusLabel = when (statusCode) {
            2 -> "Initializing"
            3 -> "Running"
            4 -> "Paused"
            5 -> "Exhausted"
            6 -> "Cracked"
            7 -> "Aborted"
            8 -> "Quit"
            9 -> "Bypass"
            else -> "Active ($statusCode)"
        }

        return LiveTelemetry(
            statusCode = statusCode,
            statusText = statusLabel,
            speedHps = speedTotal,
            speedHistory = speedSamples.toList(),
            progressDone = progressDone,
            progressTotal = progressTotal,
            progressPercent = pct,
            recoveredHashes = recHash,
            totalHashes = totHash,
            recoveredSalts = recSalt,
            totalSalts = totSalt,
            rejectedCount = rejected,
            gpuUtilPercent = util,
            tempCelsius = temp,
            execRuntimeMs = execMs,
            etaText = etaText,
            startedAtMs = startedAtMs,
            elapsedMs = System.currentTimeMillis() - startedAtMs
        )
    }

    private fun parseCrackedOutputLine(
        line: String,
        knownHashes: Set<String>,
        modeId: Int
    ): CrackedEntry? {
        val trimmed = line.trim()
        if (trimmed.isEmpty() ||
            trimmed.startsWith("INFO:") ||
            trimmed.startsWith("WARNING:") ||
            trimmed.startsWith("ERROR:") ||
            trimmed.startsWith("Session") ||
            trimmed.startsWith("Status") ||
            trimmed.startsWith("Hash.") ||
            trimmed.startsWith("Speed.") ||
            trimmed.startsWith("Progress") ||
            trimmed.startsWith("Started:") ||
            trimmed.startsWith("Stopped:") ||
            trimmed.startsWith("*") ||
            trimmed.startsWith("[")
        ) {
            return null
        }

        val colonIdx = trimmed.lastIndexOf(':')
        if (colonIdx <= 0) return null
        val maybeHash = trimmed.substring(0, colonIdx)
        val maybePlain = trimmed.substring(colonIdx + 1)

        if (knownHashes.contains(maybeHash) ||
            maybeHash.matches(Regex("^[0-9a-fA-F]{16,}$")) ||
            maybeHash.startsWith("\$") ||
            maybeHash.startsWith("WPA*")
        ) {
            return CrackedEntry(hash = maybeHash, plaintext = maybePlain, modeId = modeId)
        }
        return null
    }

    private fun classifyLogLine(line: String): LogLevel {
        val t = line.trimStart()
        return when {
            t.startsWith("ERROR") || t.contains("No devices found", ignoreCase = true) || t.contains("CL_") -> LogLevel.ERROR
            t.startsWith("WARNING") || (t.startsWith("INFO:") && t.contains("missing", ignoreCase = true)) -> LogLevel.WARN
            else -> LogLevel.INFO
        }
    }
}
