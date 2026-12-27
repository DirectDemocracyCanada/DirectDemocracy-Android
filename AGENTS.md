# DirectDemocracy Android — Agent Operating Rules

## Product Identity
- **Thin native client on the shared production backend** (`https://api.directdemocracycanada.ca`).
- One account, one PostgreSQL database, one vote ledger across Web, iOS, and Android.
- Never compute streak rules, daily-action selection, alignment scores, or briefing assembly on-device; the server owns all business logic.

## Design System
- Brand purple `#635BFF` is the primary accent.
- Semantic vote colors: Yes (`#16A34A` / `#4ADE80`), No (`#DC2626` / `#F87171`), Abstain (`#94A3B8` / `#64748B`).
- **Never enable Material 3 dynamic color (Monet)** — it breaks non-partisan civic color semantics.

## Habit Loop Hierarchy
- `Home ("Today") -> today's one act -> instant feedback -> streak/investment -> return tomorrow`.
- Explore chrome never buries today's one civic action.

## Analytics
- All 48 event names in `:core:analytics` are frozen and shared with iOS/Web.
- Events post to `POST /analytics/events` with `client = "android"`. No third-party analytics SDKs.

## Code Quality
- Kotlin + Jetpack Compose only. Soft 600-line / hard 800-line file budget.
- Never retry `POST /votes` automatically (ballot integrity).
- Never use deprecated `EncryptedSharedPreferences`; use `SecureTokenStore` (Android Keystore AES-GCM).
