# Ocean Theme for HMCL CE

Ocean Theme is a JavaFX and SpongePowered Mixin plugin for HMCL CE. It provides an alternate Ocean visual style, navigation, animations, and plugin UI integration.

## Requirements

- HMCL CE plugin API schema v4
- HMCL CE `>=26.8-beta`
- Java 17 or later

The plugin uses Mixins, so enabling, disabling, updating, or uninstalling it requires an HMCL CE restart.

## Build

Build HMCL CE first, then pass its runnable fat JAR through `HMCL_JAR` or `-PhmclJar`.

```powershell
$env:HMCL_JAR = 'C:\path\to\HMCL-CE\HMCL\build\libs\HMCL-CE-26.8.SNAPSHOT.jar'
.\gradlew.bat clean test packageNpl
```

The package is created at `build/npl/dev.hmclce.oceantheme-v1.0.0.npl`.

## Install

Install the `.npl` from the GitHub Release through the HMCL CE plugin manager, then restart HMCL CE.

## Plugin integration

Ocean Theme supports third-party pages registered through HMCL CE's standard
`PluginContext.registerSidebarPage(...)` API. When Ocean Theme is enabled, it
shows these entries in the `More` sidebar after `Lobby` and loads their JavaFX
content in the right-hand area. The supported integration path, schema-v4
requirements, and the compatibility status of Ocean's internal APIs are in the
[Wiki](https://github.com/AnxunBCX/Ocean-Theme-For-CE/wiki).

## License and Attribution

Ocean Theme is released under the [MIT License](LICENSE). Its source and visual design reference [Plain Craft Launcher (PCL)](https://github.com/Meloong-Git/PCL) and [PCL2-Nex](https://github.com/PCL-Nex-Developer/PCL2-Nex). Their rights remain with their respective owners; see [NOTICE](NOTICE) for the full acknowledgement. Ocean Theme is independent software and is neither an official PCL/PCL2-Nex release nor endorsed by either project.

## Community Discovery

The repository publishes an HMCL CE Store schema-v2 `manifest.json` and uses the GitHub topic `hmclce`, enabling community discovery after the `v1.0.0` release is published.
