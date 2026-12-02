package com.felishash.app.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader

data class HashMode(
    val id: Int,
    val name: String,
    val category: String,
    val recipe: String,
    val stHash: String,
    val stPass: String
)

data class HashGuess(
    val modeId: Int,
    val reason: String,
    val confidence: Float
)

object HashModeCatalog {
    @Volatile
    private var cachedModes: List<HashMode>? = null

    val popularIds = listOf(0, 100, 1400, 1700, 1000, 3200, 22000, 1800, 500, 2500, 13100, 18200, 2100, 5600, 14000)

    suspend fun loadModes(context: Context): List<HashMode> {
        cachedModes?.let { return it }
        return withContext(Dispatchers.IO) {
            cachedModes?.let { return@withContext it }
            val jsonText = context.assets.open("hash_modes.json").use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }
            val arr = JSONArray(jsonText)
            val list = ArrayList<HashMode>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    HashMode(
                        id = obj.getInt("id"),
                        name = obj.getString("name"),
                        category = obj.optString("category", "Other"),
                        recipe = obj.optString("recipe", ""),
                        stHash = obj.optString("stHash", ""),
                        stPass = obj.optString("stPass", "")
                    )
                )
            }
            cachedModes = list
            list
        }
    }

    fun detectLikelyModes(rawInput: String): List<HashGuess> {
        val sample = rawInput
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?: return emptyList()

        val candidate = if (sample.contains(':') && !sample.startsWith("$") && !sample.startsWith("WPA*")) {
            sample.substringAfter(':').trim()
        } else {
            sample
        }

        val guesses = mutableListOf<HashGuess>()
        val lower = candidate.lowercase()

        when {
            candidate.startsWith("WPA*01*") || candidate.startsWith("WPA*02*") -> {
                guesses += HashGuess(22000, "WPA-PBKDF2-PMKID+EAPOL", 0.99f)
            }
            candidate.startsWith("\$2a\$") || candidate.startsWith("\$2b\$") || candidate.startsWith("\$2y\$") -> {
                guesses += HashGuess(3200, "bcrypt OpenBSD (\$2a/\$2b/\$2y\$)", 0.98f)
            }
            candidate.startsWith("\$6\$") -> {
                guesses += HashGuess(1800, "sha512crypt Linux shadow (\$6\$)", 0.98f)
            }
            candidate.startsWith("\$5\$") -> {
                guesses += HashGuess(7400, "sha256crypt Linux shadow (\$5\$)", 0.98f)
            }
            candidate.startsWith("\$1\$") -> {
                guesses += HashGuess(500, "md5crypt Unix (\$1\$)", 0.98f)
            }
            candidate.startsWith("\$apr1\$") -> {
                guesses += HashGuess(1600, "Apache \$apr1\$ MD5", 0.98f)
            }
            candidate.startsWith("\$argon2") -> {
                guesses += HashGuess(34000, "Argon2", 0.97f)
            }
            candidate.startsWith("\$krb5tgs\$") -> {
                guesses += HashGuess(13100, "Kerberos 5 TGS-REP", 0.97f)
            }
            candidate.startsWith("\$krb5asrep\$") -> {
                guesses += HashGuess(18200, "Kerberos 5 AS-REP", 0.97f)
            }
            candidate.startsWith("\$DCC2\$") -> {
                guesses += HashGuess(2100, "Domain Cached Credentials 2", 0.96f)
            }
            candidate.startsWith("\$P\$") || candidate.startsWith("\$H\$") -> {
                guesses += HashGuess(400, "phpass / WordPress MD5", 0.95f)
            }
            candidate.startsWith("*") && candidate.length == 41 && lower.drop(1).all { it in '0'..'9' || it in 'a'..'f' } -> {
                guesses += HashGuess(300, "MySQL4.1/MySQL5 (*40-hex)", 0.95f)
            }
            lower.matches(Regex("^[0-9a-f]{32}$")) -> {
                guesses += HashGuess(0, "32-char hex -> MD5", 0.90f)
                guesses += HashGuess(1000, "32-char hex -> NTLM", 0.72f)
                guesses += HashGuess(900, "32-char hex -> MD4", 0.55f)
            }
            lower.matches(Regex("^[0-9a-f]{40}$")) -> {
                guesses += HashGuess(100, "40-char hex -> SHA1", 0.92f)
                guesses += HashGuess(6000, "40-char hex -> RIPEMD-160", 0.55f)
            }
            lower.matches(Regex("^[0-9a-f]{64}$")) -> {
                guesses += HashGuess(1400, "64-char hex -> SHA2-256", 0.93f)
                guesses += HashGuess(17400, "64-char hex -> SHA3-256", 0.60f)
                guesses += HashGuess(14000, "64-char hex -> DES/HMAC or Blake2s", 0.45f)
            }
            lower.matches(Regex("^[0-9a-f]{96}$")) -> {
                guesses += HashGuess(10800, "96-char hex -> SHA2-384", 0.92f)
            }
            lower.matches(Regex("^[0-9a-f]{128}$")) -> {
                guesses += HashGuess(1700, "128-char hex -> SHA2-512", 0.92f)
                guesses += HashGuess(17600, "128-char hex -> SHA3-512", 0.60f)
                guesses += HashGuess(6100, "128-char hex -> Whirlpool", 0.50f)
            }
            lower.matches(Regex("^[0-9a-f]{16}$")) -> {
                guesses += HashGuess(200, "16-char hex -> MySQL323", 0.80f)
            }
            candidate.matches(Regex("^\\\$pkzip2\\\$.*", RegexOption.IGNORE_CASE)) -> {
                guesses += HashGuess(17200, "PKZIP (Compressed)", 0.95f)
            }
            candidate.matches(Regex("^\\\$zip2\\\$.*", RegexOption.IGNORE_CASE)) -> {
                guesses += HashGuess(13600, "WinZip", 0.95f)
            }
        }
        return guesses
    }
}
