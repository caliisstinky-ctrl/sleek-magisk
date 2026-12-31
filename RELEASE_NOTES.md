# SleekGisk release notes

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
