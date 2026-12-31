# Sleek Magisk v0.3.3
Original companion redesign inspired by Magisk (topjohnwu, GPL-3.0, github.com/topjohnwu/Magisk). No Magisk code/assets copied; not a replacement for official Magisk (patching/policy/core settings stay there).
Sleek Violet AMOLED. Home root/Magisk detect, reboot options; Modules list/enable/disable/remove-flag/install ZIP via `magisk --install-module`; Superuser log view + honest policy note; Settings themes + confirm toggle.
No hide-root/DenyList/integrity/HMA/keybox bypass.
Build: ./build.sh -> ~/workspace/your_files/sleek-magisk-v0.3.3.apk (com.sleekmagisk.app, same key kept in project for installs-over).
QA: compile/apksigner/badging verified in build output. Untested on device; root actions need grant in official Magisk; module changes need reboot.
Su prompt: SuRequestActivity grant/deny once/always, 10s auto-deny, icon/name/uid, policy+log store, Settings toggle, test trigger in Superuser. Honest limit: companion cannot intercept other su calls; Magisk daemon owns interception/policy.
v0.2.0: fancy Magisk-mask color fade — animated gradient hero/orbs, icon-color extraction from installed Magisk (fallback teal/blue/violet/pink/orange/yellow palette), palette swatches, gradient primary/nav/su-grant, presets Magisk/Sleek/KernelSU-mono/APatch-green, fancy toggle in Settings. Fork UI plan: FORK_UI_PLAN.md. Cloned Magisk source NOT built (awaiting User go-ahead).

v0.3.0: Device root-method detection + grey incompatible, Repos bundled catalog Chinese->English, compatibility grey/warn, install ZIP confirm.
v0.3.1 audit fixes: SuRequestActivity exported=false + decide-once guard; module id validation/quoting; GKI from kernel string only (API31+ alone is not GKI); arch+root-method compat checked; su 30s/120s timeout; auto root-check once per process; fade pause/resume + executor shutdown; theme/palette index clamp; picker MIME + null/empty guards; catalog integrity/hide entries removed. Same signer/package, installs-over, no INTERNET/permissions. Untested on device.
v0.3.2 LambdaTest fixes (retained): su-error fake module gone (honest empty state), header palette/status overlap fixed, shared root state across tabs, root-only actions greyed "(needs root)" without root, Settings scroll preserved on theme/palette/fancy rebuild. Logic tests 11/11. Same signer/package, installs-over, zero permissions.

v0.3.3 hero fix: bounded 196dp hero (FadeView onMeasure cap + explicit height + head min-height); v0.3.2 wrap-content hero + match-parent fade filled whole screen on server emulator, hiding content/nav. Logic 12/12, same signer, zero permissions.

## v0.4.0 UI rescue (Dec 30, 2026)
User: "looks so bad" — audit agreed: rainbow-flood hero, giant empty cards,
stacked pill buttons, palette-dot blob, cramped pill nav.
Fix: compact 132dp violet-glass hero, Magisk mask fade as thin animated accent
strip only, pink heart tiny accent, full-width 52dp rows, reboot 2-col grid,
glyph+label bottom nav (icons only when narrow), hairline violet card strokes,
responsive rebuild on rotation, su popup de-rainbowed.
Theme picker (Settings, live preview swatches): Sleek Violet, Magisk Mask
Fade, AMOLED Pure, Material You Monet, Violet Glass, Sunset Mask, Dracula,
Nord, Catppuccin Mocha, Tokyo Night. Inspiration: Sleek/Delta + Alpha
(Material You managers), KernelSU/APatch (clean M3 cards), AMOLED/glass
module WebUIs — original implementation, no assets copied.
Default theme = Sleek (User picked concept B): fox mask, pink #FF6BCE /
violet #A86BFF / lavender #E8B7FF on AMOLED black, sakura petals in hero,
cursive subtitle, pink→violet primary gradient. Original art/code inspired
by concept, no assets copied. Other themes remain in picker.

## v0.4.2 overnight audit (Dec 30 2026)
Settings split into Appearance / Behavior / Fade & palette cards (no mega-card). Fixed: module Enable/Remove/Action buttons overflowed their row (now weighted) and invalid module ids could be re-enabled by a root-state refresh (gate now carries the id check); Modules async result could paint into another tab after switching (generation guard); palette label now matches chosen preset; Material You Monet theme reads real system dynamic colors on API 31+; Repos search filters live + IME search action. All 7 tabs, 11 themes, 4 palettes, 3 switches traced wired; no dropdowns (radio-button lists), no INTERNET/permissions. Same signer/package, installs-over v0.4.1.

## Setup

Sleek Magisk is an Android companion UI for rooted devices running
official Magisk (topjohnwu, GPL-3.0). It does not patch boot images and
does not replace Magisk; root actions need an already-rooted device.
There are no accounts, servers, or API keys to configure.

```sh
./setup.sh                 # creates .env from .env.example
# edit .env: JAVA_HOME=/path/to/jdk, ANDROID_HOME=/path/to/android-sdk
./build.sh                 # manual no-Gradle debug build
adb install -r dist/sleek-magisk.apk
```

Requirements: JDK 17 and the Android SDK with build-tools 34.0.0 and
platform android-34. The build is debug-signed with a locally generated
`debug.keystore` (password from `DEBUG_KEYSTORE_PASSWORD` in `.env`);
use your own release keystore for distribution and never commit it.

By Cali.
