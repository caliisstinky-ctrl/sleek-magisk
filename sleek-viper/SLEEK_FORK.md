# SleekViper — full fork

Full fork of ViPER4Android (likelikeslike/ViPER4Android, GPL-3.0, upstream
2.1.2) by Cali. Real DSP controls, not the companion profile layer.

## Sleek changes
- Modern Minimal Kitsune theme: AMOLED true black, surface #050508,
  lavender #A78BFA primary, pink #FF4FD8 tertiary, hairline outlines,
  Poppins Regular everywhere, radius 8/12/16/24/28 shapes.
- Dynamic color off by default and dark forced, so Monet no longer
  overrides the Sleek theme.
- Kitsune fox launcher icon (adaptive + monochrome), app label SleekViper,
  top bar black with lavender actions and 狐 KITSUNE subtitle.
- Settings: new "Module matching" section — required module family
  (RE-AIDL vs legacy, from detected HAL), driver installed/version,
  install via Magisk/SleekGisk then reboot, never mix AIDL + legacy.
- Version 2.1.2-sleek.1 (2121), package kept com.llsl.viper4android so
  module/priv-app/effect-panel matching still works. Signing differs from
  upstream, so uninstall upstream ViPER first (export presets first).

## Build note
Upstream targets compileSdk 37.1 / AGP 9.5.3 / Gradle 9.9.3. Local SDK is
android-34, so toolchain is pinned to Gradle 8.7 / AGP 8.5.2 / Kotlin
2.0.20 / Compose BOM 2024.09.02, compile+target 34, API-35 constant
inlined. Restore upstream versions when SDK 37 is available.

## Module matching
- AIDL HAL (Android 14+): ViPERFX RE-AIDL module.
- Legacy HAL: ViPERFX RE module.
- Flash in Magisk/SleekGisk, reboot, open SleekViper, check Settings ->
  Module matching + Driver status.
