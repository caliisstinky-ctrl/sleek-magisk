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
    /** RE-AIDL module registers this binder service. Definitive AIDL signal. */
    fun controlServicePresent(): Boolean =
        runCatching {
            val binder =
                Class
                    .forName("android.os.ServiceManager")
                    .getMethod("getService", String::class.java)
                    .invoke(null, "viper.control")
            binder != null
        }.getOrDefault(false)

    /** Effect UUIDs the audio HAL actually advertises. */
    fun advertisedEffectUuids(): Set<String> =
        runCatching {
            AudioEffect.queryEffects().map { it.uuid.toString() }.toSet()
        }.getOrDefault(emptySet())

    /**
     * true = AIDL transport, false = legacy HIDL effect transport.
     * Reality first (control service, then advertised UUIDs); the old
     * SDK/HAL heuristic only when no driver is present at all, so the
     * module-matching guidance still names the right module family.
     */
    fun useAidlTransport(): Boolean {
        if (controlServicePresent()) {
            FileLogger.i("DriverProbe", "viper.control present -> AIDL transport")
            return true
        }
        val uuids = advertisedEffectUuids()
        val legacy = ViperEffect.EFFECT_TYPE_UUID.toString() in uuids ||
            ViperEffect.EFFECT_UUID.toString() in uuids
        val aidl = ViperEffect.EFFECT_TYPE_UUID_AIDL.toString() in uuids
        when {
            legacy && !aidl -> {
                FileLogger.i("DriverProbe", "legacy ViPER effect advertised -> legacy transport")
                return false
            }
            aidl && !legacy -> {
                FileLogger.i("DriverProbe", "AIDL ViPER effect advertised, no control service -> AIDL transport")
                return true
            }
            legacy && aidl -> {
                FileLogger.w("DriverProbe", "both ViPER families advertised; preferring legacy (no control service)")
                return false
            }
        }
        FileLogger.w("DriverProbe", "no ViPER driver detected; falling back to HAL heuristic")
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

    fun driverPresent(): Boolean =
        controlServicePresent() ||
            advertisedEffectUuids().any {
                it == ViperEffect.EFFECT_TYPE_UUID.toString() ||
                    it == ViperEffect.EFFECT_TYPE_UUID_AIDL.toString() ||
                    it == ViperEffect.EFFECT_UUID.toString()
            }
}
