package com.llsl.viper4android.viper

import android.annotation.SuppressLint
import android.media.audiofx.AudioEffect
import android.os.Build
import com.llsl.viper4android.utils.FileLogger

/**
 * Detects which ViPER driver is actually installed instead of guessing
 * from the Android version. Guessing wrong meant every toggle dispatched
 * into a transport with nothing on the other end and silently did nothing:
 * an Android 15+ phone with the legacy RE module (or no RE-AIDL module)
 * was forced onto the AIDL control service, which does not exist there.
 */
@SuppressLint("PrivateApi")
object DriverProbe {
    // sleek.4: probing did ServiceManager reflection + queryEffects() IPC
    // on EVERY slider tick (main thread) — UI freaking/jank while dragging.
    // Cache the probe briefly; a module flash needs a reboot anyway.
    private const val CACHE_MS = 3_000L
    @Volatile private var cachedAt = 0L
    @Volatile private var cachedControl = false
    @Volatile private var cachedUuids: Set<String> = emptySet()

    private fun refreshIfStale() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - cachedAt < CACHE_MS) return
        synchronized(this) {
            if (now - cachedAt < CACHE_MS) return
            cachedControl = probeControl()
            cachedUuids = probeUuids()
            cachedAt = now
        }
    }

    /** RE-AIDL module registers this binder service. Definitive AIDL signal. */
    fun controlServicePresent(): Boolean {
        refreshIfStale()
        return cachedControl
    }

    private fun probeControl(): Boolean =
        runCatching {
            val binder =
                Class
                    .forName("android.os.ServiceManager")
                    .getMethod("getService", String::class.java)
                    .invoke(null, "viper.control")
            binder != null
        }.getOrDefault(false)

    /** Effect UUIDs the audio HAL actually advertises.
     *  sleek.4: descriptor.uuid is the IMPLEMENTATION uuid (90380da3…
     *  for both families); the family lives in descriptor.type
     *  (ec7178ec… legacy / 7261676f… AIDL). Mapping only .uuid meant
     *  the AIDL type check could never be true. Include both. */
    fun advertisedEffectUuids(): Set<String> {
        refreshIfStale()
        return cachedUuids
    }

    private fun probeUuids(): Set<String> =
        runCatching {
            AudioEffect.queryEffects()
                .flatMap { listOf(it.type.toString(), it.uuid.toString()) }
                .toSet()
        }.getOrDefault(emptySet())

    /**
     * sleek.3: transport and effect type are DIFFERENT questions and
     * conflating them made every toggle a silent no-op on RE-AIDL
     * installs without the viper.control binder: params were dispatched
     * to a service that does not exist instead of to the AudioEffect
     * the HAL actually advertises.
     *
     * - Control transport (binder) only when viper.control exists.
     * - AIDL effect type UUID when the HAL advertises it (or control
     *   service exists); otherwise legacy type UUID.
     * - Module guidance family falls back to the HAL heuristic only
     *   when no driver is present at all.
     */
    fun useControlTransport(): Boolean = controlServicePresent()

    fun useAidlTypeUuid(): Boolean {
        if (controlServicePresent()) return true
        val uuids = advertisedEffectUuids()
        val aidl = ViperEffect.EFFECT_TYPE_UUID_AIDL.toString() in uuids
        val legacy = ViperEffect.EFFECT_TYPE_UUID.toString() in uuids ||
            ViperEffect.EFFECT_UUID.toString() in uuids
        return aidl && !legacy
    }

    /** For module-matching guidance / settings label only. */
    fun guidanceAidlFamily(): Boolean {
        if (driverPresent()) return useAidlTypeUuid() || controlServicePresent()
        if (Build.VERSION.SDK_INT < 35) return false
        return runCatching {
            val services =
                Class
                    .forName("android.os.ServiceManager")
                    .getDeclaredMethod("listServices")
                    .invoke(null) as? Array<*>
            "android.hardware.audio.effect.IFactory/default" in services.orEmpty()
        }.getOrDefault(false)
    }

    @Deprecated("Use useControlTransport/useAidlTypeUuid", ReplaceWith("useControlTransport()"))
    fun useAidlTransport(): Boolean = useControlTransport()

    fun driverPresent(): Boolean =
        controlServicePresent() ||
            advertisedEffectUuids().any {
                it == ViperEffect.EFFECT_TYPE_UUID.toString() ||
                    it == ViperEffect.EFFECT_TYPE_UUID_AIDL.toString() ||
                    it == ViperEffect.EFFECT_UUID.toString()
            }
}
