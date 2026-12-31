# Sleek Magisk parity audit — Dec 30, 2026
Sources: Magisk v31 changelog reporting (Compose M3 overhaul, built-in TTY/ANSI
terminal, OTA boot streaming, timed root grants, pre-authorize Superuser),
Sleek/Delta (Monet, SuList), Alpha (canary), KernelSU (App Profile, WebUI,
metamodule), APatch (KPM, SuperKey, WebUI). No root-hiding/integrity/keybox/
HMA configuring in Sleek by design.

| Feature | Official/forks | SleekGisk companion v0.5.0 | Sleek fork v0.2.0 |
|---|---|---|---|
| Root daemon/patch boot/init_boot | yes | no (companion) | yes (upstream base, unflashed) |
| Modules install/enable/disable/remove | yes | yes ZIP+flags | yes |
| Module Action script | yes v31 terminal | yes ▶ Action (output toast) | yes upstream |
| Module WebUI | KSU/APatch/MMRL | detects webroot, points to manager | n/a |
| Terminal | v31 TTY/ANSI | root shell tab (1 cmd, quick chips) | upstream terminal if base v31* |
| Superuser policies | pre-auth + timed | add/edit/remove policy list + Sleek popup/log | yes upstream |
| SuList (Sleek) | allowlist mode | no | no |
| App Profile (KSU) | per-app limits | no | no |
| KPM kernel modules (APatch) | yes | no | no |
| OTA boot streaming | v31 | no | depends base* |
| Monet/themes | v31/Sleek | 11-theme picker, Sleek default | Phantom Violet + fade |
| Logs | yes | yes tail | yes |
| Reboot options | yes | yes grid | yes |
| Repo browsing | removed official v24+ | bundled catalog+compat, offline honest | INTERNET in fork |
| Device/root-method detect | manager-specific | yes Magisk/KSU/APatch + compat grey | n/a |
*Fork base commit ae07276; verify v31 terminal/OTA presence before claiming.
Missing honestly: SuList, App Profile, KPM, OTA streaming (companion),
live repo fetch (companion no-INTERNET by design), timed grants UI.

v0.5.0 additions: migration preflight/backup/verify (modules/settings/policies/denylist counts), Poppins Regular, no-su-on-launch, parity card in Misc. Still not real: SuList, App Profile, KPM, OTA streaming, timed grants, live repo fetch, full TTY, policy editing.
