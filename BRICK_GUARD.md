# SleekGisk brick guard (v0.7.0)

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
