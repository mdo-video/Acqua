# MDO Fluid Design 1.0

The shared design specification for Acqua, Rifornimento, DriveBridge and Silent. This directory is the current canonical reference; each application implements a native adapter. No additional runtime dependency.

## Principles
- Apple-inspired soft layered surfaces, restrained gradients and outline icons. No mandatory actual blur.
- Product-specific accents; semantic warning/error/success states are not interchangeable with brand colors.
- 4dp spacing grid, 20dp cards, 26dp floating navigation, 1dp subtle borders.
- Native typefaces, clear typographic hierarchy, accessible contrast, 48dp minimum mobile touch target and 64dp automotive controls where possible.
- Responsive layouts: bottom navigation on phones, rail on larger screens; no fixed pixel scaling. Automotive keeps the projection unobstructed and controls usable while parked.
- Respect existing light/system themes and accessibility settings where supported.
- No changes to application data, audio, transport, power logic, or permissions for styling.

## Native adapters
| App | Platform | Implementation |
|---|---|---|
| Acqua | Android Compose | FluidDesign.kt and Ui.kt |
| Rifornimento | Android Views / web | Ui.java, styles.xml, web/style.css |
| DriveBridge | Android Views | tools/drivebridge_prepare.py (generated receiver home and settings) |
| Silent | Android / Windows Flet | tools/apply_fluid_android.py, desktop/main.py |

Token values in tokens.json describe the default dark palettes. Check screen rendering and contrast on physical devices before declaring visual parity. A separate reusable package/repository is a future distribution step, not a current dependency.
