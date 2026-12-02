# FelisHash

[![Android CI](https://github.com/MaxUaLLM/FelisHash/actions/workflows/android-ci.yml/badge.svg)](https://github.com/MaxUaLLM/FelisHash/actions/workflows/android-ci.yml)
![Platform](https://img.shields.io/badge/Android-9%20--%2016%20%28arm64--v8a%29-2CE6D2?style=flat-square)
![OpenCL](https://img.shields.io/badge/GPU-OpenCL%20Compute-FF9F2E?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-39E59D?style=flat-square)

**FelisHash** is an Android GUI wrapper and hardware-accelerated OpenCL GPU compute frontend for [`hashcat`](https://github.com/hashcat/hashcat) (`v8.1.0`), built with Jetpack Compose and **Material 3** styling.

> [!IMPORTANT]
> Intended strictly for authorized security auditing, penetration testing, password recovery on your own data, and mobile GPU compute benchmarking.

---

## Highlights

- **Direct Mobile OpenCL GPU Compute**: Runs `libhashcat.so` in-process via a dedicated JNI bridge ([`felishash_jni.c`](native/felishash_jni.c)) inside Android's `classloader-namespace` with `<uses-native-library android:name="libOpenCL.so" />`, giving MediaTek Mali and Qualcomm Adreno devices native vendor OpenCL access without root.
- **Universal `arm64-v8a` & 16 KB Page Support**: Compiled cleanly with `-march=armv8-a` and `16 KB` (`0x4000`) ELF alignment across `libhashcat.so`, `libhc_lzma.so`, `libfelishash_jni.so`, and all bundled plugins for Android 9 through Android 16+.
- **Full 788 Hash Modes**: Searchable catalog across all compiled `libhc_mod_*.so` plugins, plus smart regex hash auto-detection (`MD5`, `SHA1`, `SHA2-256`, `NTLM`, `bcrypt`, Linux shadow `$1$/$5$/$6$`, `WPA*02*`, Kerberos, etc.) and one-tap built-in sample testing.
- **All Attack Strategies**:
  - Dictionary (`-a 0`) with 28 bundled `.rule` files + custom `.rule`/wordlist import via Storage Access Framework (SAF)
  - Combinator (`-a 1`)
  - Mask / Brute-force (`-a 3`) with interactive token builder (`?l ?u ?d ?s ?a ?1`), bundled `.hcmask` presets, and incremental length sliders (`-i`)
  - Hybrid Wordlist+Mask (`-a 6`), Mask+Wordlist (`-a 7`), and Association (`-a 9`)
- **Expressive Telemetry & Background Execution**:
  - Live throughput readout (`tnum`), GPU sparkline chart, animated wavy progress bar, ETA, and foreground `dataSync` service with `WAKE_LOCK` + notification Pause/Stop controls.
  - Persistent **Cracked Vault** (`hashcat.potfile`) with quick copy & export, plus **GPU Lab** hardware inspector and comparative benchmark bars.

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/forge-cracked.png" width="260" alt="FelisHash Forge Cracked" />
  <img src="docs/screenshots/vault.png" width="260" alt="FelisHash Vault" />
  <img src="docs/screenshots/gpu-lab.png" width="260" alt="FelisHash GPU Lab Benchmark" />
</p>

---

## Verified Hardware Benchmark (Redmi / `Mali-G52 r1p0`, OpenCL 2.1)

Measured directly inside FelisHash (`-O` optimized OpenCL kernels on Android 11, `21061119DG`):

| Hash Mode | Algorithm | Throughput |
|---|---|---|
| `-m 0` | MD5 | **207.65 MH/s** |
| `-m 100` | SHA1 | **33.66 MH/s** |
| `-m 1400` | SHA2-256 | **23.42 MH/s** |

---

## Download

Grab pre-built APKs from the [**Releases**](https://github.com/MaxUaLLM/FelisHash/releases) page and install `FelisHash-v1.0.0-arm64-v8a.apk` on any `arm64-v8a` Android 9+ device.

---

## Building from Source

Native `arm64-v8a` binaries, 788 plugins, and compressed runtime assets (`assets/hashcat_shared.zip`) are already packaged in the repository so you can build the APK immediately:

```bash
git clone https://github.com/MaxUaLLM/FelisHash.git
cd FelisHash
./gradlew assembleDebug
```

Optional release signing uses `keystore.properties` in the project root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`).

Our upstream `hashcat` NDK/OpenCL compatibility patches (including the Mali-G52 `gpu_decompress` fix, `HASHCAT_EXEC_PATH`/`HASHCAT_SHARED_DIR` Android sandbox support, `libhc_lzma.so` isolation, and multi-run `hc_once_t` reset) are included in [`patches/hashcat-android-ndk.patch`](patches/hashcat-android-ndk.patch).

---

## Credits

- Powered by [`hashcat`](https://github.com/hashcat/hashcat) (MIT License)
- Built with Kotlin, Jetpack Compose, and Material 3
