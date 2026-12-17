# KHARCHA

**A private, offline-first expense tracker for Android.**

KHARCHA is an early-stage Android app for recording income and expenses locally. It currently supports manual transaction entry and a simple dashboard backed by a Room database.

## Current functionality

- [x] Add an expense manually.
- [x] Add income manually.
- [x] Store transactions locally with Room.
- [x] View recent transactions.
- [x] See all-time expense and income totals.
- [x] Keep transaction data on-device; no account or network connection is required by the current app.
- [x] Build and run unit tests through GitHub Actions.
- [x] Optional on-device SMS inbox scanning after explicit permission.
- [x] Review and select recognized UPI transactions before importing.
- [x] Store approved SMS imports locally with duplicate protection.
- [x] Download a debug APK from the workflow artifacts for device testing.

## Not implemented yet

- [ ] Edit or delete transactions.
- [ ] Search, filters, and transaction details.
- [ ] Monthly summaries and spending charts.
- [ ] Category management, budgets, and category analytics.
- [ ] CSV export.
- [ ] Broader bank-specific SMS format coverage and on-device verification across banks.
- [ ] Manual categorization and correction of imported transactions.
- [ ] Local backup and restore.

Please treat the current app as an early testing build, not as a complete personal-finance product.

## Privacy

Manual and approved SMS-imported transactions are stored in the local Room database. SMS access is optional: the app requests READ_SMS only when the user taps refresh, and scanning is performed on-device. Raw SMS bodies are not stored in the transaction database or uploaded. Recognized candidates are shown for review before saving. Failed, pending, cancelled, and reversal messages are ignored; ambiguous messages are reported instead of being silently imported. SMS formats vary by bank, so parser coverage requires real-device testing before relying on imports.

## Technology

- Kotlin
- Jetpack Compose and Material 3
- Room
- Kotlin coroutines and Flow
- Gradle / GitHub Actions

The Android project is in `android/`.

## Build and test

The GitHub Actions workflow runs:

```bash
gradle -p android testDebugUnitTest assembleDebug
```

After a successful run, download the `kharcha-debug-apk` artifact from the workflow run's **Artifacts** section, extract the ZIP, and install `app-debug.apk` on an Android test device.

The debug APK is intended for testing, not production distribution. Workflow artifacts are temporary and expire according to the workflow retention setting.

## Development

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the architecture direction and [CONTRIBUTING.md](CONTRIBUTING.md) for contribution guidelines.

## Project status

KHARCHA is in active early development. The current implementation is intentionally small. Features, data models, and interfaces may change. Do not use it as the sole or authoritative record of financial activity.

## License and copyright

Copyright (c) 2026 Juned Mokhashi

KHARCHA is licensed under the **PolyForm Noncommercial License 1.0.0**.

You may use, modify, and share the software for permitted noncommercial purposes under the license. Commercial use, including selling copies or offering the software commercially, requires separate permission from the copyright holder.

This is a source-available, noncommercial license; it is not an OSI-approved open-source license. See [LICENSE](LICENSE) for the complete terms and <https://polyformproject.org/licenses/noncommercial/1.0.0> for the official license text.
