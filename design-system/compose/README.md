# MDO Fluid — canonical Compose source module

The single canonical Kotlin source is `design-system/compose/com/mdovideo/fluid/FluidEngine.kt`. Acqua compiles it directly. Other apps consume an exact reviewed revision of this file, committed as a local source snapshot, with CI checking the snapshot against the canonical commit before compiling. This avoids mutable dependencies and makes local builds reproducible. The package is `com.mdovideo.fluid`, and the consumer supplies its own MaterialTheme color scheme. No app logic or storage is part of the engine.

Version 1.2: shared gradient panel, accessible content color in light/dark, centered action tile, ring and meter; no decorative waves. No live blur. Consumer palettes and actions remain app-specific. Future updates require an explicit lock revision update and build/visual tests.

The source module lives in Acqua until a dedicated repository can be provisioned. Do not copy/paste independent forks of the engine.
