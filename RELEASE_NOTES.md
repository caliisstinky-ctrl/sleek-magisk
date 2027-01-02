# SleekGisk release notes

## v0.11.0 — No-brick hardening + home conflicts window + one-click Magisk migration wizard (Jan 2, 2027)
Includes the v0.10.0 conflicts/no-brick work; shipped as one build.
- NO-BRICK MODULES, gaps closed: safe-direction changes (disable / cancel
  staged / undo remove / disable-all) still always work, but now count as
  the boot's one change — disable-then-enable stacking is locked. Enable,
  remove, install and Zygisk changes first probe for changes staged by
  another manager (staged installs + remove flags) and fail closed if the
  probe cannot verify. Zygisk toggle is now a guarded one-per-boot mutation
  (snapshot, write, verify, confirm-boot). Confirm clean boot only clears
  the lock when its snapshot verifies. Install refuses to proceed if the
  pre-install snapshot fails, and re-checks the lock in the install thread.
  Cancel/undo only clear the lock when they undo that exact change.
  Restore preserves pre-restore flags + a trusted copy before restoring.
  Script scan now covers every .sh in the ZIP plus sepolicy.rule
  (permissive / allow-all blocked), Magisk-DB/DenyList rewrites, walk-out
  recursive deletes; risks add system-binary and vendor overlays.
  Boot-id fallback keeps the lock working if boot_id is unreadable;
  unknown boot with a recorded change fails closed.
  Honest wording everywhere: no manager can make arbitrary root code safe —
  isolation + recovery, never a guarantee. Bootloop path documented in-app:
  Magisk safe mode (Volume Down; auto after 2 failed boots) disables all
  modules + Zygisk, then disable the named suspect in SleekGisk.
- HOME CONFLICTS & SUGGESTIONS (all 6 presets + simple themes, same data
  and actions, each preset's exact style): badge/count card on home, tap
  for the window. Detected from real data only — confirm-boot pending
  (+ disable-the-suspect), staged/stacked changes, staged-by-other-manager,
  pending removes, duplicate module ids, id/folder mismatches, Zygisk off
  while enabled modules need it, DenyList listed-but-not-enforced, SELinux
  permissive, storage low, root denied, Magisk unreadable, disabled/
  quarantined count, recorded crash, boot watchdog. Each row: plain reason
  + one-tap real action (confirm boot, disable suspect, turn Zygisk on via
  the guarded flow, open Modules/Logs/Superuser/Device, re-check root) or
  Dismiss (returns if the state changes; locks unaffected). Unknown state
  is never shown as all-clear; calm "✓ All clear" only when root-checked
  state really has no conflicts.
- ONE-CLICK MAGISK MIGRATION WIZARD (Backup screen; Search/Settings reach
  it on every preset): ▶ checks → full backup → move → test in one tap,
  stopping dead at any ✗, or step by step with a stepper. Checks: root,
  Magisk version/daemon, SleekGisk already allowed forever (su prompts
  survive app removal), modules readable, no pending/staged change,
  Zygisk, storage, rollback boot image in Download, battery, Magisk app
  present. Full backup first: timestamped Download/sleekgisk-backup/
  migration-<ts>/ with modules list+flags, module.prop + configs, Magisk
  settings, superuser grants, DenyList, magisk.db, boot info (slot,
  fingerprint, kernel, image names/sizes/hashes) — verified by file count.
  Move = management handoff (snapshot, managed-by marker); module files
  stay in /data/adb/modules where the daemon reads them, daemon/boot patch
  untouched — said plainly in the UI. Test: root, daemon version, every
  baseline module present, enabled/disabled/grants/DenyList/settings counts
  not dropped, Zygisk unchanged — per-item ✓/✗ in plain words. Uninstall
  old Magisk app ONLY after test passes, via Android's app-only uninstall
  screen (never root/images/Restore Images), verified gone after; absent/
  hidden app = skip, nothing blind removed. Countdown reboot: user-started
  visible 10s countdown, Cancel button, navigating away or backgrounding
  cancels, skip-reboot finish available. Abort + Rollback (restore
  snapshot) at any step; any failed check/test aborts with the backup
  restore path in plain words.
- QA HELL (see QA_MATRIX.md): clean build, 66/66 pure-logic tests
  (conflicts matrix, mutation states, staged probe, script/sepolicy scans,
  migration checks/test, countdown, preset migration, summary parser,
  brick-guard regressions), snapshot/restore/quarantine/cancel + migration
  backup/move shell-proven on a fake module tree, dropdown/choice/toggle
  audit (all wired), conflicts card verified inserted in all 6 preset
  homes, dex-string sanity, same package/signer as v0.9.0 (cert
  86b92e10…ecca6, installs-over, settings kept), versionCode 1100, only
  QUERY_ALL_PACKAGES, no INTERNET.
- NOT device/emulator-tested this build (no /dev/kvm in this cell):
  parent to push GitHub + Sleek Hub, then on-device check conflicts window
  on each preset, migration wizard end-to-end (ideally with the Magisk app
  still installed), countdown cancel, and one quarantine install cycle.
- By Cali.

## v0.9.0 — Ops Timeline default + Reactor / Bento Vault presets (Jan 2, 2027)
- Cali's pick implemented exactly as the concept board (layout, colors,
  shapes, navigation, animation); only the text was adapted to real
  Magisk jobs. No redesign, no recolor-only presets.
- OPS TIMELINE is the fresh-install default: black + lime mono, left icon
  rail (Overview / Modules / Superuser / Terminal / Settings, Customize +
  About at the bottom), SLEEKGISK / OVERVIEW, System Ops, ALL CLEAR /
  ACTION NEEDED / ROOT NOT GRANTED pill with real uptime, boot-event
  timeline (boot clean or staged/confirm-boot state, modules loaded,
  crashes recorded — all real, no invented errors), DETAILS label/value
  card (Magisk version, Zygisk, kernel, SELinux, modules active), lime
  Flash ZIP CTA into the existing brick-guarded install flow, animated
  scanline background.
- REACTOR preset: pink-violet wireframe reactor ring (animated orbit
  chips: Zygisk On/Off, module count), ROOT OK/OFF center, greeting +
  "Root is ready.", bottom-sheet rows (Modules / Superuser / Logs with
  real counts), gradient Install Module CTA, gradient dock.
- BENTO VAULT preset: asymmetric glowing tiles (Modules, Superuser with
  real granted-app icons, Logs lines today, Install, Boot OK/Confirm
  boot, Zygisk, Storage aurora tile with real modules size + /data %),
  top Home|Modules|Settings segmented, no dock. The Zygisk switch is
  real: writes Magisk's zygisk setting, verifies by re-read, applies
  after reboot; disabled when root/state is unknown.
- Every number is real: one root summary query (Magisk/Zygisk/modules
  enabled+disabled+staged/superuser grants/DenyList/SELinux/kernel/
  storage) or local prefs/log/uptime. Unknown = "—", never a fake count.
  DenyList status/count also shown read-only in Superuser (configuring
  it stays out by design).
- Animated background presets (scanline / reactor ring / aurora / grid /
  off) in Customize + Settings > Appearance: style, speed slider,
  intensity slider and off switch, all applying live behind the screen.
  Reduce motion / system animator-scale=0 still stop everything.
- Legacy presets (Modern Minimal, Kyubi Shrine, Mischief Fox) and simple
  themes are kept. One-time migration: an explicitly chosen old preset
  keeps its layout (0/1/2 -> 3/4/5); no explicit pick = Ops Timeline.
  No other setting is reset. Theme 0 is now "Concept colors (preset
  default)"; simple themes recolor over the preset layout.
- Settings gains an All screens index so nothing is orphaned on any
  preset. Poppins throughout (mono only where the concept is mono).
- Tested: builds clean via build.sh, APK signature v2/v3 verified,
  versionCode 900, same package/signer as v0.8.0 (installs-over,
  settings kept), no INTERNET, 27/27 pure-logic tests
  (tests/LogicTest.java: preset migration, bg-style defaults, summary
  parser, uptime/size, brick-guard regressions), dex-string sanity for
  all three presets. NOT device/emulator-tested this build (no
  emulator/KVM in this cell): parent to push GitHub + Sleek Hub, then
  on-device check all three presets, animation sliders, Zygisk toggle.
- By Cali.

## v0.8.0 — Automatic crash/error/brick logging + animated banner actually renders (Jan 1, 2027)
- AUTOMATIC LOGGING (local only, no INTERNET): uncaught-crash handler writes
  full stack trace; every launch, module event, pending-change staging and
  clean-boot confirmation is logged with timestamp + boot id + version to
  Android/data/com.sleekmagisk.app/files/logs/sleekgisk.log (rotates at
  512 KB, .1 kept). Boot watchdog: a new boot after a pending module change
  is logged as BRICK-WATCH and surfaced until Confirm clean boot.
- New Logs & crash reports screen (Home row, overflow menu, Search):
  last crash, boot-watchdog warning, log tail (selectable), Share log,
  Magisk log tail (root), Clear log. Replaces the fake Biometric Lock row
  (it toggled nothing — cut, per every-setting-must-work).
- BUG FIX: animated banner setting did nothing — FadeView was never added
  to the layout. Now Aurora/Sakura/Starfield/Waves/Grid render as an
  animated banner under the top bar (Minimal = slim strip), honoring
  Reduce motion / animator-scale=0 / Animate toggle. Changeable in
  Settings > Appearance, fades/themes/presets unchanged.
- Reorganization kept clean: Concept 03 Modern Minimal default, Kyubi
  Shrine + Mischief Fox dev presets, Simple themes, no bottom tabs,
  search/overflow go to exact screens.
- Honest Magisk parity: companion operates modules/superuser/terminal/
  logs/reboot exactly via Magisk daemon; it is NOT the daemon/boot patch
  itself (that is the unflashed Sleek fork). No manager can make arbitrary
  root code safe — v0.7 transactional quarantine/one-per-boot/snapshot/
  rescue remains the brick guard.
- Tested: builds clean, APK signature v2/v3 verified, versionCode 800,
  same package/signer (installs-over v0.7.0, settings kept), no INTERNET.
  Emulator: NOT re-run this build — VPS SSH publickey denied from this
  cell and no local /dev/kvm/system image; prior emulator proof was
  companion install/launch + x86_64 Magisk daemon (Dec 30). Parent must
  push GitHub + Sleek Hub and emulator/device-test: open app, check
  banner animates, Logs shows APP launch line, switch banner, confirm.
- By Cali.

## v0.7.0 — Transactional brick guard: modules can't stack, land disabled, remove is proven-safe (Jan 1, 2027)
- Entire redo of the module mutation path after a module bricked a Pixel.
  Honest limit up front: no manager can make arbitrary root code safe.
  What v0.7.0 guarantees is isolation + recoverability: exactly one
  suspect per boot, nothing loads unproven, and every change is undoable
  or safe-mode recoverable. Never factory reset for a module.
- QUARANTINE INSTALL: a new/updated module is staged DISABLED. Reboot 1:
  it lands but does not load. Confirm clean boot in Modules. Then Enable
  is the next single change, reboot 2 loads it. Two reboots, zero stacking.
- ONE MUTATION PER BOOT across install + enable + remove + update (was
  install-only, and could be toggled off — now always on, no off switch).
  After the applying reboot, mutations stay locked until Confirm clean
  boot, which snapshots the trusted state. Disable / Cancel staged /
  Undo remove are the safe direction and are never locked.
- REMOVE IS PROVEN-SAFE: a live module cannot be removed. Disable it,
  reboot, confirm clean boot without it, then Remove (uninstall.sh is
  scanned first; destructive uninstallers are blocked, keep it disabled).
- ZIP + SCRIPT SCAN before customize.sh ever runs: Magisk-strict id
  (letter first — kills "."/".." ids), numeric versionCode, path
  traversal / absolute / duplicate entries, shipped state flags,
  >3000 entries, >512 MB ZIP / >1 GB expanded, and destructive script
  patterns (rm -rf /data, dd to block devices, mkfs, flash, remount /system
  writable, curl|sh, fork bomb, safe-mode tampering) in customize /
  post-fs-data / service / uninstall / action scripts + dangerous
  system.prop keys. Blocked = nothing installed, plain reason shown.
- VERIFIED STAGING + AUTO-ROLLBACK: success requires installer exit 0 +
  staged dir + staged module.prop id match + quarantine disable flag.
  Any miss deletes the staged copy in the same root shell — a
  half-installed module can never load. A change staged by another
  manager also blocks stacking.
- SNAPSHOT v2 before every change: flags + script hashes + general
  script list, timestamped, last 10 kept. Restore now also QUARANTINES
  any module not in the snapshot (the new culprit gets disabled, never
  deleted) and cancels every staged install/update.
- Catalog: incompatible modules are blocked, no more "install anyway".
  Module mutations/reboot/rescue always confirm, even if general
  confirms are off. action.sh is scanned before it runs.
- Tested: 19/19 pure-logic unit tests (id/ZIP/script/prop/install
  verdicts), snapshot/restore shell proven on a fake module tree
  (culprit quarantined, staged cancelled, flags exact), APK signature
  verified, same signer as v0.6.3 (installs-over, settings kept),
  no INTERNET permission. NOT device-tested yet: update from Hub,
  quarantine-install one harmless module, reboot (must land disabled),
  Confirm clean boot, Enable, reboot, confirm it loads.
- By Cali.

## v0.6.3 — Brick guard: module installs can't stack into a bootloop (Jan 1, 2027)
- Why: adding/removing a module bricked a Pixel (factory reset).
  SleekGisk installed any ZIP blind, let installs stack in one boot, and
  remove had no undo. Fixed to Magisk's exact semantics + prevention.
- ZIP verified BEFORE any root script runs: module.prop at root, valid
  id/name/version required; APKs and nested-folder ZIPs rejected with a
  plain reason. Verify dialog lists boot-touching parts (post-fs-data.sh,
  service.sh, customize.sh, sepolicy.rule, system.prop, Zygisk .so,
  system overlay count, minMagisk) before you confirm.
- One install per boot (brick guard, Settings > Modules, default on):
  after a staged install, a second install is blocked until reboot +
  clean boot confirmed. Stacking is how bootloops get no culprit.
- Snapshot before every change: all module enable/disable/remove flags
  saved to /data/adb/sleekgisk/module-states.txt + Download backup.
  Modules > Rescue > Restore last snapshot puts flags back exactly.
- Undo remove (until reboot) and Cancel staged install/update
  (modules_update shown as INSTALLS/UPDATE ON REBOOT) — Magisk parity
  that was missing. Enable/disable/remove verify the flag actually stuck.
- Rescue card: Disable ALL modules, Restore snapshot, Reboot to Safe
  Mode, Reboot now, plus the Volume Down safe-mode steps in plain words.
  Never factory reset for a module.
- Install result is real: staged check in modules_update + full Magisk
  log shown, success only claimed when staged.
- Same package/signer, installs-over v0.6.2, settings kept, no INTERNET.
  Not device-tested: install one harmless module, reboot, confirm; try
  Undo remove and Cancel staged before rebooting.

## SleekViper 2.1.2-sleek.2 — toggles actually do something (Dec 31, 2026)
- Root cause: transport family was guessed from Android version. On a
  legacy-module (or no RE-AIDL module) phone every toggle dispatched to a
  nonexistent AIDL control service and silently did nothing.
- DriverProbe: detect the installed driver for real — `viper.control`
  binder (RE-AIDL) first, then advertised effect UUIDs (legacy vs AIDL);
  HAL heuristic only when no driver is present.
- Global mode on by default (per-app sessions need root dumpsys + app
  cooperation; global is where toggles audibly work).
- Visible Master switch at top of the list: off plainly says toggles do
  nothing until it's on (master was hidden in the FAB menu).
- Driver-not-detected banner with module-matching steps instead of
  silent no-op toggles.
- Transport initialized in Service.onCreate; early toggles no longer hit
  an uninitialized transport.
- Same package/signer, installs-over 2.1.2-sleek.1, settings kept.
  Changed fork sources in `sleek-viper-fork/`.
## v0.6.2 — Superuser add/edit + settings match the app (Dec 31, 2026)
- Superuser finally has an add option: "+ Add app to Superuser" opens a
  searchable installed-app picker (user apps first, current policy shown).
  Pick Allow / Deny (forever), with a confirm before allowing root.
- Tap any existing policy row to allow, deny, or remove it (remove = Magisk
  asks again next time). Writes go to Magisk's policies table via
  `magisk --sqlite` and are verified by re-reading the stored row — the UI
  only claims success when the row matches.
- Settings UI now matches the rest of the app: flat hairline sections with
  small lavender headers (glass cards kept on Kyubi/Mischief presets),
  hairline toggle rows, compact pill choices instead of giant buttons, and
  theme/preset rows as swatch + label + check. Dialog accent matched to
  lavender on black.
- QUERY_ALL_PACKAGES added so the add picker can actually list installed
  apps. Still no INTERNET.
- Same package/signer, installs-over v0.6.1, settings kept. Nothing
  flashed; on-device verdict pending (add a harmless app, check it lands
  in the list, then remove it).

## v0.6.1 — Top search / menu fixed, no submenu cluster (Dec 31, 2026)
- Top search now opens a real Search screen (presets, simple themes,
  modules, superuser, terminal, repos, backup, device, about, settings)
  and jumps straight to the exact screen. It no longer dumps you in Repos.
- Top ⋯ now opens a specific menu (Dev made presets, Simple themes,
  Modules, Superuser, Terminal, Module repos, Backup & Restore,
  Device & root combos, About, All settings) instead of generic Settings.
- Cluster split: Foxfire Theme / Dev made presets / Customize go to a
  dedicated Presets screen; Backup & Restore is its own screen
  (migration + export/import); About is its own screen (version +
  parity); Device & root combos no longer carries migration/parity cards.
- Same package/signer, installs-over v0.6.0, settings kept, no INTERNET.
  Nothing flashed; on-device verdict pending.

## v0.6.0 — Dev made presets, Simple themes, no bottom tabs (Dec 31, 2026)
- All 3 kitsune concepts are now full "Dev made presets" in
  Settings > Appearance: Modern Minimal Kitsune (default), Kyubi Shrine
  (nine-tail/torii/moon hero, glass root card, Manage Root, stat cells),
  and Mischief Fox (Hey trickster, Fox Mood masks with Shuffle,
  Pink/Teal Foxfire toggles, Seasonal Tails, roast card). Each is a
  distinct layout, not a recolor.
- Recolor-only themes moved under their own "Simple themes" heading;
  they recolor whichever dev made preset is active.
- Bottom tabs removed. Navigation is home rows + top bar (search,
  settings), with a Home back row on other screens and system Back.
- Same package/signer, installs-over v0.5.9, settings kept, no INTERNET.
  Nothing flashed; on-device verdict pending.

## v0.5.9 — Concept 03 exact artwork (Dec 31, 2026)
- Home now uses the exact Concept 03 Modern Minimal Kitsune artwork
  (line fox + kanji + KITSUNE hero, fox logo) instead of hand-drawn
  paths that read wrong. True-black AMOLED, lavender, hairlines.
- Home stripped to the concept panel only: top bar, hero, ROOT STATUS /
  Root granted + Active pill, moon phase, torii divider, Settings list
  (Root Access toggle, Modules, Superuser, Foxfire Theme, Biometric
  Lock toggle, Backup & Restore, About), flat 5-tab nav. Extra cards
  removed from Home (features remain in their tabs).
- Same package/signer, installs-over v0.5.8, settings kept, no INTERNET.
  Nothing flashed; on-device verdict pending.

## v0.5.8 — Concept 03 Modern Minimal Kitsune rebuild (Dec 31, 2026)
- Visibly different layout, not a recolor: flat true-black AMOLED, no hero
  banner, no floating glass dock, no gradient cards/buttons.
- Top bar: line-art fox + SleekGisk / MINIMAL, search + overflow, hairline.
- Home: large single-weight line fox + kanji + KITSUNE, ROOT STATUS /
  Root granted, Active pill, real computed moon phase + illumination,
  torii divider, hairline Settings list rows (circle outline icons,
  lavender toggles, chevrons) wired to real tabs/toggles.
- Bottom nav: flat black, 5 tabs, lavender selected label.
- Cards/buttons app-wide: flat #050508, hairline stroke, radius <=14,
  primary = flat lavender pill. Modern Minimal Kitsune is the new default
  theme (applied once on upgrade; other themes still selectable).
- Same package/signer, installs-over v0.5.7, settings kept, no INTERNET.
  Nothing flashed; on-device verdict pending.

## v0.5.7 — Settings refined + customization + responsive (Dec 31, 2026)
- Settings regrouped/deduped: General, Security, Modules, Appearance,
  Accessibility, Backup & updates; one label + description per toggle.
  Full list + justification + testing checklist in SETTINGS.md.
- New wired options: start tab; su auto-deny timeout (5/10/20/30s);
  unknown-app default Ask/Auto-deny; saved prompt-choice count/forget;
  logging level Off/Basic/Verbose; module sort Name/Risk/Disabled;
  risk-meter + reboot-reminder toggles; display mode AMOLED (default)/Dark/Light;
  layout density; font size 90/100/115/130%; update channel preference;
  export/import settings JSON; reset to defaults.
- Responsive: window size classes (compact/medium/expanded/large-foldable),
  cards cap ~840dp on wide screens, hero/nav adapt by width, rotation/fold
  rebuild preserves tab. Sleek Neon/Kitsune theme baseline preserved.
- Same package/signer, installs-over v0.5.6, settings kept, no INTERNET.
  Nothing flashed; on-device verdict pending.

## v0.5.6 — Sleek Neon design polish, risk meter, timeline (Dec 31, 2026)
- New default Sleek Neon tokens (DESIGN.md): AMOLED black, surface #120A24,
  primary #FF4FD8 -> electric violet #7C3AED, teal #00E5CC / ember #FF7A18
  only for risk, success #2EE66B / warning #FFC400 / danger #FF3B5C state
  colors always paired with icon + label. Bold text actually renders bold now
  (tv() ignored its bold flag before).
- Home: big root-status hero (adaptive color/icon/label), device line, wired
  quick toggles (auto-su, confirm), Recent changes timeline (module toggles,
  removals and installs timestamped, last 8).
- Modules: install stepper (Pick ZIP -> Verify -> Install -> Reboot) and a
  per-module risk meter (Low plain, Medium action.sh/WebUI, High both or
  pending removal), explained in-app.
- Accessibility: Settings card with Reduce motion (also honors system
  animator-scale=0) and Larger text +15%, TalkBack descriptions on nav,
  status, toggles and risk meters, WCAG AA white/lavender on black.
- Same package/signer, installs-over v0.5.5, settings kept, no INTERNET.
  Nothing flashed; on-device verdict pending.

## v0.5.5 — Kitsune theme throughout, module disabled state, auto-su (Dec 31, 2026)
- Kitsune Sleek theme copied across the whole app (same tokens as Sleek Hub):
  AMOLED black, violet-glass card gradient (#1A0B26 -> #0D0618 family, derived
  per theme/Monet), radius-24 cards, lavender hairlines, pink->violet primary
  buttons, floating glass dock nav with gradient selected tab, glass inputs,
  pink switches, themed dialogs, su popup on the same card gradient.
- Module buttons now show disabled state for real: gated buttons swap to flat
  grey glass with muted text + lock when root/id gate is off (custom backgrounds
  ignored Android's disabled tint, so the gradient stayed pink and looked live).
  Disabled modules get a DISABLED chip, dimmed name/description, Enable as the
  primary gradient action; Disable/Remove are pink-outline danger actions;
  pending-remove chip added. State parsing fixed: module.prop without a
  trailing newline could glue state=disabled onto its last line and hide it.
- Auto-grab su each open: SleekGisk requests su on launch and fills root state
  (Settings > Behavior toggle, default on). Already-granted = silent check;
  not granted = Magisk prompt on open.
- Same package/signer, installs-over v0.5.4, settings kept, no INTERNET.
  Nothing flashed; on-device verdict pending.

## v0.5.4 — Superuser redo + roast (Dec 31, 2026)
- Superuser tab rebuilt: summary chips (allowed/denied counts), All/Allowed/Denied
  filter, real policy rows (app icon, name, package, uid, Allowed/Denied chip,
  forever/until date) parsed from Magisk policies — still read-only, grant/revoke
  stays in official Magisk, no fake switches.
- Recent su calls list from Magisk's logs table when readable (app, command,
  time, granted/denied), falling back to the saved Sleek prompt log.
  Raw Magisk log tail is now collapsed behind Show/Hide.
- 🔥 Roast repeat su calls (toggle in Superuser, preview button included):
  an already-allowed app that calls su again in the Sleek prompt gets a roast
  toast instead of a prompt; new granted calls appearing in Magisk's log while
  on the Superuser tab also get roasted. Honest limit: Magisk's daemon owns
  real su interception, so no roast can pop over other apps.
- "Forget saved prompt choices + log" clears SleekGisk's own prompt state only.
- Same package/signer, installs-over v0.5.3, settings kept, no INTERNET.
  Nothing flashed; on-device verdict pending.
