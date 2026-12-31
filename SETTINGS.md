# SleekGisk settings — refined + new (v0.5.7)

Baseline preserved: Sleek Neon/Kitsune theme, AMOLED default, Poppins Regular,
radius-24 glass cards, pink→violet primary. All additions optional, defaults
match previous behavior. Core Magisk-equivalent flows unchanged (root check,
module install/enable/disable/remove/action, add/edit/remove policies, su prompt/log,
terminal, reboot, migration). Grant/revoke stays in official Magisk.

## Refined (deduped / regrouped / relabeled)
| Was | Now | Why |
|---|---|---|
| Theme, Color fade, Banner, Behavior, Accessibility as flat cards | General · Security · Modules · Appearance · Accessibility · Backup & updates | Related options together |
| Heading + switch repeating same words ("Confirm…" / "Always confirm") | One label + one description per toggle (`descToggle`) | No redundant text |
| "Larger text +15%" boolean | Font size 90/100/115/130% (migrates old pref) | Real scaling choice |
| Roast toggle only in Superuser | Also in Security (same pref) | Findable where expected |

## New options (all wired)
| Option | Category | Justification |
|---|---|---|
| Open SleekGisk on (Home/Modules/Superuser/Settings) | General | Start where you work |
| Su prompt auto-deny 5/10/20/30s | Security | Timeout was hardcoded 10s |
| Unknown app default Ask/Auto-deny | Security | Per-app policy starts with a safe default |
| Saved prompt choices count + forget | Security | Per-app local policies visible/clearable |
| Logging level Off/Basic/Verbose | Security | Timeline + su-log retention control |
| Sort modules Name/Risk/Disabled | Modules | Long module lists |
| Show risk meter toggle | Modules | Optional differentiator |
| Reboot reminder toggle | Modules | Changes apply on reboot |
| Display mode AMOLED/Dark/Light | Appearance | AMOLED default, alternatives optional |
| Layout density Compact/Comfort/Large | Appearance | Card padding + button height |
| Font size 90–130% | Appearance | Beyond one boolean |
| Update channel Stable/Beta/Dev | Backup & updates | Preference for Hub/manual; app has no INTERNET |
| Export/Import settings JSON | Backup & updates | Backup/restore config via document picker |
| Reset settings to defaults | Backup & updates | Safe undo, modules/policies untouched |

## Responsive scaling
- dp/sp everywhere; font scale multiplies sp sizes.
- Window size classes from widthDp: compact <360, medium <600,
  expanded <840, large/foldable ≥840 (shown in Settings intro).
- Cards cap at ~840dp content width on wide/foldable/landscape (side margins
  grow), full-width with 16dp margins on phones.
- Hero height 104/132/148dp by width; nav icon-only <380dp, labeled above;
  `configChanges=orientation|screenSize` + rebuild on configuration change
  preserves tab (rotation/fold unfold).
- Su popup card max 420dp, centered, scrollable.

## Testing checklist
- [ ] Small phone (~320–360dp): nav icon-only, no clipped toggles, su popup fits
- [ ] Standard phone (~390–430dp, Pixel 6): all tabs, settings choices persist
- [ ] Large/foldable (≥600/840dp): cards centered ≤840dp, hero taller
- [ ] Rotation portrait↔landscape on each tab: tab + scroll/settings kept
- [ ] Density Compact/Comfort/Large + font 90/130%: no overlap, 44dp+ targets
- [ ] Display AMOLED/Dark/Light: text readable, state icon+label+color
- [ ] Su timeout 5s auto-denies; Auto-deny default denies unknown, always-grant still roasts
- [ ] Export JSON → reset → import JSON restores choices
- [ ] Module sort/risk/reboot-reminder; logging Off stops timeline
- [ ] Installs-over previous version, settings kept, root/modules unchanged
