# Move from Magisk to SleekGisk

Your modules, settings and root grants stay on the phone — only the app
changes. Do the 4 steps in order, in one sitting. The same steps are in the
app (Home / Misc → "Move from Magisk to SleekGisk").

> ⚠ Never tap **Uninstall** or **Restore Images** inside Magisk.
> Never reboot in the middle.
> No move is 100% guaranteed — these steps check everything first and keep
> a way back.

## Before you start

1. Charge the phone to 50% or more.
2. Put your rollback images in **Download**: the stock `boot`/`init_boot`
   `.img` and the currently patched one. Keep a second copy off the phone.
3. Keep the official Magisk APK on the phone, just in case.

## Step 1 — Check everything is ready

1. Open SleekGisk.
2. Tap **1 · Run checks**.
3. Fix every ✗ / ⚠ it shows, then run the checks again.
4. Only continue when it says the checks pass.

## Step 2 — Save a backup

1. Tap **2 · Save backup**.
2. Wait for "✓ Backup saved."
3. The backup lands in `Download/sleekgisk-backup` (module list, settings,
   root grants, denylist, fingerprint, Magisk version). Nothing is changed
   or deleted.

## Step 3 — Swap the app

Only start when Step 1 is all ✓ and Step 2 is saved.

1. Open Android **Settings → Apps → Magisk → Uninstall**.
   (Only the app — this does not remove root or modules.)
2. Install the SleekGisk APK right away. Do not reboot first.
3. Open SleekGisk.
4. Check root works (Home → Check root).

⚠ If anything looks wrong, stop and reinstall the official Magisk app.
Your modules and grants are untouched.

## Step 4 — Check nothing was lost

1. Tap **4 · Check my stuff carried over**.
2. The numbers should match the backup. Root grants may be 1 higher —
   that's SleekGisk itself.
3. If a number dropped, reinstall the official Magisk app and compare again.

## Going back (rollback)

- **App problem only:** reinstall the official Magisk app. Done — modules
  and grants never moved.
- **Phone won't boot:** flash your rollback `boot`/`init_boot` image from
  Download.

## What does not carry over

- The old Magisk app's own screen settings.
- Anything the checks can't read shows up as a number mismatch in Step 4 —
  nothing is hidden.
