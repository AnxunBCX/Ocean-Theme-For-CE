# OpenPCL Theme Engine Port Design

## Goal

Replace Ocean Theme's current color-changing implementation with a JavaFX port of OpenPCL's theme engine while preserving Ocean Theme's HMCL CE integration. The light palette, theme definitions, compensated HSL conversion, title-bar gradients, colorful page background, and rainbow update cadence must match OpenPCL commit `5e947bfa596fb893b0d0765f1f7f40fff938e9ec`.

The existing amber warning notice and the cave-message attribution to PCL remain in place. All other uncommitted changes are discarded before implementation.

## Scope

- Support OpenPCL theme IDs `0` through `14` and hidden theme ID `42`.
- Add theme `42` to Ocean Theme's selectable theme list.
- Port OpenPCL's exact per-theme hue, saturation, lightness adjustment, and title-bar hue-delta definitions.
- Port OpenPCL's `FromHSL2` perceptual lightness compensation and `Color1` through `Color8`, `ColorBg0`, and `ColorBg1` formulas.
- Port OpenPCL's title-bar gradient rules, including the special rules for themes `5` and `12`.
- Port OpenPCL's colorful page-background gradient.
- Replace the 60 FPS JavaFX `AnimationTimer` and scene-graph paint ownership system with OpenPCL's 250 ms rainbow refresh model. Theme `12` advances by three hue degrees per refresh in a randomly selected direction for the current process.
- Copy OpenPCL's title-bar images `5.png` through `13.png` and `42.png` unchanged. Preserve the 0.25 opacity rule for theme `13` and the 0.5 opacity rule for the other image themes.
- Preserve Ocean Theme's independent light/dark selector. Light mode is the exact OpenPCL palette. Dark mode is produced by an isolated Ocean-specific mapper so later dark-mode tuning cannot alter the OpenPCL formulas.
- Update third-party notices to identify OpenPCL, its source commit, and its MIT license.

## Architecture

### OpenPclThemeEngine

A package-private pure Java component owns the OpenPCL theme definitions and calculations. It has no JavaFX scene-graph or launcher dependencies. Given a theme ID and custom-theme values, it returns an immutable theme state containing the ten OpenPCL colors, title-bar gradient stops, page-background gradient stops, and title-image metadata.

The engine also owns rainbow state: a one-time random starting hue, a one-time random direction of either `-3` or `+3`, and a deterministic step operation. Tests can construct explicit rainbow state without depending on randomness.

### OceanDarkPaletteMapper

An isolated package-private mapper converts an OpenPCL light theme state to a readable dark palette. It preserves theme hue relationships and title-image selection while mapping surface lightness into Ocean Theme's dark range. Semantic warning, error, success, and fixed white title-bar paints remain outside this mapping.

### OceanThemeService Adapter

`OceanThemeService` remains responsible for persistence, theme selection, custom previews, and publishing JavaFX CSS variables. It delegates all color calculation to `OpenPclThemeEngine` and optional dark conversion to `OceanDarkPaletteMapper`.

Static themes publish once when selection, brightness, or custom values change. Theme `12` uses one JavaFX `Timeline` key frame every 250 ms. Each tick advances the engine state and publishes one complete palette. The existing 60 FPS animation timer, dynamic scene scan, cached foreground/background ownership maps, and per-frame direct Paint pass are removed.

### Title-Bar Assets

OpenPCL's `1200x80` PNG files are stored under the plugin's existing theme resource package. `OceanThemeInstaller` resolves images for IDs `5` through `13` and `42`; all other themes clear the image. Missing or unreadable resources fail closed by hiding the image while leaving the generated title gradient visible.

## Data Flow

1. Load the persisted theme ID, brightness mode, and custom values.
2. Resolve an OpenPCL theme definition, including ID `42`.
3. Calculate the exact OpenPCL light state.
4. If dark mode is selected, pass that state through `OceanDarkPaletteMapper`.
5. Publish the resulting JavaFX CSS variables and title/background gradients.
6. Refresh the title image for the selected theme.
7. For theme `12`, repeat steps 3 through 6 every 250 ms after advancing hue by the stored direction.

## Compatibility And Attribution

The plugin remains schema v4 and version `1.0.0`. Existing persisted IDs `0` through `14` keep their meaning. ID `42` becomes valid without changing existing state files. OpenPCL-derived source and images remain covered by OpenPCL's MIT license; the packaged `NOTICE` records the upstream repository and commit, and the upstream license text is included with distributed artifacts.

## Testing

- Exact theme-definition snapshots for IDs `0` through `14` and `42`.
- `FromHSL2` output fixtures calculated from OpenPCL behavior.
- Exact `Color1` through `Color8`, `ColorBg0`, and `ColorBg1` fixtures.
- Title-gradient fixtures for ordinary themes and special themes `5` and `12`.
- Rainbow tests for three-degree stepping, wraparound, fixed direction, and 250 ms scheduling.
- Dark-mode tests proving the OpenPCL light state is unchanged and that mapped text/surface pairs retain readable contrast.
- Resource tests for all ten `1200x80` title images and opacity selection.
- Regression tests proving the 60 FPS animation timer and scene-graph paint cache no longer exist.
- Existing full plugin tests, schema-v4 NPL validation, and reproducible package hashing.

## Acceptance Criteria

- Light-mode colors and title gradients match OpenPCL's formulas for every supported theme.
- Theme `12` updates at OpenPCL's 250 ms cadence and does not perform a 60 FPS full-scene CSS rewrite.
- Theme `42` is selectable and displays `42.png`.
- Theme images `5.png` through `13.png` and `42.png` are byte-identical to the OpenPCL source files.
- Dark mode remains usable and independently tunable.
- The amber warning notice and PCL cave-message attribution remain unchanged.
- All tests and package validation pass for plugin version `1.0.0`, schema v4.
