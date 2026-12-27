# DirectDemocracy Canada — Product Principles (Android)

Platform-agnostic product operating system shared across Web, iOS, and Android.

## North Star
**Daily active citizens completing a real civic act** (voting on parliamentary legislation, answering a daily pulse poll, or checking MP representation).

## Core Loop
`Home ("Today") → today's one civic act → instant feedback → streak & civic record → return tomorrow`

## The Nine Principles
1. **One civic act first.** Home never buries today's primary action beneath exploration chrome.
2. **Thin client, shared truth.** One PostgreSQL database, one account system, one vote ledger (`https://api.directdemocracycanada.ca`).
3. **Calm, non-partisan tone.** No outrage bait, no party-coded leagues, no guilt-nagging.
4. **Never punish civic participation.** No hearts, lives, or paywalls that block voting on bills.
5. **Instant, verifiable feedback.** Every ballot cast immediately updates the citizen's record across Web, iOS, and Android.
6. **Honest empty and error states.** Surface actionable messages from the backend without hiding failures.
7. **Let data do the talking.** First-party telemetry (`POST /analytics/events`, `client = "android"`) with frozen cross-platform event names. No third-party analytics SDKs.
8. **Native Android craft.** Jetpack Compose, predictive back, TalkBack accessibility, font scaling, dark mode parity, fixed brand purple `#635BFF` (no Monet dynamic color).
9. **Citizens first.** MP Portal and admin telemetry remain strictly role-gated and secondary to citizen habit surfaces.
