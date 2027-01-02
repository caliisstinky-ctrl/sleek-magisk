# SleekGisk v0.11.0 (formerly Sleek Magisk; package com.sleekmagisk.app unchanged, installs-over)

## v0.9.0 concept presets (Jan 2, 2027)
Cali's pick, exact concept layout/colors/navigation/animation, text adapted
to real Magisk jobs: **Ops Timeline** is the default (lime mono, left icon
rail, boot timeline, DETAILS label/value, Flash ZIP, scanline background).
**Reactor** (wireframe ring, orbit chips, bottom-sheet rows, gradient dock)
and **Bento Vault** (glowing bento tiles, top segmented, no dock, real
Zygisk toggle) are full dev-made presets in Customize, applying live.
Legacy Modern Minimal / Kyubi Shrine / Mischief Fox and simple themes stay;
explicit old preset picks are preserved by a one-time migration. Animated
background style/speed/intensity/off in Customize + Settings, live. All
counts are real (one root summary query) or shown as "—". Build:
./build.sh -> dist/sleekgisk-v0.11.0.apk. Logic tests:
tests/LogicTest.java (27/27). Not device-tested yet.
Original companion redesign inspired by Magisk (topjohnwu, GPL-3.0, github.com/topjohnwu/Magisk). No Magisk code/assets copied; not a replacement for official Magisk (patching/policy/core settings stay there).
Phantom Violet AMOLED. Home root/Magisk detect, reboot options; Modules list/enable/disable/remove-flag/install ZIP via `magisk --install-module`; Superuser log view + honest policy note; Settings themes + confirm toggle.
No hide-root/DenyList/integrity/HMA/keybox bypass.
Build: ./build.sh -> dist/sleek-magisk-v0.3.3.apk (com.sleekmagisk.app, same key kept in project for installs-over).
QA: compile/apksigner/badging verified in build output. Untested on Pixel; root actions need grant in official Magisk; module changes need reboot.
Su prompt: SuRequestActivity grant/deny once/always, 10s auto-deny, icon/name/uid, policy+log store, Settings toggle, test trigger in Superuser. Honest limit: companion cannot intercept other su calls; Magisk daemon owns interception/policy.
v0.2.0: fancy Magisk-mask color fade — animated gradient hero/orbs, icon-color extraction from installed Magisk (fallback teal/blue/violet/pink/orange/yellow palette), palette swatches, gradient primary/nav/su-grant, presets Magisk/Phantom/KernelSU-mono/APatch-green, fancy toggle in Settings. Fork UI plan: FORK_UI_PLAN.md. Cloned Magisk source NOT built (awaiting Cali go-ahead).

v0.3.0: Device root-method detection + grey incompatible, Repos bundled catalog Chinese->English, compatibility grey/warn, install ZIP confirm.
v0.3.1 audit fixes: SuRequestActivity exported=false + decide-once guard; module id validation/quoting; GKI from kernel string only (API31+ alone is not GKI); arch+root-method compat checked; su 30s/120s timeout; auto root-check once per process; fade pause/resume + executor shutdown; theme/palette index clamp; picker MIME + null/empty guards; catalog integrity/hide entries removed. Same signer/package, installs-over, no INTERNET/permissions. Untested on Pixel.
v0.3.2 LambdaTest fixes (retained): su-error fake module gone (honest empty state), header palette/status overlap fixed, shared root state across tabs, root-only actions greyed "(needs root)" without root, Settings scroll preserved on theme/palette/fancy rebuild. Logic tests 11/11. Same signer/package, installs-over, zero permissions.

v0.3.3 hero fix: bounded 196dp hero (FadeView onMeasure cap + explicit height + head min-height); v0.3.2 wrap-content hero + match-parent fade filled whole screen on VPS emulator, hiding content/nav. Logic 12/12, same signer, zero permissions.

## v0.4.0 UI rescue (Dec 30, 2026)
Cali: "looks so bad" — audit agreed: rainbow-flood hero, giant empty cards,
stacked pill buttons, palette-dot blob, cramped pill nav.
Fix: compact 132dp violet-glass hero, Magisk mask fade as thin animated accent
strip only, pink heart tiny accent, full-width 52dp rows, reboot 2-col grid,
glyph+label bottom nav (icons only when narrow), hairline violet card strokes,
responsive rebuild on rotation, su popup de-rainbowed.
Theme picker (Settings, live preview swatches): Phantom Violet, Magisk Mask
Fade, AMOLED Pure, Material You Monet, Violet Glass, Sunset Mask, Dracula,
Nord, Catppuccin Mocha, Tokyo Night. Inspiration: Sleek/Delta + Alpha
(Material You managers), KernelSU/APatch (clean M3 cards), AMOLED/glass
module WebUIs — original implementation, no assets copied.
Default theme = Sleek (Cali picked concept B): fox mask, pink #FF6BCE /
violet #A86BFF / lavender #E8B7FF on AMOLED black, sakura petals in hero,
cursive subtitle, pink→violet primary gradient. Original art/code inspired
by concept, no assets copied. Other themes remain in picker.

## v0.4.2 overnight audit (Dec 30 2026)
Settings split into Appearance / Behavior / Fade & palette cards (no mega-card). Fixed: module Enable/Remove/Action buttons overflowed their row (now weighted) and invalid module ids could be re-enabled by a root-state refresh (gate now carries the id check); Modules async result could paint into another tab after switching (generation guard); palette label now matches chosen preset; Material You Monet theme reads real system dynamic colors on API 31+; Repos search filters live + IME search action. All 7 tabs, 11 themes, 4 palettes, 3 switches traced wired; no dropdowns (radio-button lists), no INTERNET/permissions. Same signer/package, installs-over v0.4.1.


## v0.5.0 SleekGisk (Dec 30 2026)
Rename to SleekGisk (label/header/su popup; package+signer unchanged so installs-over v0.4.2, settings kept). Poppins Regular default everywhere (bundled, OFL in assets/). Clean Sleek theme tokens (#000/#120A24, pink #FF6BCE→violet #A86BFF). Bug fix: no su spawned on launch (tap Check root). Misc stays last tab; su popup centered floating card.
Migration Magisk→SleekGisk (Home+Misc card): preflight (root, daemon, battery, slot/device/fingerprint, modules/policies/settings/denylist counts, rollback boot/init_boot image in Download, backup presence), Backup handoff to Download/sleekgisk-backup (magisk.db, policies.txt, settings.txt, denylist.txt, modules.txt+props, fingerprint/version), guided one-session app-only swap (never Magisk Uninstall/Restore Images, never auto-reboot), Verify handoff counts before/after. Honest: no migration is 100% guaranteed; official app UI prefs don't carry; unreadable rows show as count gaps. Nothing flashed.
Parity card in Misc + PARITY.md: honest not-yet-real list (SuList, App Profile, KPM, OTA streaming, timed grants, live repos, full TTY, policy editing). No root-hiding/integrity/keybox/HMA configuring.

## v0.5.1 plain-language handoff (Dec 30 2026)
Migration instructions rewritten plain and simple, in app and in MIGRATION.md:
4 numbered steps (1 Run checks, 2 Save backup, 3 Swap the app, 4 Check my
stuff carried over), one action per step, warnings only where they matter
(never Magisk Uninstall/Restore Images, never reboot mid-swap), rollback
spelled out (reinstall official app, or flash rollback boot/init_boot image).
Step buttons now appear in order; check results end with a plain verdict
("Checks pass. Go to Step 2/3" or "Fix every ✗ / ⚠ above before Step 3").
Same package/signer, installs-over v0.5.0, settings kept, no INTERNET.
Nothing flashed; on-device verdict pending.

## v0.5.2 color engine (Dec 30, 2026)
Fade + Monet fixed for real: theme/fade/Monet now recolor buttons, nav,
cards, banner and su popup (before, fade only painted a 3dp strip and Monet
only touched 3 colors). Monet reads wallpaper colors first (system dynamic
fallback), shows the wallpaper hex in Settings. 11 redo themes (Sleek,
Phantom Violet, Cyber Mask, Mono AMOLED, Monet, Ultraviolet, Ember, Sakura
Night, Aurora, Glacier, Nebula), 8 color fades (Theme/Sleek/Phantom/Sunset/
Ocean/Aurora/Mono/Monet) with gradient previews, 6 animated banners
(Aurora/Sakura/Starfield/Waves/Grid/Minimal). Unnecessary text cut (palette
labels/source lines, long notes). Header version now reads the real version.
Poppins Regular default, clean Sleek theme. Same package/signer,
installs-over v0.5.1, no INTERNET/permissions. Nothing flashed.

## v0.5.4 Superuser redo + roast (Dec 31 2026)
Superuser tab: summary chips, All/Allowed/Denied filter, parsed policy rows
(icon/name/package/uid/chip/until), recent su calls from Magisk logs table
(fallback Sleek prompt log), collapsed raw log tail. Roast repeat su calls:
already-allowed app in Sleek prompt gets roast toast, no prompt; new granted
calls in Magisk log while on tab also roasted (toggle + preview in Superuser).
Honest: daemon owns interception, no roast over other apps. Read-only policies.
Same package/signer, installs-over v0.5.3, no INTERNET. Nothing flashed.

## v0.5.5 Kitsune theme + module disabled state + auto-su (Dec 31 2026)
Kitsune Sleek glass throughout (Hub tokens, gradient cards radius-24, floating dock, themed inputs/switches/dialogs/su popup). Gated buttons visibly grey out (flat grey + lock, no gradient) when root/id gate is off; disabled modules chip + dim + Enable primary, Disable/Remove danger outline, pending-remove chip; state= parsing fixed for module.prop missing trailing newline. Auto-requests su on every open (Settings toggle, default on). Same package/signer, installs-over v0.5.4, no INTERNET. Nothing flashed.

## v0.5.6 Sleek Neon design polish (Dec 31 2026)
Design system in DESIGN.md (tokens, screens, differentiators, accessibility, Compose skeleton). Home status hero + quick toggles + change timeline, module risk meters + install stepper, adaptive status pill, real bold, Reduce motion / Larger text. Same package/signer, installs-over v0.5.5, no INTERNET. Nothing flashed.
