# OpenPCL Theme Engine Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace Ocean Theme's flowing-color implementation with a tested JavaFX port of OpenPCL's theme formulas, 250 ms rainbow clock, theme 42, and original title-bar images.

**Architecture:** A pure `OpenPclThemeEngine` calculates the exact light palette and gradients from upstream parameters. `OceanDarkPaletteMapper` is the only Ocean-specific color transform, while `OceanThemeService` handles persistence and publishes calculated values to JavaFX CSS on selection changes or the OpenPCL 250 ms rainbow tick.

**Tech Stack:** Java 17, JavaFX 21, JUnit 6, Gradle Kotlin DSL, HMCL CE plugin schema v4.

---

## File Map

- Create `src/main/java/dev/hmclce/oceantheme/OpenPclThemeEngine.java`: pure OpenPCL definitions, `FromHSL2`, palette mixing, gradients, image metadata, and rainbow stepping.
- Create `src/main/java/dev/hmclce/oceantheme/OceanDarkPaletteMapper.java`: isolated dark-mode derivation.
- Create `src/test/java/dev/hmclce/oceantheme/OpenPclThemeEngineTest.java`: upstream formula and definition fixtures.
- Create `src/test/java/dev/hmclce/oceantheme/OceanDarkPaletteMapperTest.java`: isolation and contrast tests.
- Modify `src/main/java/dev/hmclce/oceantheme/OceanThemeService.java`: delegate calculations, accept ID 42, and replace 60 FPS animation with a 250 ms `Timeline`.
- Modify `src/main/java/dev/hmclce/oceantheme/OceanThemeInstaller.java`: load title assets for IDs 5-13 and 42.
- Modify `src/main/resources/dev/hmclce/oceantheme/ocean-theme.css`: consume all four title stops and all three OpenPCL page-background stops.
- Create `src/main/resources/dev/hmclce/oceantheme/themes/{5..13,42}.png`: byte-identical OpenPCL title assets.
- Modify `src/test/java/dev/hmclce/oceantheme/OceanSpecialThemeFrameRateTest.java`: enforce the OpenPCL clock and absence of scene scanning.
- Modify `src/test/java/dev/hmclce/oceantheme/OceanPersonalizationThemeSelectorTest.java`: require selectable theme 42.
- Create `src/test/java/dev/hmclce/oceantheme/OceanTitleThemeAssetTest.java`: verify resource dimensions, hashes, and selection rules.
- Create `THIRD-PARTY-LICENSES/OpenPCL.txt`: package the OpenPCL MIT license.
- Modify `NOTICE`, `build.gradle.kts`, and `src/test/java/dev/hmclce/oceantheme/OceanStoreManifestTest.java`: package and verify attribution.

### Task 1: Restore The Remote Baseline And Commit Preserved Changes

**Files:**
- Restore: `src/main/java/dev/hmclce/oceantheme/OceanThemeService.java`
- Restore: `src/test/java/dev/hmclce/oceantheme/OceanSpecialThemeFrameRateTest.java`
- Preserve: `src/main/resources/dev/hmclce/oceantheme/data/cave-messages.txt`
- Preserve: `src/main/resources/dev/hmclce/oceantheme/ocean-theme.css`
- Preserve: `src/test/java/dev/hmclce/oceantheme/OceanCaveMessagesTest.java`
- Preserve: `src/test/java/dev/hmclce/oceantheme/OceanWarningNoticeStyleTest.java`

- [ ] **Step 1: Restore only the superseded theme-engine experiment**

```powershell
git restore --source=origin/main -- `
  src/main/java/dev/hmclce/oceantheme/OceanThemeService.java `
  src/test/java/dev/hmclce/oceantheme/OceanSpecialThemeFrameRateTest.java
```

- [ ] **Step 2: Verify the retained working-tree scope**

Run:

```powershell
git status --short
git diff --check
```

Expected: only the cave text/test, warning CSS/test, and this plan remain uncommitted; `OceanThemeService.java` has no working-tree diff.

- [ ] **Step 3: Run the preserved regressions**

```powershell
.\gradlew.bat test `
  --tests dev.hmclce.oceantheme.OceanCaveMessagesTest `
  --tests dev.hmclce.oceantheme.OceanWarningNoticeStyleTest `
  -PhmclJar='C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar'
```

Expected: both test classes pass.

- [ ] **Step 4: Commit the two explicitly preserved changes**

```powershell
git add src/main/resources/dev/hmclce/oceantheme/data/cave-messages.txt `
  src/main/resources/dev/hmclce/oceantheme/ocean-theme.css `
  src/test/java/dev/hmclce/oceantheme/OceanCaveMessagesTest.java `
  src/test/java/dev/hmclce/oceantheme/OceanWarningNoticeStyleTest.java
git commit -m "Preserve PCL attribution and warning notice"
```

### Task 2: Port OpenPCL's Pure Light Theme Engine

**Files:**
- Create: `src/test/java/dev/hmclce/oceantheme/OpenPclThemeEngineTest.java`
- Create: `src/main/java/dev/hmclce/oceantheme/OpenPclThemeEngine.java`

- [ ] **Step 1: Write failing definition and HSL2 fixtures**

Create a `@NotNullByDefault` test class with documented test methods and these assertions:

```java
@Test
void exposesEveryOpenPclThemeDefinitionIncludingFortyTwo() {
    assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 42),
            OpenPclThemeEngine.definitions().stream()
                    .map(OpenPclThemeEngine.Definition::id)
                    .toList());
    assertEquals(new OpenPclThemeEngine.Definition(
                    12, "滑稽彩", 0, 65, 0,
                    OpenPclThemeEngine.TitleHueOffsets.ZERO, true, "彩色顶栏"),
            OpenPclThemeEngine.definition(12));
    assertEquals(225, OpenPclThemeEngine.definition(42).hue());
    assertEquals(60, OpenPclThemeEngine.definition(42).saturation());
    assertEquals(-25, OpenPclThemeEngine.definition(42).lightAdjust());
}

@Test
void reproducesOpenPclFromHsl2Fixtures() {
    assertColor("#333e48", OpenPclThemeEngine.fromHsl2(210, 17, 25));
    assertColor("#0f64b8", OpenPclThemeEngine.fromHsl2(210, 85, 45));
    assertColor("#88881d", OpenPclThemeEngine.fromHsl2(60, 65, 45));
    assertColor("#f31697", OpenPclThemeEngine.fromHsl2(325, 90, 55));
}
```

- [ ] **Step 2: Run the tests and verify RED**

```powershell
.\gradlew.bat test --tests dev.hmclce.oceantheme.OpenPclThemeEngineTest `
  -PhmclJar='C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar'
```

Expected: compilation fails because `OpenPclThemeEngine` does not exist.

- [ ] **Step 3: Implement definitions and exact compensated HSL conversion**

Create a `@NotNullByDefault` package-private final class. Use records instead of mutable arrays:

```java
/// Calculates OpenPCL palettes without depending on JavaFX controls or HMCL state.
@NotNullByDefault
final class OpenPclThemeEngine {
    /// OpenPCL's rainbow theme identifier.
    static final int RAINBOW_THEME_ID = 12;
    /// OpenPCL's rainbow refresh interval in milliseconds.
    static final int RAINBOW_INTERVAL_MILLIS = 250;
    /// OpenPCL's hue movement per rainbow refresh.
    static final int RAINBOW_STEP_DEGREES = 3;

    /// Immutable upstream theme definitions in selector order.
    private static final @Unmodifiable List<Definition> DEFINITIONS = List.of(
            new Definition(0, "龙猫蓝", 210, 85, 0, TitleHueOffsets.ZERO, false, "默认主题"),
            new Definition(1, "甜柠青", 180, 60, 0, TitleHueOffsets.ZERO, false, ""),
            new Definition(2, "小草绿", 130, 50, 0, new TitleHueOffsets(5, -5, 5), false, ""),
            new Definition(3, "菠萝黄", 60, 65, 0, new TitleHueOffsets(-5, 10, -5), false, ""),
            new Definition(4, "橡木棕", 20, 50, -5, new TitleHueOffsets(-5, 10, -5), false, ""),
            new Definition(5, "玄素黑", 225, 10, -20, TitleHueOffsets.ZERO, true, "低饱和暗色"),
            new Definition(6, "铁杆粉", 345, 95, 15, TitleHueOffsets.ZERO, false, ""),
            new Definition(7, "神秘紫", 270, 70, -5, new TitleHueOffsets(15, 0, 15), false, ""),
            new Definition(8, "秋仪金", 50, 80, 5, TitleHueOffsets.ZERO, false, ""),
            new Definition(9, "活跃橙", 25, 90, 5, TitleHueOffsets.ZERO, false, ""),
            new Definition(10, "跳票红", 0, 80, 0, new TitleHueOffsets(-10, 10, -10), false, ""),
            new Definition(11, "极客蓝", 230, 70, -10, new TitleHueOffsets(-10, 10, -10), false, ""),
            new Definition(12, "滑稽彩", 0, 65, 0, TitleHueOffsets.ZERO, true, "彩色顶栏"),
            new Definition(13, "欧皇彩", 325, 90, 0, new TitleHueOffsets(-10, 0, 15), true, "高亮顶栏"),
            new Definition(14, "自定义", 180, 80, 0, TitleHueOffsets.ZERO, true, "色调、饱和度、明度可调"),
            new Definition(42, "星空蓝", 225, 60, -25, TitleHueOffsets.ZERO, true, "OpenPCL 主题")
    );

    /// Converts OpenPCL's hue-compensated HSL coordinates to JavaFX color.
    static Color fromHsl2(double hue, double saturation, double lightness) {
        double normalizedHue = (hue + 3_600_000.0) % 360.0;
        if (saturation == 0.0) {
            return fromHsl(normalizedHue, 0.0, lightness);
        }
        double[] compensation = {0.10, -0.06, -0.30, -0.19, -0.15, -0.24,
                -0.32, -0.09, 0.18, 0.05, -0.12, -0.02, 0.10, -0.06};
        double sector = normalizedHue / 30.0;
        int index = (int) Math.floor(sector);
        double center = 50.0 - ((1.0 - sector + index) * compensation[index]
                + (sector - index) * compensation[index + 1]) * saturation;
        double adjusted = (lightness < center
                ? lightness / center
                : 1.0 + (lightness - center) / (100.0 - center)) * 50.0;
        return fromHsl(normalizedHue, saturation, adjusted);
    }
}
```

Every class, record, field, and method added in this Java file receives `///` documentation. `definitions()` returns the unmodifiable list; `definition(int)` returns ID 0 when the requested ID is unknown.

- [ ] **Step 4: Run the fixtures and verify GREEN**

Run the Task 2 test command. Expected: all current fixtures pass.

- [ ] **Step 5: Add failing palette, gradient, and rainbow fixtures**

```java
@Test
void calculatesTheOpenPclDragonCatPalette() {
    OpenPclThemeEngine.Palette palette = OpenPclThemeEngine.calculate(
            new OpenPclThemeEngine.Request(0, 180, 80, 20, 90, 0));
    assertColors(palette.colors(), "#333e48", "#0f64b8", "#127ae1", "#3c96ef",
            "#90c3f6", "#cde4fb", "#e3f0fd", "#eef6fe");
    assertColor("#73abe3", palette.backgroundAccent());
    assertEquals(190.0 / 255.0, palette.backgroundOverlay().getOpacity(), 0.0001);
}

@Test
void usesOpenPclSpecialTitleAndPageGradients() {
    OpenPclThemeEngine.Palette rainbow = OpenPclThemeEngine.calculate(
            new OpenPclThemeEngine.Request(12, 180, 80, 20, 90, 120));
    assertEquals(List.of(0.0, 0.33, 0.67, 1.0),
            rainbow.titleStops().stream().map(OpenPclThemeEngine.ColorStop::offset).toList());
    assertEquals(List.of(-0.1, 0.4, 1.1),
            rainbow.pageStops().stream().map(OpenPclThemeEngine.ColorStop::offset).toList());
}

@Test
void advancesRainbowByOneFixedOpenPclStep() {
    assertEquals(3, OpenPclThemeEngine.advanceRainbowHue(0, 3));
    assertEquals(357, OpenPclThemeEngine.advanceRainbowHue(0, -3));
    assertEquals(0, OpenPclThemeEngine.advanceRainbowHue(357, 3));
}
```

- [ ] **Step 6: Run the expanded tests and verify RED**

Expected: failures report missing `calculate`, palette records, and rainbow stepping.

- [ ] **Step 7: Implement palette calculation**

Use OpenPCL's formulas exactly:

```java
Color c1 = fromHsl2(hue, saturation * 0.2, 25.0 + lightAdjust * 0.3);
Color c2 = fromHsl2(hue, saturation, 45.0 + lightAdjust);
Color c3 = fromHsl2(hue, saturation, 55.0 + lightAdjust);
Color c4 = fromHsl2(hue, saturation, 65.0 + lightAdjust);
Color c5 = fromHsl2(hue, saturation, 80.0 + lightAdjust * 0.4);
Color c6 = fromHsl2(hue, saturation, 91.0 + lightAdjust * 0.1);
Color c7 = fromHsl2(hue, saturation, 95.0);
Color c8 = fromHsl2(hue, saturation, 97.0);
Color bg0 = mix(c4, 0.4, c5, 0.4, Color.rgb(166, 166, 166), 0.2);
Color bg1 = new Color(c7.getRed(), c7.getGreen(), c7.getBlue(), 190.0 / 255.0);
```

Build title stops with OpenPCL offsets and `fromHsl2`: theme 5 uses `(0, 25)`, `(0.5, 15)`, `(1, 25)`; theme 12 uses hue offsets `-21/-7/+7/+21`, lightness `53/47/47/53`, and offsets `0/.33/.67/1`; other themes use their `TitleHueOffsets` with lightness `48/54/48`. Build page stops at `-.1/.4/1.1` using OpenPCL's `hue - 20`, `hue`, and `hue + 20` formulas.

- [ ] **Step 8: Run Task 2 tests and commit**

```powershell
.\gradlew.bat test --tests dev.hmclce.oceantheme.OpenPclThemeEngineTest `
  -PhmclJar='C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar'
git add src/main/java/dev/hmclce/oceantheme/OpenPclThemeEngine.java `
  src/test/java/dev/hmclce/oceantheme/OpenPclThemeEngineTest.java
git commit -m "Port OpenPCL light theme calculations"
```

Expected: test class passes and the commit contains only the engine and its test.

### Task 3: Isolate The Ocean Dark Palette

**Files:**
- Create: `src/test/java/dev/hmclce/oceantheme/OceanDarkPaletteMapperTest.java`
- Create: `src/main/java/dev/hmclce/oceantheme/OceanDarkPaletteMapper.java`

- [ ] **Step 1: Write failing isolation and contrast tests**

```java
@Test
void mapsDarkColorsWithoutMutatingTheOpenPclLightPalette() {
    OpenPclThemeEngine.Palette light = OpenPclThemeEngine.calculate(
            new OpenPclThemeEngine.Request(0, 180, 80, 20, 90, 0));
    List<Color> before = List.copyOf(light.colors());
    OceanDarkPaletteMapper.Palette dark = OceanDarkPaletteMapper.map(light);
    assertEquals(before, light.colors());
    assertTrue(contrast(dark.text(), dark.card()) >= 4.5);
    assertTrue(contrast(dark.text(), dark.pageStops().get(1).color()) >= 4.5);
}

@Test
void preservesThemeIdentityAndTitleImageMetadata() {
    OpenPclThemeEngine.Palette light = OpenPclThemeEngine.calculate(
            new OpenPclThemeEngine.Request(42, 180, 80, 20, 90, 0));
    OceanDarkPaletteMapper.Palette dark = OceanDarkPaletteMapper.map(light);
    assertEquals(42, dark.themeId());
    assertEquals(42, dark.titleImageId());
    assertEquals(0.5, dark.titleImageOpacity());
}
```

- [ ] **Step 2: Run and verify RED**

Expected: compilation fails because `OceanDarkPaletteMapper` does not exist.

- [ ] **Step 3: Implement the isolated mapper**

Create a documented `@NotNullByDefault` final class. Preserve metadata and derive dark colors from the source palette's resolved hue, saturation, and light adjustment. Use the remote Ocean dark ranges as the initial mapping:

```java
Color color1 = OpenPclThemeEngine.fromHsl2(hue, saturation * 0.6, 35.0 + lightAdjust * 0.2);
Color color2 = OpenPclThemeEngine.fromHsl2(hue, saturation * 0.7, 40.0 + lightAdjust * 0.5);
Color color3 = OpenPclThemeEngine.fromHsl2(hue, saturation * 0.8, 48.0 + lightAdjust * 0.5);
Color color4 = OpenPclThemeEngine.fromHsl2(hue, saturation * 0.8, 55.0 + lightAdjust * 0.5);
Color color5 = OpenPclThemeEngine.fromHsl2(hue, saturation * 0.5, 30.0);
Color color6 = OpenPclThemeEngine.fromHsl2(hue, saturation * 0.4, 22.0);
Color color7 = OpenPclThemeEngine.fromHsl2(hue, saturation * 0.3, 16.0);
Color color8 = OpenPclThemeEngine.fromHsl2(hue, saturation * 0.2, 12.0);
Color text = Color.web("#edf3fb");
```

Use dark page stops at lightness `12/10/9`, set sidebar to `color7`, card to `color6`, and retain the source title stop hues with dark title lightness `25/22/25` (theme 12 uses `25` for all four stops). Keep this mapping in this file only.

- [ ] **Step 4: Run mapper and engine tests, then commit**

```powershell
.\gradlew.bat test `
  --tests dev.hmclce.oceantheme.OpenPclThemeEngineTest `
  --tests dev.hmclce.oceantheme.OceanDarkPaletteMapperTest `
  -PhmclJar='C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar'
git add src/main/java/dev/hmclce/oceantheme/OceanDarkPaletteMapper.java `
  src/test/java/dev/hmclce/oceantheme/OceanDarkPaletteMapperTest.java
git commit -m "Add isolated Ocean dark palette mapping"
```

### Task 4: Replace The JavaFX Theme Service And Rainbow Clock

**Files:**
- Modify: `src/test/java/dev/hmclce/oceantheme/OceanSpecialThemeFrameRateTest.java`
- Modify: `src/main/java/dev/hmclce/oceantheme/OceanThemeService.java`
- Modify: `src/main/resources/dev/hmclce/oceantheme/ocean-theme.css`

- [ ] **Step 1: Replace animation tests with the OpenPCL contract**

The new tests must assert:

```java
@Test
void usesOpenPclsQuarterSecondRainbowClockWithoutSceneGraphPaintOverrides() throws IOException {
    String source = Files.readString(Path.of("src/main/java/dev/hmclce/oceantheme/OceanThemeService.java"));
    assertEquals(250, OceanThemeService.specialRefreshIntervalMillis());
    assertTrue(source.contains("new Timeline("));
    assertTrue(source.contains("Duration.millis(OpenPclThemeEngine.RAINBOW_INTERVAL_MILLIS)"));
    assertFalse(source.contains("AnimationTimer"));
    assertFalse(source.contains("refreshSpecialSurfaces"));
    assertFalse(source.contains("AnimatedSurface"));
    assertFalse(source.contains("AnimatedForeground"));
}

@Test
void acceptsAndPersistsOpenPclThemeFortyTwo() throws Exception {
    OceanThemeService.initialize(dataDirectory);
    OceanThemeService.applyTheme(42);
    assertEquals(42, OceanThemeService.currentThemeId());
    assertEquals("42", savedState().getProperty("themeId"));
    OceanThemeService.initialize(dataDirectory);
    assertEquals(42, OceanThemeService.currentThemeId());
}
```

- [ ] **Step 2: Run and verify RED**

Expected: the old service still reports 60 FPS, contains `AnimationTimer`, and clamps persisted IDs to 14.

- [ ] **Step 3: Replace service-owned formulas and animation state**

Use these fields:

```java
@Nullable
private static Timeline specialThemeTimeline;
private static int rainbowHue;
private static int rainbowStep;
private static boolean rainbowInitialized;
```

On first theme-12 activation initialize `rainbowHue` in `[0, 359]` and `rainbowStep` to `-3` or `+3`. Do not reset those values when the timeline stops. Configure the timeline exactly once:

```java
Timeline timeline = new Timeline(new KeyFrame(
        Duration.millis(OpenPclThemeEngine.RAINBOW_INTERVAL_MILLIS),
        event -> {
            if (themeId != OpenPclThemeEngine.RAINBOW_THEME_ID || temporaryPaletteActive) {
                return;
            }
            rainbowHue = OpenPclThemeEngine.advanceRainbowHue(rainbowHue, rainbowStep);
            applyNow();
        }
));
timeline.setCycleCount(Animation.INDEFINITE);
```

`applyToDecorator` creates an `OpenPclThemeEngine.Request`, calculates the exact light palette, maps it through `OceanDarkPaletteMapper` only in dark mode, publishes CSS variables, refreshes the title image, and ensures the timeline state matches the selected theme. Remove all direct background/foreground mutation code, scene traversal, special selectors, style ownership keys, elapsed-time calculations, and 60 FPS methods.

Update persistence to validate with `themeById(parse(themeValue, 0))` instead of clamping to `0..14`, so ID `42` round-trips.

- [ ] **Step 4: Publish each engine-produced gradient without changing its stop count**

Add a `cssLinearGradient` serializer that emits percentages directly from `ColorStop.offset()`. Publish `-ocean-title-background` with direction `to right` and `-ocean-page-background` with OpenPCL's `from 90% 0% to 10% 100%` vector. This preserves theme 5's three stops, theme 12's four stops, and the normal three-stop title gradient.

Change CSS to consume the complete looked-up Paint values:

```css
.ocean-theme-root .jfx-tool-bar {
    -fx-background-color: -ocean-title-background;
}

.ocean-theme-root .jfx-decorator-content-container {
    -fx-background-color: -ocean-page-background;
}
```

Apply `-ocean-page-background` to Ocean shell page/canvas selectors that currently reconstruct the two-stop background. Keep the individual `-ocean-title-*` and `-ocean-bg-*` colors for third-party page compatibility, but do not use them to reconstruct a gradient with the wrong offsets.

- [ ] **Step 5: Run targeted tests and commit**

```powershell
.\gradlew.bat test `
  --tests dev.hmclce.oceantheme.OceanSpecialThemeFrameRateTest `
  --tests dev.hmclce.oceantheme.OceanBrightnessModeTest `
  --tests dev.hmclce.oceantheme.OceanPluginComponentThemeTest `
  --tests dev.hmclce.oceantheme.OceanPopupThemeTest `
  -PhmclJar='C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar'
git add src/main/java/dev/hmclce/oceantheme/OceanThemeService.java `
  src/main/resources/dev/hmclce/oceantheme/ocean-theme.css `
  src/test/java/dev/hmclce/oceantheme/OceanSpecialThemeFrameRateTest.java
git commit -m "Use OpenPCL theme state and rainbow cadence"
```

### Task 5: Add Theme 42 And Original Title Assets

**Files:**
- Modify: `src/test/java/dev/hmclce/oceantheme/OceanPersonalizationThemeSelectorTest.java`
- Create: `src/test/java/dev/hmclce/oceantheme/OceanTitleThemeAssetTest.java`
- Modify: `src/main/java/dev/hmclce/oceantheme/OceanThemeInstaller.java`
- Create: `src/main/resources/dev/hmclce/oceantheme/themes/5.png`
- Create: `src/main/resources/dev/hmclce/oceantheme/themes/6.png`
- Create: `src/main/resources/dev/hmclce/oceantheme/themes/7.png`
- Create: `src/main/resources/dev/hmclce/oceantheme/themes/8.png`
- Create: `src/main/resources/dev/hmclce/oceantheme/themes/9.png`
- Create: `src/main/resources/dev/hmclce/oceantheme/themes/10.png`
- Create: `src/main/resources/dev/hmclce/oceantheme/themes/11.png`
- Create: `src/main/resources/dev/hmclce/oceantheme/themes/12.png`
- Create: `src/main/resources/dev/hmclce/oceantheme/themes/13.png`
- Create: `src/main/resources/dev/hmclce/oceantheme/themes/42.png`

- [ ] **Step 1: Write failing selector and asset tests**

Update the selector expectation to 16 choices and require ID 42. Add a resource test with this canonical hash map:

```java
private static final Map<Integer, String> EXPECTED_HASHES = Map.ofEntries(
        Map.entry(5, "9D03BF2261B2EF332618163F439528742AE6286FACA092931E7102D8E997EF41"),
        Map.entry(6, "1F9CE6E2CD4219AA957F4E47FA60B101AA040E54208A440887CAA2DA5D0E1AD1"),
        Map.entry(7, "75295EACF099A648E7E3855129648A3DE30E2A01A7E6664E08F0CA33A8ED1E27"),
        Map.entry(8, "FD49BCD281A63D1676E50EA93210B9CDE133718F075BD1E8B94AABFC96CC42FD"),
        Map.entry(9, "E8E6A4593E1211B8AB0E7662BC3DA89A3772D8C516AF93DC3F2BB22C0552C924"),
        Map.entry(10, "106218FA89AB5DE00AB4F2F6253655B32AE43DED501FADBEBFFE33520BFB8AA3"),
        Map.entry(11, "607AAADA4B6596714400BE1367DEA5E2046E0038ADD29B3E9563F15AD2195FF7"),
        Map.entry(12, "DDC5B83EC1B3C44FB74C956D61EEA2354119AB800AEB222A2EEC0118A9AE507D"),
        Map.entry(13, "1D97D73B20BB903196A7C2C64C78328EEA03D132B9ADF749D74C41B61AC5E682"),
        Map.entry(42, "53F7058E10C46D019387ECF557F9C0B088E767033CA7B312D50FFC4FC9BB947C")
);
```

For every file, load bytes from `themes/<id>.png`, assert SHA-256, parse PNG IHDR bytes 16-23, and assert `1200x80`.

- [ ] **Step 2: Run and verify RED**

Expected: selector has 15 choices and every title image resource is missing.

- [ ] **Step 3: Copy the exact upstream binaries**

```powershell
$source = 'C:\Users\ACX\AppData\Local\Temp\codex-openpcl-reference-5e947bf\Plain Craft Launcher 2\Images\Themes'
$target = 'src\main\resources\dev\hmclce\oceantheme\themes'
New-Item -ItemType Directory -Force -Path $target | Out-Null
5,6,7,8,9,10,11,12,13,42 | ForEach-Object {
    Copy-Item -LiteralPath (Join-Path $source "$_.png") -Destination (Join-Path $target "$_.png")
}
```

- [ ] **Step 4: Extend title image selection**

Replace the range-only condition with:

```java
boolean hasTitleImage = themeId >= 5 && themeId <= 13 || themeId == 42;
URL resource = hasTitleImage
        ? OceanThemeInstaller.class.getResource("themes/" + themeId + ".png")
        : null;
```

Keep opacity `0.25` only for ID 13 and `0.50` for every other image theme.

- [ ] **Step 5: Run tests and commit**

```powershell
.\gradlew.bat test `
  --tests dev.hmclce.oceantheme.OceanPersonalizationThemeSelectorTest `
  --tests dev.hmclce.oceantheme.OceanTitleThemeAssetTest `
  -PhmclJar='C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar'
git add src/main/java/dev/hmclce/oceantheme/OceanThemeInstaller.java `
  src/main/resources/dev/hmclce/oceantheme/themes `
  src/test/java/dev/hmclce/oceantheme/OceanPersonalizationThemeSelectorTest.java `
  src/test/java/dev/hmclce/oceantheme/OceanTitleThemeAssetTest.java
git commit -m "Add OpenPCL title themes and theme 42"
```

### Task 6: Package OpenPCL Attribution And License

**Files:**
- Create: `THIRD-PARTY-LICENSES/OpenPCL.txt`
- Modify: `NOTICE`
- Modify: `build.gradle.kts`
- Modify: `src/test/java/dev/hmclce/oceantheme/OceanStoreManifestTest.java`

- [ ] **Step 1: Write a failing package-attribution test**

Extend `packagesThirdPartyNoticesWithTheBinary()` to assert both package layers contain `THIRD-PARTY-LICENSES/OpenPCL.txt`. Extend metadata assertions to require `NOTICE` to contain:

```text
OpenPCL: https://github.com/CortexaX/OpenPCL
Source commit: 5e947bfa596fb893b0d0765f1f7f40fff938e9ec
Copyright (c) 2026 CortexaX
```

- [ ] **Step 2: Run and verify RED**

Expected: the upstream license entry is absent from both package layers.

- [ ] **Step 3: Add the exact OpenPCL MIT text and packaging rules**

Copy OpenPCL's `LICENCE` byte-for-byte to `THIRD-PARTY-LICENSES/OpenPCL.txt`. Add the upstream URL, commit, copyright, formula source, and title-image path to `NOTICE`.

Add to `tasks.jar` and `tasks.packageNpl`:

```kotlin
from("THIRD-PARTY-LICENSES") {
    into("THIRD-PARTY-LICENSES")
}
```

- [ ] **Step 4: Rebuild, test, and commit**

```powershell
.\gradlew.bat test --tests dev.hmclce.oceantheme.OceanStoreManifestTest --rerun-tasks `
  -PhmclJar='C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar'
git add THIRD-PARTY-LICENSES/OpenPCL.txt NOTICE build.gradle.kts `
  src/test/java/dev/hmclce/oceantheme/OceanStoreManifestTest.java
git commit -m "Package OpenPCL attribution"
```

### Task 7: Full Verification And Version 1.0.0 Package

**Files:**
- Verify: `plugin.json`
- Verify: `build/npl/dev.hmclce.oceantheme-v1.0.0.npl`

- [ ] **Step 1: Check repository scope and metadata**

```powershell
git diff --check
git status --short
$manifest = Get-Content -Raw plugin.json | ConvertFrom-Json
if ($manifest.schemaVersion -ne 4 -or $manifest.version -ne '1.0.0') { throw 'Unexpected plugin metadata' }
```

Expected: no whitespace errors, the implementation working tree is clean, schema is 4, and version is 1.0.0.

- [ ] **Step 2: Run the complete test suite**

```powershell
.\gradlew.bat test --rerun-tasks `
  -PhmclJar='C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar'
```

Expected: all tests pass with no failed or skipped tests.

- [ ] **Step 3: Build and validate the release package**

```powershell
.\gradlew.bat packageNpl --rerun-tasks `
  -PhmclJar='C:\Users\ACX\Documents\HMCL-CE\.worktrees\main-release\HMCL\build\libs\HMCL-CE-26.8-beta.SNAPSHOT.jar'
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\validate-npl.ps1 `
  -Package .\build\npl\dev.hmclce.oceantheme-v1.0.0.npl
Get-FileHash .\build\npl\dev.hmclce.oceantheme-v1.0.0.npl -Algorithm SHA256
```

Expected: Gradle and validator exit 0; report the validator's size and SHA-256.

- [ ] **Step 4: Inspect the final history and package contents**

```powershell
git status --short
git log --oneline origin/main..HEAD
tar -tf .\build\npl\dev.hmclce.oceantheme-v1.0.0.npl
```

Expected: no accidental HMCL CE source edits; package contains schema-v4 `plugin.json`, `LICENSE`, `NOTICE`, OpenPCL license, plugin JAR, and all ten title images inside the JAR.
