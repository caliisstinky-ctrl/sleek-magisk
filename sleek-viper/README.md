# SleekViper

Clean Kitsune companion for ViPER sound tuning, by Cali.

- Home: master status, active preset, ViPER app detection, module-match summary
- EQ: 10-band sliders (-12..+12 dB), 8 one-tap presets, copy/share preset
- Effects: one card per effect (Bass, Clarity, Surround, Imager, Reverb,
  Compressor, Limiter, Tube) with toggle + amount, saved instantly
- Module: exact matching table (RE-AIDL app <-> RE-AIDL module,
  legacy app <-> legacy module, never mix families), installed-app check,
  root module list check (read-only), open SleekGisk/Magisk, pick module zip
- Settings: only real options, reset to Flat
- Modern Minimal Kitsune theme: true black, lavender, hairlines, Poppins Regular
- No INTERNET permission

Original UI/code. Upstream ViPER4Android DSP/app is its authors' work
(GPL-3.0); SleekViper does not bundle it — install the matching ViPER app +
Magisk/SleekGisk module, reboot, then tune.

## Build
`./build.sh` (Android SDK build-tools 34 + JDK 17; setup.sh fetches Poppins).
