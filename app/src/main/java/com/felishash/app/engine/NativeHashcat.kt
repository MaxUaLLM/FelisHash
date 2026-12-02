package com.felishash.app.engine

import java.io.ByteArrayOutputStream

fun interface OutputChunkCallback {
    fun onOutputBytes(chunk: ByteArray)
}

object NativeHashcat {
    @Volatile
    private var loaded = false

    @Synchronized
    fun ensureLoaded() {
        if (loaded) return
        // Pre-load vendor OpenCL inside the app's classloader/sphal namespace when exposed
        runCatching { System.loadLibrary("OpenCL") }
        runCatching { System.loadLibrary("hc_lzma") }
        System.loadLibrary("hashcat")
        System.loadLibrary("felishash_jni")
        loaded = true
    }

    fun execute(
        args: List<String>,
        sharedDir: String,
        execPath: String,
        homeDir: String,
        tmpDir: String,
        onLine: (String) -> Unit
    ): Int {
        ensureLoaded()
        val lineBuf = ByteArrayOutputStream(256)

        fun flushLine() {
            if (lineBuf.size() > 0) {
                val str = String(lineBuf.toByteArray(), Charsets.UTF_8)
                lineBuf.reset()
                onLine(str)
            }
        }

        val callback = OutputChunkCallback { chunk ->
            for (b in chunk) {
                if (b == '\n'.code.toByte() || b == '\r'.code.toByte()) {
                    flushLine()
                } else {
                    lineBuf.write(b.toInt() and 0xFF)
                }
            }
        }

        val argv = (listOf("hashcat") + args).toTypedArray()
        val rc = nativeRun(argv, sharedDir, execPath, homeDir, tmpDir, callback)
        flushLine()
        return rc
    }

    fun pause() {
        if (loaded) nativePause()
    }

    fun resume() {
        if (loaded) nativeResume()
    }

    fun quit() {
        if (loaded) nativeQuit()
    }

    @JvmStatic
    external fun nativeRun(
        args: Array<String>,
        sharedDir: String,
        execPath: String,
        homeDir: String,
        tmpDir: String,
        callback: OutputChunkCallback
    ): Int

    @JvmStatic
    external fun nativePause()

    @JvmStatic
    external fun nativeResume()

    @JvmStatic
    external fun nativeQuit()
}
