# KHARCHA

**A private, offline-first UPI expense tracker for Android.**

KHARCHA helps people understand their spending without creating an account or sending financial data to a cloud service.

## Principles

- **Local-first:** transactions are stored on the device.
- **Private by design:** no advertising SDKs, analytics trackers, or mandatory accounts.
- **Transparent imports:** uncertain SMS messages are never silently recorded as completed payments.
- **User control:** edit, categorize, export, and delete your data.
- **Free for noncommercial use:** personal use, study, experimentation, and other permitted noncommercial uses are allowed under the license.

## Planned features

- [ ] Manual income and expense entry
- [ ] Transaction history, search, and filters
- [ ] Monthly dashboard and spending charts
- [ ] Custom categories and budgets
- [ ] CSV export
- [ ] UPI/bank SMS import with review of uncertain messages
- [ ] Duplicate detection and refund/reversal handling
- [ ] Local backup and restore

## Privacy and SMS access

SMS access is optional and will only be introduced after the app has a useful manual-entry workflow. KHARCHA will request only permissions required for an explicitly enabled feature. Imported message content is processed on-device and is not uploaded.

SMS formats vary by bank and may be ambiguous. The import flow must show a review step when the parser cannot confidently identify a completed transaction. A notification alone is not proof that a payment succeeded.

Google Play distribution may require approval for restricted SMS permissions. Manual entry and supported import alternatives will remain available.

## Development

The Android application is in `android/` and uses Kotlin, Jetpack Compose, and Room.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the initial design and [CONTRIBUTING.md](CONTRIBUTING.md) for contribution guidelines.

## Status

KHARCHA is in early development. Features and interfaces may change. Do not use it as the sole or authoritative record of financial activity.

## License

KHARCHA is licensed under the **PolyForm Noncommercial License 1.0.0**. You may use, modify, and share it for permitted noncommercial purposes. Commercial use, including selling copies or offering the software commercially, is not permitted without separate permission from the copyright holder.

This is a source-available, noncommercial license; it is not an OSI-approved open-source license. See [LICENSE](LICENSE) for the complete terms and https://polyformproject.org/licenses/noncommercial/1.0.0 for the official license information.
