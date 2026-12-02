package com.felishash.app.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.felishash.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

data class BundledPresetFile(
    val name: String,
    val path: String,
    val sizeBytes: Long
)

class HashcatAssetManager(private val context: Context) {
    val sharedDir: File = File(context.filesDir, "hashcat")
    val profileDir: File = File(sharedDir, "profile")
    val cacheDir: File = File(sharedDir, "cache")
    val wordlistsDir: File = File(sharedDir, "wordlists")
    val workDir: File = File(sharedDir, "work")
    val potfile: File = File(profileDir, "hashcat.potfile")
    val nativeLibDir: File = File(context.applicationInfo.nativeLibraryDir)
    val binaryFile: File = File(nativeLibDir, "libhashcat_bin.so")

    private val versionMarker = File(sharedDir, ".extracted_v${BuildConfig.VERSION_CODE}_${BuildConfig.VERSION_NAME}")

    suspend fun ensureAssetsExtracted(onProgress: ((String) -> Unit)? = null) = withContext(Dispatchers.IO) {
        profileDir.mkdirs()
        cacheDir.mkdirs()
        wordlistsDir.mkdirs()
        workDir.mkdirs()

        val starterTarget = File(wordlistsDir, "starter_wordlist.txt")
        if (!starterTarget.exists()) {
            onProgress?.invoke("Copying starter wordlist...")
            context.assets.open("starter_wordlist.txt").use { input ->
                FileOutputStream(starterTarget).use { output ->
                    input.copyTo(output)
                }
            }
        }

        val openClReady = File(sharedDir, "OpenCL/shared.cl").exists()
        val hcstatReady = File(sharedDir, "hashcat.hcstat2").exists()
        if (versionMarker.exists() && openClReady && hcstatReady) {
            return@withContext
        }

        onProgress?.invoke("Unpacking hashcat OpenCL kernels & rules...")
        val buffer = ByteArray(32 * 1024)
        context.assets.open("hashcat_shared.zip").use { raw ->
            ZipInputStream(BufferedInputStream(raw)).use { zis ->
                val canonicalRoot = sharedDir.canonicalPath + File.separator
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val outFile = File(sharedDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(canonicalRoot)) {
                        throw SecurityException("Invalid zip entry: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            while (true) {
                                val read = zis.read(buffer)
                                if (read <= 0) break
                                fos.write(buffer, 0, read)
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }
        }

        sharedDir.listFiles { f -> f.name.startsWith(".extracted_v") }?.forEach { it.delete() }
        versionMarker.writeText("ok\n")
    }

    fun defaultWordlistPath(): String = File(wordlistsDir, "starter_wordlist.txt").absolutePath

    fun listWordlists(): List<BundledPresetFile> {
        val list = wordlistsDir.listFiles()?.filter { it.isFile }?.map {
            BundledPresetFile(it.name, it.absolutePath, it.length())
        } ?: emptyList()
        return list.sortedBy { it.name.lowercase() }
    }

    fun listRules(): List<BundledPresetFile> {
        val rulesDir = File(sharedDir, "rules")
        if (!rulesDir.exists()) return emptyList()
        return rulesDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".rule") }
            ?.sortedBy { it.name.lowercase() }
            ?.map { BundledPresetFile(it.name, it.absolutePath, it.length()) }
            ?: emptyList()
    }

    fun listMasks(): List<BundledPresetFile> {
        val masksDir = File(sharedDir, "masks")
        if (!masksDir.exists()) return emptyList()
        return masksDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".hcmask") }
            ?.sortedBy { it.name.lowercase() }
            ?.map { BundledPresetFile(it.name, it.absolutePath, it.length()) }
            ?: emptyList()
    }

    suspend fun importUserFile(uri: Uri, targetSubdir: File, fallbackName: String): BundledPresetFile =
        withContext(Dispatchers.IO) {
            targetSubdir.mkdirs()
            val resolvedName = resolveDisplayName(uri) ?: fallbackName
            val sanitized = resolvedName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val dest = File(targetSubdir, sanitized)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("Cannot open selected file")
            BundledPresetFile(sanitized, dest.absolutePath, dest.length())
        }

    fun readPotfileEntries(): List<CrackedEntry> {
        if (!potfile.exists()) return emptyList()
        return potfile.readLines(Charsets.UTF_8)
            .mapNotNull { line ->
                val idx = line.lastIndexOf(':')
                if (idx <= 0 || idx >= line.length) null
                else CrackedEntry(
                    hash = line.substring(0, idx),
                    plaintext = line.substring(idx + 1)
                )
            }
            .reversed()
    }

    fun clearPotfile() {
        if (potfile.exists()) potfile.delete()
    }

    fun clearKernelCache(): Long {
        val freed = directorySizeBytes(cacheDir) + directorySizeBytes(File(profileDir, "kernels"))
        cacheDir.deleteRecursively()
        cacheDir.mkdirs()
        File(profileDir, "kernels").deleteRecursively()
        return freed
    }

    fun kernelCacheBytes(): Long {
        return directorySizeBytes(cacheDir) + directorySizeBytes(File(profileDir, "kernels"))
    }

    fun writeTargetHashFile(content: String): File {
        workDir.mkdirs()
        val f = File(workDir, "targets.txt")
        f.writeText(content.trimEnd() + "\n", Charsets.UTF_8)
        return f
    }

    private fun resolveDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
