## Concept 03 — Modern Minimal Kitsune (v0.5.8, current default)
Flat true black #000000, card #050508, lavender #A78BFA, muted #9A93B8, hairline dividers, line-art sitting fox, kanji, moon phase, torii divider, hairline list rows, flat 5-tab nav. No gradients/glass dock/hero banner.

# SleekGisk design system — dark yet colorful (v0.5.7)

AMOLED black base so neon accents read as *state*, not decoration. Pink stays a
tiny accent; teal/ember only appear where they mean something.

## Color tokens

| Token | Hex | Use |
|---|---|---|
| Background | `#000000` | AMOLED base |
| Surface | `#120A24` | cards (gradient `#1A0B26 → #0D0618`) |
| Primary accent | `#FF4FD8` | primary actions, selected tab (gradient to violet) |
| Secondary accent | `#7C3AED` | electric violet, gradient end |
| Neon teal | `#00E5CC` | low risk, completed steps |
| Ember orange | `#FF7A18` | medium risk |
| Success | `#2EE66B` | root granted, enabled, allowed |
| Warning | `#FFC400` | checking, pending reboot |
| Danger | `#FF3B5C` | denied, disabled, high risk |
| Text | `#FFFFFF` | primary text |
| Muted | `#C4B5FD` | secondary text (lavender) |

## Screens

- **Home/Dashboard** — big root-status hero (●/✗/▲ + label), device line,
  quick toggles (auto-su, confirm), Recent changes timeline, Magisk card,
  reboot grid, install/patch, logs, migration.
- **Modules** — install stepper (Pick ZIP → Verify → Install → Reboot),
  status cards with ENABLED/DISABLED chips, risk meter, Enable/Disable/Remove.
- **Superuser** — allowed/denied summary chips, filter, policy rows with
  grant state, recent su-call history, roast toggle.
- **Settings** — theme/fade/banner pickers with gradient previews, Behavior,
  Accessibility (reduce motion, larger text).
- **Install/flash flow** — stepper + confirm dialog naming the exact root
  command; result toast + timeline entry; reboot is never automatic.

## Differentiators

1. Adaptive status pill/hero — color, icon and label change with root state.
2. Module risk meter (Low plain · Medium action.sh/WebUI · High both/pending
   removal), explained in-app, never color alone.
3. Visual change timeline on Home (toggles, installs, removals, timestamped).
4. Install stepper so the flash flow always shows where you are.
5. Floating glass dock, gradient selected tab, content descriptions per tab.

## Typography & components

Poppins Regular everywhere (bundled, OFL); emphasis via fake-bold, no second
weight. Title 26, section 20/18, body 14, caption 12–13. Cards radius 24,
buttons radius 20 / min-height 52dp, chips radius 12 with state-colored stroke,
lavender hairlines, pink→violet primary gradient, flat grey + 🔒 for gated-off.

## Accessibility

White/lavender on black meets WCAG AA for body text; state is icon + label +
color (color-blind safe); Reduce motion toggle + system animator-scale=0 both
stop the banner; Larger text +15%; 52dp touch targets; TalkBack descriptions
on nav, status, toggles and risk meters.

## Compose skeleton (reference; app itself is programmatic Views)

```kotlin
// Color.kt
val SleekBg = Color(0xFF000000); val SleekSurface = Color(0xFF120A24)
val SleekPrimary = Color(0xFFFF4FD8); val SleekViolet = Color(0xFF7C3AED)
val SleekTeal = Color(0xFF00E5CC); val SleekEmber = Color(0xFFFF7A18)
val SleekSuccess = Color(0xFF2EE66B); val SleekWarning = Color(0xFFFFC400)
val SleekDanger = Color(0xFFFF3B5C); val SleekMuted = Color(0xFFC4B5FD)

// Theme.kt
@Composable fun SleekTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = darkColorScheme(primary = SleekPrimary, secondary = SleekViolet,
      background = SleekBg, surface = SleekSurface, error = SleekDanger),
    content = content)
}

@Composable fun RootStatusCard(granted: Boolean?) {
  val (icon, label, color) = when (granted) {
    true -> Triple("●", "Root granted", SleekSuccess)
    false -> Triple("✗", "Root not granted", SleekDanger)
    null -> Triple("▲", "Checking root…", SleekWarning)
  }
  Card(shape = RoundedCornerShape(24.dp),
       colors = CardDefaults.cardColors(containerColor = SleekSurface)) {
    Text("$icon $label", color = color, fontSize = 24.sp,
         modifier = Modifier.padding(20.dp))
  }
}
```

## Settings & responsive (v0.5.7)
See SETTINGS.md for refined/new options, size classes, and testing checklist.
