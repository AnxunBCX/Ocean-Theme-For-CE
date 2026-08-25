# Rainbow CSS Flicker Fix Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Keep OpenPCL's 250 ms rainbow palette cadence without rewriting the decorator root's inline CSS on every frame.

**Architecture:** Publish the complete OpenPCL palette through CSS once when theme 12 is selected, then preserve each computed JavaFX CSS template and its `StyleOrigin`. Subsequent frames map baseline palette RGB roles, gradients, JavaFX `derive(...)` colors, borders, generic styleable Paints, and shadow effects directly to the current OpenPCL/Ocean-dark frame. Property listeners synchronously remap pseudo-class changes, semantic warning colors remain fixed, and stop/disable restores the captured CSS origins. Initial capture may materialize skins with `applyCss()`; bounded lazy-node discovery never forces another whole-tree CSS pass.

**Tech Stack:** Java 17, JavaFX 21, JUnit Jupiter 6, Gradle 9, HMCL CE plugin API v4.

---

### Task 1: Lock the regression with a failing JavaFX test

**Files:**
- Modify: `src/test/java/dev/hmclce/oceantheme/OceanSpecialThemeFrameRateTest.java`
- Test: `src/test/java/dev/hmclce/oceantheme/OceanSpecialThemeFrameRateTest.java`

- [x] **Step 1: Write the failing behavior test**

Add a JavaFX test that gives a root an initial serialized theme-12 palette, captures a toolbar and page surface, applies a later engine palette through the dynamic publisher, and asserts all of the following:

```java
String rootStyle = root.getStyle();
OceanThemeService.refreshAnimatedTreeForTest(root, palette(12, 0), false);
OceanThemeService.applyAnimatedTreeForTest(palette(12, 120), false);

assertEquals(rootStyle, root.getStyle());
assertNotEquals(initialTitlePaint, firstBackgroundPaint(toolbar));
assertNotEquals(initialPagePaint, firstBackgroundPaint(page));
```

The test must restore captured properties in `finally` so it cannot leak USER-origin paints into later tests.

- [x] **Step 2: Run the focused test and verify RED**

Run:

```powershell
.\gradlew.bat test --tests dev.hmclce.oceantheme.OceanSpecialThemeFrameRateTest -PhmclJar=C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar
```

Expected: compilation fails because the dynamic-tree test hooks do not yet exist.

### Task 2: Add a computed-CSS Paint publisher backed by OpenPCL palettes

**Files:**
- Create: `src/main/java/dev/hmclce/oceantheme/OceanDynamicPalettePublisher.java`
- Modify: `src/main/java/dev/hmclce/oceantheme/OceanThemeService.java`
- Test: `src/test/java/dev/hmclce/oceantheme/OceanSpecialThemeFrameRateTest.java`

- [x] **Step 1: Implement cached discovery and restoration**

Create `OceanDynamicPalettePublisher` with identity maps for `Region` backgrounds and borders, generic CSS Paint properties exposed through `CssMetaData`, and CSS effects. Capture each styleable property's original value and `StyleOrigin`; skip bound properties, JavaFX `LabeledText` forwarding mirrors, and semantic warning/success/brand foregrounds. Restore only entries still owned by the publisher's marker, while always removing stale listeners.

- [x] **Step 2: Convert the resolved palette to exact JavaFX paints**

Build the mapper from matching baseline/current `OceanThemeService.PublishedPalette` roles without inventing new theme formulas. Preserve Paint opacity and gradient/effect geometry while mapping direct colors, visible page-gradient boundaries, and every `derive(...)` percentage used by the Ocean stylesheets.

- [x] **Step 3: Keep discovery and CSS recalculation off the per-frame hot path**

Discover on first publication, on root replacement, and no more than once per second. Only the initial/root-replacement capture may call `applyCss()`; ordinary 250 ms publications map cached values, and periodic lazy-node discovery must not force a whole-tree CSS pass.

- [x] **Step 4: Run the focused test and verify GREEN**

Run the Task 1 command. Expected: `BUILD SUCCESSFUL` and every `OceanSpecialThemeFrameRateTest` method passes.

### Task 3: Route theme-12 ticks around root CSS

**Files:**
- Modify: `src/main/java/dev/hmclce/oceantheme/OceanThemeService.java`
- Modify: `src/test/java/dev/hmclce/oceantheme/OceanSpecialThemeFrameRateTest.java`

- [x] **Step 1: Own one publisher per special-theme Timeline**

Store the publisher beside `specialThemeTimeline`. Capture and clear both under `LIFECYCLE_LOCK`; stop only the captured publisher on the JavaFX thread so an old lifecycle cannot restore a new generation's paints.

- [x] **Step 2: Replace tick-time `applyNow(generation)`**

Advance `rainbowHue`, resolve the current OpenPCL light palette and optional dark mapping, then call the captured publisher for the current decorator root. Do not call `root.setStyle`, `mergePaletteStyle`, `applyNow`, image refresh, or stylesheet installation from the keyframe handler.

- [x] **Step 3: Add an implementation guard**

Assert the Timeline handler delegates to the direct publisher and does not contain `applyNow(generation)`. This complements the JavaFX behavior test by locking the production route.

- [x] **Step 4: Run focused and full tests**

Run:

```powershell
.\gradlew.bat test --tests dev.hmclce.oceantheme.OceanSpecialThemeFrameRateTest -PhmclJar=C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar
.\gradlew.bat clean test packageNpl -PhmclJar=C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar
```

Expected: all tests pass and `build/npl/dev.hmclce.oceantheme-v1.0.0.npl` is rebuilt.

### Task 4: Verify the exact artifact in HMCL CE

**Files:**
- Replace test artifact: `C:/Users/ACX/Documents/HMCL-CE/.worktrees/main-release/HMCL/build/libs/.hmcl/plugins/dev.hmclce.oceantheme.npl`
- Update test grant: `C:/Users/ACX/Documents/HMCL-CE/.worktrees/main-release/HMCL/build/libs/.hmcl/plugin-permissions.json`

- [x] **Step 1: Record and install the rebuilt hash**

Copy the rebuilt NPL to the isolated HMCL test directory and authorize exactly its SHA-256 and declared schema-v4 permissions in that test profile.

- [x] **Step 2: Restart the isolated HMCL build**

Run the `main-release` JAR from its `build/libs` directory and use Windows desktop automation to confirm Ocean Theme is visible and theme 12 is active.

- [x] **Step 3: Observe multiple cycles**

Capture at least twelve seconds of desktop frames. Verify colors advance while the window remains continuously rendered, with no native-theme fallback, white frame, title-image reload, or layout jump. The final capture produced 48 ordered title transitions in 12.003 seconds, no revisited title state, no blank/uniform frame, and no color hold above 300 ms. Light/dark switching and plugin-card hover continued to follow the active frame while fixed red action semantics remained unchanged.

- [x] **Step 4: Commit the focused fix**

```powershell
git add docs/superpowers/plans/2026-08-24-rainbow-css-flicker.md src/main/java/dev/hmclce/oceantheme/OceanDynamicPalettePublisher.java src/main/java/dev/hmclce/oceantheme/OceanThemeService.java src/test/java/dev/hmclce/oceantheme/OceanSpecialThemeFrameRateTest.java
git add src/test/java/dev/hmclce/oceantheme/OceanThemeLifecycleTest.java
git commit -m "Fix rainbow theme CSS flicker"
```
