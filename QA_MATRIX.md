# SleekGisk v0.11.0 QA matrix (Jan 2, 2027)

## Automated — PASS
- Clean build via build.sh (javac/d8/zipalign/apksigner v2+v3 verify).
- LogicTest 66/66: preset migration + bg defaults, summary parser,
  uptime/size, brick-guard regressions (id/ZIP/script/install verdicts),
  mutation states (clear/staged/confirm/safe-lock/unknown-boot fail-closed),
  staged-probe parsing, script+sepolicy scans, conflicts matrix (all-clear
  with good data, unknown=no claim, stacked/Zygisk/dup/bad-id/storage/
  SELinux/disabled, confirm+suspect, root-denied, DenyList-off, dismiss
  signature), migration checks (pass / sleek-not-allowed fail / pending
  fail / warns don't block / no-root fail), migration test (pass / missing
  module fail / dropped grant fail), countdown tick/fire/cancel.
- Shell fake-tree QA: SNAPSHOT flags exact; RESTORE quarantines culprit,
  cancels staged, restores flags, preserves pre-restore file;
  MIG_BACKUP writes 19 files (modules/props/configs/policies/settings/
  denylist/db/boot-info with image hash); MIG_MOVE marker + mig_bad=0.
- Signer: cert SHA-256 86b92e10…ecca6 identical to v0.9.0; same package
  com.sleekmagisk.app, versionCode 900 -> 1100 (installs-over, settings
  kept by Android). Permissions: QUERY_ALL_PACKAGES only, no INTERNET.
- Dex strings: conflicts window, one-click wizard, countdown cancel,
  all-clear, all preset names, honest no-guarantee wording present.
- Conflicts card inserted in all 6 preset homes (Ops/Reactor/Bento/
  Minimal/Kyubi/Mischief) — grep-verified 6 insertions; legacy homes now
  load the summary so badge/data are real there too. Window + wizard use
  cardBg/BG/ACC/MUT so simple themes + light mode recolor; concept
  presets keep their exact card styles.

## Dropdown / choice / toggle audit — PASS (all wired)
- choiceRows: start tab, su timeout, unknown-app default, logging level,
  module sort, display mode, density, font size, update channel — each
  persists + rebuilds/applies.
- previewRows: 6 presets, 11 simple themes, 8 fades, 6 banners, 6 bg
  styles — each applies live.
- descToggles: auto-su, confirm, su popup, roast, risk meter, reboot
  reminder, animate fade, reduce motion, animate background — each read
  at its use site. Sliders: bg speed/intensity apply live.
- Wizard step buttons gate on real state (checks pass -> backup -> move
  -> test pass -> uninstall -> countdown); locked buttons read locked.

## Abort / rollback / countdown paths (code-verified)
- Any migration check/test fail: wizard stops, status shows plain reason
  + backup/rollback path, uninstall stays locked.
- Abort resets wizard, deletes nothing. Rollback restores snapshot flags.
- Countdown: user-started only, visible, Cancel button, navigate-away and
  onPause cancel, wizard restart cancels. Reboot only at countdown zero.
- Guard probe failure, snapshot failure, unknown boot: fail closed.

## NOT verified — needs device (no /dev/kvm in this cell)
- Visual rendering of conflicts card/window + wizard on each preset/theme.
- Migration end-to-end with real Magisk app (uninstall intent, su after).
- Countdown reboot + cancel on hardware; quarantine install full cycle;
  confirm-boot + disable-suspect after a real bad module.
- Fresh install vs upgrade-over-v0.9.0 settings retention on device
  (logic + signer/package continuity verified; Android keeps prefs).
