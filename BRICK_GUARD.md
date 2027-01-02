# SleekGisk brick guard (v0.11.0)

A Magisk module is root code + system overlay that loads early in boot.
No manager can make arbitrary root code safe. SleekGisk instead makes
every module change isolated, staged, and recoverable:

1. Scan before anything runs — strict module.prop, ZIP structure, and
   destructive-pattern scan of every script + system.prop.
2. Snapshot before every change — flags + script hashes, last 10 kept.
3. One mutation per boot — install, enable, remove, and update share
   one lock. Disable / cancel staged / undo remove are always allowed.
4. Quarantine install — modules land DISABLED, prove a clean boot,
   then enable as the next single change.
5. Proven remove — disable, reboot clean without it, then remove.
   Destructive uninstall.sh is blocked; disabled is fully off.
6. Verified staging — exit code + staged prop + quarantine flag, or
   the staged copy is deleted (auto-rollback) in the same shell.
7. Restore quarantines unknown modules and cancels staged changes.
8. Rescue — Magisk safe mode (Volume Down before boot animation, or
   automatic after 2 failed boots) disables all modules + Zygisk.
   Never factory reset for a module.

By Cali.

## v0.10/v0.11 hardening
9. Safe-direction changes (disable/cancel/undo/disable-all) are never
   locked, but count as the boot's one change for anything risky after.
10. Enable/remove/install/Zygisk probe for other-manager staged changes
    (modules_update + remove flags) and fail closed if unverifiable.
11. Zygisk on/off is a guarded one-per-boot mutation. Confirm clean boot
    clears the lock only when its snapshot verifies; install refuses
    without a verified snapshot. Cancel/undo clear only their own change.
12. Scan covers every .sh + sepolicy.rule; restore preserves pre-restore
    flags. Home conflicts window surfaces every state above with a
    one-tap fix or dismiss — real data only, unknown is never all-clear.
13. Automatic bootloop recovery is Magisk's safe mode (auto after 2 failed
    boots; all modules + Zygisk off). SleekGisk cannot run if Android
    never boots and claims nothing else; after safe-mode boot, disable
    the named suspect in the conflicts window / Modules.
