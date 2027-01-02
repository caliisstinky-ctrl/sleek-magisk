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
Upstream targets compileSdk 37.1 / AGP 9.5.3 / Gradle 9.9.3. Built on VPS with SDK 37.1 / JDK 25, upstream toolchain restored.
Local Gradle daemon cannot connect in this cell; VPS build is the route.

## Module matching
- AIDL HAL (Android 14+): ViPERFX RE-AIDL module.
- Legacy HAL: ViPERFX RE module.
- Flash in Magisk/SleekGisk, reboot, open SleekViper, check Settings ->
  Module matching + Driver status.

## 2.1.2-sleek.2 (2122) — toggles fix
- DriverProbe detects installed driver (viper.control binder, then
  advertised effect UUIDs) instead of guessing AIDL from Android version;
  wrong-family guess made every toggle a silent no-op.
- Global mode default on, visible Master switch, driver-not-detected
  banner, transport initialized in Service.onCreate.

## 2.1.2-sleek.3 (2123) — toggles/EQ/boost + module brick review
- Root cause: transport vs effect-type conflated. RE-AIDL HAL without
  viper.control binder dispatched every toggle to a nonexistent service.
  Now: binder transport only if viper.control exists; AIDL type UUID
  if HAL advertises it; fallback to other UUID on create failure;
  fresh re-probe on every dispatch (no stale lazy cache); setParam
  creates+enables global effect before dispatch; reopen with master
  persisted ON re-applies full state; global mode default true in
  service before config loads.
- EQ tuner already existed (10/15/25/31-band, +-12 dB, presets);
  kept. Volume: output + L/R gain range 2x(+6dB) -> 4x(+12dB);
  one-tap Boost 0/+6/+10/+12 dB in Master Limiter (limiter -> 0dB).
  Start low: +12 can clip/hurt; driver may clamp internally.
- Brick review: app APK cannot brick. Risk is the audio module:
  wrong family (RE vs RE-AIDL), mixing both, or HAL/SELinux mismatch
  can bootloop/crash audio. Recoverable: Magisk safe mode / disable
  module, one module per boot (SleekGisk guard), never mix families.
  No module zip in workspace to audit scripts directly.
- Built on VPS (SDK 37.1/JDK 25), same signer, installs-over sleek.2.
  Not device-tested yet: Master on, EQ on, drag a band / tap +6 dB
  Boost, confirm audible change. If driver banner shows, flash the
  matching module family first and reboot.

## Driver module in Hub (Jan 2, 2027)
- SleekViper Driver AIDL + Legacy HIDL v2.1.2 zips (upstream ViPERFX_RE
  v2.1.2, binaries/scripts unmodified, Sleek name in module.prop) hosted at
  murder.pics/hub/modules/, listed as extraDownloads under SleekViper in
  the Hub catalog. Hub v0.4.2 shows Extra downloads buttons in the app
  sheet (SHA-checked, saved to Downloads, never auto-flashed).
- See DRIVER_MODULE.md for which one / hashes / recovery.

## 2.1.2-sleek.4 (2124) — toggles actually reach audio + UI stability
Video (Jan 2): Master on, Playback Gain on, strength dragged to 1.9x —
no audible change; section expanded/collapsed by itself at the end.
- Global/per-session arbitration: global (session 0) alone is silently
  ignored on this ROM; per-session alone needs root session
  discovery. Both effects are now created + param-synced, per-session
  enabled while a music session exists, global otherwise. No double DSP.
- AudioEffect priority 0 -> 100 (ROM EQ panel was winning control;
  setEnabled/setParameter silently ignored), enabled-mismatch logged,
  set() with no live effect logged instead of silently lost.
- DriverProbe: descriptor.type included (implementation uuid is the
  same for both families, AIDL check could never pass); probe cached
  3s instead of ServiceManager reflection + queryEffects() IPC on
  every slider tick on the UI thread.
- Param dispatch moved off UI thread, coalesced latest-per-param.
- UI freaking: removed AnimatedContent(editing)+animateItem(spring)
  from every card (placement animation fought expand/collapse);
  expanded state keyed by section title; expand tap target is
  icon+title only (Switch no longer inside the clickable row);
  slider no longer overwritten by stale external value mid-drag.
- Legacy HIDL driver confirmed installed on the test Pixel 6
  (AIDL zip aborted clean, legacy flashed). Test: play music, Master
  on, EQ/Playback Gain toggle + drag — audible change; section stays
  put. Not device-tested by Muse.
