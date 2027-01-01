# EWB Android

An Android-first circuit workbench inspired by the classic Electronics Workbench workflow.

> This is an independent implementation. It does not contain or redistribute proprietary EWB source code, assets, or circuit models.

## Project direction

- Landscape-first workspace.
- Familiar workbench layout: top command bar, left component palette, central schematic canvas, bottom status area.
- Touch interactions designed for phones and tablets.
- Real circuit simulation is a core requirement; visual placeholders must never be presented as working instruments or simulation results.

## Current milestone

The initial Android project establishes the landscape UI and interactive schematic canvas. It is an early foundation, **not yet a complete EWB replacement** and not yet suitable for school calculations.

## Build

Open this repository in Android Studio (JDK 17, Android SDK 35), or run:

```bash
gradle assembleDebug
```

The generated APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Planned milestones

1. Workbench shell and touch canvas.
2. Component models, terminals, wire routing, selection, undo/redo, and native project format.
3. Verified analog simulation engine integration.
4. Digital and mixed-signal simulation.
5. Functional instruments and measurement validation.
6. Compatibility and regression tests against documented school circuits.

## Accuracy policy

A component or instrument is marked implemented only when its behavior is connected to the model/simulator and covered by tests. No fabricated readings.
