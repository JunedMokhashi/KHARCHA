# Architecture

This document describes the initial direction. It will evolve as implementation and testing reveal better choices.

## Application structure

The Android app will use Kotlin, Jetpack Compose, and a local Room database.

Initial package responsibilities:

- `data/local`: Room database, entities, and DAOs.
- `data/repository`: transaction persistence and query coordination.
- `domain/model`: transaction types and business rules.
- `domain/parser`: pure Kotlin SMS parsing and classification, added later.
- `ui/dashboard`: monthly summary and spending visualization.
- `ui/transactions`: transaction list and manual entry.
- `ui/theme`: application theme.

Compose screens observe state from ViewModels. Database access stays outside UI code.

## Transaction model rules

- Amounts are stored as integer paise (`Long`), not `Float` or `Double`.
- Every transaction has an explicit direction: income or expense.
- A transaction can have a category, note, merchant, and source.
- Imported records should retain a stable deduplication key when available.
- Refunds and reversals must be represented explicitly; they must not silently rewrite unrelated transactions.
- Dates and time zones must be handled deliberately when building daily and monthly totals.

## SMS import safety

SMS import is optional. Parsing is a pure, locally testable operation. A parser result must distinguish:

1. A confidently parsed candidate.
2. An ambiguous candidate requiring user review.
3. An unsupported or irrelevant message.

A candidate is not saved as a confirmed transaction until the import workflow has applied its validation and review rules. Never log raw SMS bodies.

## Privacy boundaries

- No account or network service is required for core functionality.
- No transaction content is sent to remote services.
- No advertising or behavioral analytics.
- Export and backup actions are user-initiated.
- Permission requests must be contextual and feature-specific.

## Testing strategy

- Unit-test amount parsing, classification, date handling, deduplication, and financial calculations.
- Use synthetic SMS fixtures only.
- Test Room persistence and migrations.
- Test UI states for empty data, malformed imports, and large transaction histories.
