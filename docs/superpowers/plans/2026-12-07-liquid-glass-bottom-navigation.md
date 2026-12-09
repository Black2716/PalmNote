# Liquid Glass Bottom Navigation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give PalmNote's phone navigation a floating glass rail and a single elastic selection capsule that can be tapped or dragged.

**Architecture:** Keep `MainTabs` as the navigation owner and isolate gesture, spring and rendering behavior in `LiquidGlassBottomBar`. Render a theme-aware glass material using existing chrome tokens, without copying Myspoti code or sampling the page behind the rail.

**Tech Stack:** Kotlin, Jetpack Compose, Android Debug APK, adb emulator QA.

**Spec:** The December 7, 2026 request to match the liquid-glass sliding behavior of `Kirisos-Guna/myspoti`.

## Global Constraints

Keep the four existing destinations and their navigation state, phone insets and wide-window rail. Do not modify the published release. Add no dependencies.

## Review Focus

- A short drag returns to the current tab; a long drag selects the nearest slot just once.
- Rapid retargeting starts from the capsule's current position instead of teleporting.
- RTL reverses drag direction and placement consistently; cancellation never navigates.
- Touch targets expose selected tab semantics and the four labels remain legible on dark/light themes.
- Emulator installation must not replace the existing signed package or remove its data.

### Task 1: Rail and motion

- [x] Replace the compact `MainTabs` bottom bar with `LiquidGlassBottomBar(items, selectedIndex, onTabSelected)` in the same navigation package.
- [x] Use route-selected state as the sole committed selection; apply drag changes only to the visual position and return to it on cancellation.
- [x] Run Detekt, lint and build for a debug APK with an isolated application ID.

### Task 2: Emulator acceptance

- [x] Install the isolated APK without replacing the existing package; verified tab taps, long drag to another tab and short-drag retention on the emulator. Light appearance was visually checked. RTL and dark-theme behavior were not separately exercised.

### Task 3: Refine motion and optical finish after feedback

- [x] Capture emulator frame stats for short/long drags and a tab rotation. The 60 Hz emulator reported 21.21% janky frames (99 frames); the earlier broad run reported 22.84% (232 frames), but page transitions and run lengths differ, so this is not an apples-to-apples performance claim.
- [x] In `LiquidGlassBottomBar.kt`, split the rail and lens draw layers, defer animation-state reads to the lens graphics layer, and use an interruptible spring with cancellation settling back to the selected route.
- [x] Verify short drag, multi-slot drag, post-drag tap and RTL ordering in Compose tests; inspect light/dark emulator screenshots and confirm no crash. Quantitative emulator timing remains inconclusive; a physical-device comparison and backdrop refraction are not included.

### Task 4: Velocity-aware tab motion

- [x] Track horizontal pointer velocity in tab-step units and pass release velocity into an interruptible spring; project release position with a 75 ms look-ahead, clamp the spring velocity to ±8 slots/s, and apply 18% resistance with 0.16-slot overshoot at either edge.
- [x] Drive capsule stretch from drag speed instead of distance-to-destination, and issue one light selection tick when crossing each tab boundary.
- [x] Pass the short-drag, long-drag, tap-after-drag, and RTL Compose tests; rebuild the isolated APK and confirm a physical-style fast swipe selects the expected Fitness tab in the emulator.
