# SleekViper driver module

SleekViper (app) needs ONE DSP driver module. It is now in Sleek Hub:
update Hub to v0.4.2+, tap **SleekViper → Extra downloads**.

- **Driver module — AIDL v2.1.2** (`sleekviper-driver-aidl-v2.1.2.zip`,
  SHA-256 `d32e5b4de92c2ffb5fef87308851ac1f9e931df0376ed00a2da4915ba133070e`)
  for Android 15+ AIDL audio HAL.
- **Driver module — Legacy HIDL v2.1.2** (`sleekviper-driver-legacy-v2.1.2.zip`,
  SHA-256 `f1d7f46cf75af6070992ca9882b47ff78bc805f463b05318c40b2d26d89ca888`)
  for legacy HIDL audio HAL.

Flash ONE only in Magisk/SleekGisk (Modules → Install from storage), reboot,
open SleekViper and check Driver status. Never flash both. Each installer
aborts itself on the wrong HAL family (AIDL checks for the
`android.hardware.audio.effect.IFactory` service; legacy aborts if it is
present), so a wrong pick fails clean instead of installing.

Upstream: likelikeslike/ViPERFX_RE v2.1.2 (GPL-3.0). DSP binaries and
install/boot scripts are unmodified; only `module.prop` name/description
say SleekViper, and module id/version/updateJson stay upstream so updates
and conflict detection keep working. Packaged by Cali.

Risk, plainly: wrong family or mixing families can crash audio or bootloop.
Recover with Magisk safe mode / disabling the module. One module per boot.
