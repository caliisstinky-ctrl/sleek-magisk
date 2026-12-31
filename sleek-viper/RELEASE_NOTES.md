# SleekViper release notes

## 2.1.2-sleek.1 — FULL FORK (2026-12-31)
- Real ViPER DSP controls: full fork of ViPER4Android 2.1.2 (likelikeslike, GPL-3.0), not the companion profile layer.
- Modern Minimal Kitsune: AMOLED true black, lavender #A78BFA, pink accent, hairlines, Poppins Regular, fox icon, SleekViper label.
- Settings -> Module matching: required module family from detected HAL (RE-AIDL vs legacy), driver status, install via Magisk/SleekGisk then reboot, never mix AIDL + legacy.
- Package kept com.llsl.viper4android for module/effect-panel matching. Signer differs from upstream: uninstall upstream ViPER first (export presets first).
- Built release (R8 minified, 3.9 MB) on upstream toolchain compileSdk 37.1 / AGP 9.5.3 / Gradle 9.9.3.
- By Cali. GPL-3.0, upstream credit retained.

## 0.1.0 companion (superseded)
- Kitsune companion EQ/effects/module-matching layer. Replaced by full fork above.
