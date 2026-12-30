# Calculator

An Android calculator built with Jetpack Compose and GPU glass refraction, inspired by the iOS 18 and iOS 26 Calculator.

## Features

### Calculator modes
- Basic (4x5): full expression entry, live preview, operator precedence (PEMDAS), implicit multiplication, iOS percentage rules (`200 + 10% = 220`), repeat `=`, and tap-to-place cursor editing anywhere inside an expression.
- Scientific (30 keys): `Deg`/`Rad` switching, `2nd` inverse and hyperbolic functions, memory (`mc`, `m+`, `m-`, `mr`), powers, roots, logs, factorials, and `EE` notation. In portrait, the scientific pad opens above capsule keys; in landscape, it switches to a 10x5 grid with shared bounds transitions.
- Unit and currency converter: toggled from the mode menu. It shows two rows with a swap button across nine categories: Currency (offline USD reference rates), Length, Weight, Temperature, Area, Volume, Speed, Time, and Data. Expressions entered on the top row evaluate and convert live on the bottom row.
- Math Notes: supports variables (`harga = 25000`), inline results on lines ending with `=`, and interactive 2D plots for functions like `y = sin(x) * 2` or `y = x^2 - 4` with zoom buttons and touch coordinate scrubbing.

### Interface and history
- AMOLED Dark and Light themes: `#000000` in Dark mode and `#F2F2F7` in Light mode.
- Liquid glass layers: uses `io.github.kyant0:backdrop` and `io.github.kyant0:shapes`. Overlays (History sheet, Mode menu, Unit picker, and toasts) blur and refract the live calculator behind them, while cards and pills inside those overlays use tonal glass so background keys do not bleed through the text.
- History sheet: opens at medium height in portrait and drags up to full height or down to close. Supports swipe left to delete a row, copy, recall with the original expression, and slide to clear all in Edit mode. History and Math Notes are saved locally on the device.

## Tech stack

| Layer | Implementation |
| :--- | :--- |
| Language | Kotlin 2.5.0 (JVM 17 target) |
| UI | Jetpack Compose (BOM 2026.12.00), Material 3 |
| Glass and shapes | `io.github.kyant0:backdrop:2.0.2`, `io.github.kyant0:shapes:1.2.1` |
| Architecture | Unidirectional data flow (`ViewModel` + `StateFlow` + pure Kotlin reducers) |
| Precision | `BigDecimal` (`DECIMAL128`) for core arithmetic |
| Minimum SDK | Android 8.0 (API 26); full AGSL refraction runs on Android 13+ (API 33) |

## Project layout

```text
app/src/main/java/com/uiui/calculator/
├── MainActivity.kt
├── data/
│   ├── HistoryEntry.kt
│   ├── HistoryRepository.kt
│   └── MathNotesRepository.kt
├── domain/
│   ├── AngleUnit.kt
│   ├── CalculatorMathEngine.kt
│   ├── CalculatorReducer.kt
│   ├── CalculatorToken.kt
│   ├── ExpressionFormatter.kt
│   ├── MathNotesEngine.kt
│   └── UnitConverter.kt
├── ui/
│   ├── CalculatorAction.kt
│   ├── CalculatorScreen.kt
│   ├── CalculatorUiState.kt
│   ├── CalculatorViewModel.kt
│   └── components/
│       ├── BasicKeypad.kt
│       ├── CalculatorButton.kt
│       ├── CalculatorDisplay.kt
│       ├── CalculatorGlyphs.kt
│       ├── HistoryGlassSheet.kt
│       ├── MathNotesScreen.kt
│       ├── ModeMenuPopover.kt
│       ├── ScientificKeypad.kt
│       ├── TopGlassToolbar.kt
│       └── UnitConverterDisplay.kt
└── theme/
    ├── FlexInteraction.kt
    ├── GlassActionButton.kt
    ├── GlassColors.kt
    ├── GlassControls.kt
    ├── GlassEffect.kt
    ├── GlassSpring.kt
    ├── GlassTheme.kt
    ├── GlassTraits.kt
    └── GlassTypography.kt
```

## Build and test

Requires Android SDK (API 36/37) and JDK 17 or 21.

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The debug APK is output to `app/build/outputs/apk/debug/app-debug.apk`. Unit tests cover expression parsing, percentage rules, cursor editing, unit conversions, Math Notes graphing, spring math, and History sheet detents.

## Credits

- Author: [Achmadh7](https://github.com/Achmadh7)
- [AndroidLiquidGlass (Backdrop & Shapes)](https://github.com/Kyant0/AndroidLiquidGlass) by Kyant (`io.github.kyant0:backdrop`, `io.github.kyant0:shapes`) for Compose backdrop capture, blur, vibrancy, lens refraction, chromatic aberration, and G2 continuous shapes.
- [Liquid Glass UI](https://liquidglass.onemorethink.dev/) by Bilal Gürşen for the interaction patterns (press swell with touch highlights, grouped glass buttons, sliding tab lenses, slide to confirm, and toast sweeps).

## License

Licensed under the [Apache License 2.0](LICENSE).

Copyright © 2026 HenshinOS · Achmadh7.
