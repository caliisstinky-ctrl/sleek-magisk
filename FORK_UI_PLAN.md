# Sleek Magisk fork UI plan (do not build cloned source until Cali: "go ahead build it")

## Palette
- Magisk mask: teal #0FA3A3, blue #42A5F5, violet #8B5CF6 (Phantom bridge), pink #EC407A, orange #FF7043, yellow #FFC107.
- Runtime extraction: sample installed Magisk icon (com.topjohnwu.magisk), quantize saturated pixels, dedupe near colors, fallback mask palette. Same code shipped in companion v0.2.0.
- Presets (inspiration only, original UI): Phantom Violet, KernelSU mono (black/white/grey checker energy, no assets), APatch green.

## Fancy effects (original implementation)
- Animated color-fade hero header: shifting multi-stop gradient + fade to AMOLED black + soft orbs, 9s loop, toggleable, animator cancelled on destroy/rebuild.
- Gradient primary buttons + selected nav, palette swatch dots + source label.
- Su request popup: gradient strip + gradient grant buttons, deny stays dark rose.
- Fork: apply same FadeView/gradient tokens to Home hero, Modules/Superuser headers, install-module progress, su prompt; respect reduce-motion/fancy toggle; keep text contrast on dark fade.

## Research notes
- Magisk: teal mask icon with yellow/orange/blue/pink/white/black; manager = Home/Modules/Superuser/Settings.
- KernelSU: black/white checkerboard/yin-yang energy, Material You manager, module WebUI.
- APatch: green Android/shield energy, KPM modules, WebUI.
- Copy organization/color energy only; no code/assets verbatim; GPL-3.0 credit topjohnwu for fork.

## QA gates before fork build
- Animator lifecycle, icon-extraction fallback (Magisk absent/hidden/renamed), palette contrast, settings persistence, installs-over, su popup timeout.
