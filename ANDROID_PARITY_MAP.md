# DirectDemocracy Android — Parity Map

Maps the iOS app (`DirectDemocracy-iOS`) and live Express API (`DirectDemocracyCanada/apps/api`) to the native Android Compose client (`ca.directdemocracycanada.android`).

## 1. Screen Inventory

| iOS Screen | Feature Module | Android Destination | MVP Status | Notes |
|---|---|---|---|---|
| `LoginView` / `RegisterView` / `ForgotPasswordView` | `:feature:auth` | `AuthScreen` | Implemented | Sign in, MFA challenge, Register + postal-code riding lookup, 3-step password reset, Guest mode |
| `MainHomeView` | `:app` | `MainShell` (`MainActivity`) | Implemented | Material 3 bottom bar (Home, Bills, Brief, MPs, More) + ModalBottomSheet |
| `HomeDashboardView` | `:feature:home` | `HomeScreen` | Implemented | Inverted greeting band, Today's Civic Act hero card, Civic Streak card, Before Parliament list, Recent Votes, Celebration sheet |
| `BillsBrowserView` | `:feature:bills` | `BillsScreen` | Implemented | Search, Active/Passed filters, vote badges, bill statistics |
| `BillDetailView` | `:feature:bills` | `BillDetailScreen` | Implemented | Plain-language summary paper well, YES/NO/ABSTAIN vote bar, Pros/Cons, legislative stages, MP opinions |
| `BriefView` | `:feature:briefing` | `BriefingScreen` | Implemented | Daily Brief + Intelligence Digest economic indicators, takeaways, watch-this, top stories |
| `MPScoreboardView` + `MPDetailView` | `:feature:mp` | `MpScoreboardScreen` | Implemented | Searchable MP scoreboard + detail bottom sheet with recent parliamentary votes |
| `PollsView` | `:feature:polls` | `PollsScreen` | Implemented | Active daily pulse topics with Support/Oppose voting and live tallies |
| `NationalMapView` | `:feature:map` | Deferred (Wave C) | Planned | MapLibre Native GeoJSON riding polygons |
| `CivicLessonPathView` | `:feature:lessonpath` | Deferred (Wave C) | Planned | Personalization winding road |
| `AccountView` / `SettingsView` | `:feature:account` | Deferred (Wave D) | Planned | Demographics editor, avatar themes, GDPR deletion |
| `CivicTodayWidget` | Glance widget | Deferred (Wave D) | Planned | Jetpack Glance + DataStore snapshot |
| Push Notifications | FCM | Deferred (Wave D) | Planned | FCM token registration to `/devices/register` (`platform: "android"`) |
| `StoreKitManager` | Play Billing | Blocked / Deferred (Wave D) | Backend Gap | Requires Play Billing server-side verification + RTDN webhook |
| `MPPortalView` | `:feature:mpportal` | Deferred (Wave E) | Planned | Role-gated MP inbox, notices, vote prep |

## 2. Backend Endpoint Contract (Verified against `apps/api/src/app.ts`)

| Method & Path | Domain API | Purpose |
|---|---|---|
| `POST /auth/login` | `AuthApi` | Email/username login (+ MFA challenge detection) |
| `POST /auth/mfa/verify` | `AuthApi` | Complete MFA sign-in |
| `POST /auth/register` | `AuthApi` | Citizen registration (+ official domain pending MP flow) |
| `GET /auth/me` | `AuthApi` | Hydrate current `ApiUser` |
| `POST /auth/password/reset/{request,verify,}` | `AuthApi` | 3-step password reset |
| `GET /bills`, `GET /bills/trending` | `BillsApi` | Parliamentary bills browser |
| `GET /votes/bill/:externalBillId` | `BillsApi` | Rich bill detail (analysis, pros/cons, stages, sponsor) |
| `GET /api/bills/:billId/mp-opinions` | `BillsApi` | Public MP commentary on a bill |
| `GET /votes/upcoming` | `VotesApi` | Upcoming votes for Home |
| `GET /votes/history` | `VotesApi` | Single vote ledger hydration (`CivicVoteStore`) |
| `POST /votes` | `VotesApi` | Cast ballot (NEVER retried automatically) |
| `GET /user/me/streak` | `UserCivicApi` | Server-owned streak & civic credits |
| `GET /user/me/daily-action` | `UserCivicApi` | Server-owned daily civic act |
| `GET /districts/lookup/:postcode` | `UserCivicApi` | Authoritative Canadian postal code → riding lookup |
| `GET /polls/topics`, `POST /polls/topics/:id/vote` | `PollsApi` | Daily pulse poll topics & voting |
| `GET /briefing/today`, `GET /briefing/intel` | `BriefingApi` | Daily brief & intelligence digest |
| `GET /api/mp`, `GET /api/mp/profile/:slug`, `.../votes` | `MpApi` | MP scoreboard, profile, and voting record |
| `POST /analytics/events` | `AnalyticsApi` | First-party telemetry (`client = "android"`) |

## 3. Deferred Backend Gaps (Paused per owner)
1. **Google Play Billing Verification** — Needs `POST /user/google-subscription/verify` + RTDN webhook before Android Premium can launch.
2. **FCM Push Delivery** — `/devices` router exists in `apps/api`; needs Firebase Admin SDK sender wired for `platform = "android"` tokens when push is prioritized.
