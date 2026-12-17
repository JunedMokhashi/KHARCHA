# Contributing to KHARCHA

Thanks for considering a contribution.

## Before opening a pull request

1. Check existing issues and discussions to avoid duplicate work.
2. Keep changes focused and explain the problem they solve.
3. Add or update tests for behavior changes.
4. Never include real SMS messages, phone numbers, account identifiers, or personal financial data in issues, screenshots, fixtures, or tests.
5. Do not add analytics, advertising, network uploads of transaction data, or new dependencies without discussing the change first.

## Development principles

- Keep financial calculations deterministic and testable.
- Store money as integer minor units (paise), never floating-point values.
- Store timestamps consistently and handle local date boundaries explicitly.
- Treat imported SMS as untrusted input.
- Prefer explicit user review over guessing when parsing is ambiguous.
- Preserve user data during migrations.

## Pull requests

Describe the change, how it was tested, and any privacy or data-migration implications. Include screenshots for meaningful UI changes using synthetic data only.
