# Electric Calculator

An Android app that estimates a monthly electricity bill using block tariff rates, applies a rebate, and keeps a history of saved bills.

Built for **ICT602 – Mobile Technology and Development** (individual assignment) by **Nur Amirah Izzati Binti Mohd Said** (2021439618).

<p>
  <img src="docs/screenshots/main.png" width="200" alt="Main page" />
  <img src="docs/screenshots/result.png" width="200" alt="Result" />
  <img src="docs/screenshots/breakdown.png" width="200" alt="Bill breakdown" />
</p>
<p>
  <img src="docs/screenshots/saved-bills.png" width="200" alt="Saved bills" />
  <img src="docs/screenshots/detail.png" width="200" alt="Bill details" />
  <img src="docs/screenshots/edit.png" width="200" alt="Edit bill" />
  <img src="docs/screenshots/about.png" width="200" alt="About page" />
</p>

## Download and demo

- **APK:** [Latest release](https://github.com/miratie-hub/ElectricCalculator/releases/latest) – download `ElectricCalculator-v1.0.apk` and open it on an Android 7.0+ phone.
- **Demo video:** YouTube link coming soon.

## Features

- **Inputs:** month (dropdown), electricity used in kWh (1 – 1000), rebate (0 – 5% slider).
- **Outputs:** total charges and final cost after rebate, with a per-block breakdown.
- **Saved bills:** stored in a local SQLite database and listed by month (month + final cost).
- **Bill details:** view, edit (with a live preview of the new cost) or delete (with Undo).
- **About page:** student details, app website link, how-to-use steps and the tariff rates.
- **Helpful design:** step-by-step layout, inline error messages, a live tariff-block notice, energy-saving tips and confirmation dialogs.

## Tariff rates

| Block | Units (kWh) | Rate (sen/kWh) |
|-------|-------------|----------------|
| 1     | 1 – 200     | 21.8           |
| 2     | 201 – 300   | 33.4           |
| 3     | 301 – 600   | 51.6           |
| 4     | 601 – 1000  | 54.6           |

Example: 467 kWh = 200 × 21.8 + 100 × 33.4 + 167 × 51.6 sen = **RM 163.17**; with a 5% rebate the final cost is **RM 155.01**.

## How to use

1. Pick the **month**.
2. Enter the **units used** (1 – 1000 kWh).
3. Slide to set the **rebate** (0 – 5%).
4. Tap **Calculate** to see the total charges and final cost.
5. Tap **Save to my bills**.
6. Open **Bills** to view, edit or delete a saved bill.

## Tech

- Java, XML layouts, Material Components (Material 3)
- SQLite (`SQLiteOpenHelper`) for storage
- `BigDecimal` for money calculations, with JUnit tests for the tariff logic
- Min SDK 24, target SDK 35

## Build

Open the project in Android Studio and run the `app` configuration, or from the command line:

```
gradlew assembleDebug
gradlew testDebugUnitTest
```
