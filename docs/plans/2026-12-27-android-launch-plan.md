# Android Launch Implementation Plan

> **For agentic workers:** Use superpowers:executing-plans (or subagent-driven-development) to implement this plan task by task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Take the existing Android client from "initial commit" to a public Google Play release at parity with the iOS app's launch scope.

**Architecture:** Thin Kotlin/Compose client on the shared production API (`https://api.directdemocracycanada.ca`). Some tasks are server changes in the `DirectDemocracyCanada` monorepo (`apps/api`, `apps/web`); each task names its repo.

**Tech Stack:** Kotlin 2.0.21, Compose BOM 2024.10.01, Hilt 2.52, Retrofit 2.11 + kotlinx-serialization, Room, DataStore, AGP 8.7.3, JDK 17. Server: Express + Prisma + vitest.

**Spec:** `ANDROID_PARITY_MAP.md`, `AGENTS.md` and `PRODUCT_PRINCIPLES.md` in this repo, plus the audit below. The milestone roadmap artifact ("Android launch roadmap") is the visual version.

## Audit (2026-12-27)

What exists: about 24k lines of Kotlin in 13 modules. These are built: auth (login, register with postal code, password reset, SMS verify, MP signup), home with streak, daily act and beaver tour, bills list, detail and Deep Dive, voting with after-vote sheets, daily brief and economy, MP scoreboard and detail, polls, initiatives, map, search, account screen, home widget. Unit tests are in `core/*`, `feature/bills` and `feature/home`.

**Task 0 findings (2026-12-27):** built with JDK 17 (Homebrew `openjdk@17`) and the SDK in `~/Library/Android/sdk`. 28/28 unit tests pass, `lintDebug` is clean, and the debug APK runs on a Pixel 7 emulator (AVD `DD_Pixel`, API 35). As a guest, Home, Bills, Brief, MPs, More and the map all load live prod data with no crashes. `gradlew` was committed without the executable bit (the project was made on Windows); fixed in the CI PR. Not tested yet: signed-in flows and casting a vote. The map's first view may crop western Canada; check it.

**Endpoint check:** all 88 Retrofit paths in `core/network/.../DomainApis.kt` were checked against `apps/api/src/app.ts` and the route files, then probed on prod.

| Android call | Prod | Who fixes it |
|---|---|---|
| `POST/DELETE bills/{id}/follow` | 404 (iOS too). The route lived only at `/votes/bill/:id/follow` | **Done:** server alias at `/bills` (web PR #90) |
| `GET bills/followed/ids` | 404 (iOS too) | **Done:** new server route (web PR #90) |
| `GET api/mp/{mpId}/ledger` | 404 (iOS too). This is MP **expenses** (`MpOpenLedger`), not score history; the server has no expense data | After launch. Both apps already hide the section when the call fails |
| `POST auth/change-password` | 404 (iOS too) | **Done:** new server route (web PR #90) |
| `POST auth/mfa/verify` | 404 (iOS too). The server never issues an MFA challenge | Leave as dead code; drop it if login never returns MFA |

**Other gaps:**
- Push: the server sends APNs only. `devices.ts` accepts `platform: 'fcm'`; the parity map's `"android"` would fail validation.
- App Links: the https intent-filter has no `autoVerify`, and the web app has no `assetlinks.json`.
- Release build: `isMinifyEnabled = false`, no signing config, `targetSdk = 35`.
- Guest votes are not held and locked in on signup the way web `/my-mp` does (#89). Check first.
- Not ported: iOS `LessonPath` (14 files), notifications list screen, Play Billing.
- Files over the 800-line hard budget in AGENTS.md: `BillInteractiveBreakdown.kt` (1003), `BillDetailScreen.kt` (955).
- **This repo is public on GitHub** while the iOS and web repos are private. No secrets were found in it. The owner decides whether to make it private.

## Global Constraints

- Server owns business logic: no on-device streak, score or daily-action rules (AGENTS.md).
- Never auto-retry `POST /votes`.
- No third-party analytics SDKs. Crash data comes from Play Console Android vitals.
- Brand purple `#635BFF`; no Material dynamic color.
- Never show individual citizen votes or PII from other users; counts only.
- Server changes: integration tests never touch the dev or prod `DATABASE_URL`. Prod AWS changes (secrets, Lambda env) need the owner's go-ahead each time.
- Keystores, `google-services.json`, `local.properties` and `.env` stay out of git, all the more because this repo is public.

## Review Focus

1. Signed-out user votes then signs up: the held vote must reach `POST /votes` exactly once, never twice.
2. Expired JWT mid-session: `SessionExpiryBus` must send the user to sign-in without losing an unsent held vote.
3. Push token rotation: a new FCM token replaces the old row, and sign-out deletes the token (`DELETE /devices/:token`).
4. R8-minified release build: kotlinx-serialization DTOs must still decode (keep rules), or every screen fails in release only.
5. Deep link to a bill that doesn't exist must show an honest empty state, not a crash.

---

## Phase 0: Toolchain and baseline

### Task 0: Build the app for the first time (done 2026-12-27)
**Repo:** Android.
- [ ] Install: `brew install --cask temurin@17 android-commandlinetools`, then `sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0" "emulator" "system-images;android-35;google_apis;arm64-v8a"`. Or install Android Studio instead.
- [ ] Run `./gradlew testDebugUnitTest`. Expected: all tests pass. Note any failures as Task 0 findings; don't fix them here.
- [ ] Run `./gradlew :app:lintDebug :app:assembleDebug`. Expected: `app/build/outputs/apk/debug/app-debug.apk`.
- [ ] Create an AVD, install the APK, and click through sign-in, bills, vote, MP and brief against prod. Record broken screens in this doc under "Task 0 findings".

### Task 1: CI (done: `.github/workflows/android.yml`)
**Repo:** Android. Also uploads the debug APK as a build artifact for testers.
- [ ] Add `.github/workflows/android.yml`: on push and PR, run setup-java 17 (temurin), then `./gradlew testDebugUnitTest :app:lintDebug :app:assembleDebug`.
- [ ] Expected: green check on the PR.

## Phase 1: Endpoint fixes

### Task 2: Bill follow path (superseded)
Fixed on the server instead (Task 3), so no client change is needed and iOS is fixed too.

<details><summary>Original client-side plan</summary>

**Files:** `core/network/.../DomainApis.kt:173,176`, plus a test in `core/network/src/test`.
- [ ] Test `followPathsMatchServer`: a MockWebServer request from `followBill("abc")` hits `POST /votes/bill/abc/follow`, and `unfollowBill` hits `DELETE /votes/bill/abc/follow`. Run it; expect FAIL.
- [ ] Change both annotations to `votes/bill/{id}/follow`. Run it; expect PASS. Commit.

</details>

### Task 3: `GET /bills/followed/ids` (done: web PR #90, plus `/bills/:id/follow` aliases)
**Repo:** web monorepo. **Files:** `apps/api/src/routes/bills.ts`, test next to the existing bills route tests.
- [ ] Test: an authenticated request returns `{ success: true, data: { ids: string[] } }` with only the caller's followed bill IDs; no auth returns 401. Expect FAIL.
- [ ] Implement it, reading the same table that `POST /votes/bill/:id/follow` writes. Declare the route before any `/:id` route in `bills.ts` so `followed` isn't read as an ID. Expect PASS.
- [ ] Check the response field name iOS `BillFollowManager.swift` decodes, and match it. Fixes iOS too.

### Task 4: MP expenses ledger (moved to After launch)
`fetchMpOpenLedger` reads MP expenses (`MpOpenLedger`), not score history, so `/api/mp/score-ledger` doesn't replace it. The server has no expense data. Building it means a House of Commons proactive-disclosure import, which is a feature of its own. The client already ignores the failure (`MpRepository.kt:98`).

### Task 5: `POST /auth/change-password` (done: web PR #90; wrong password returns 400, not 401)
**Repo:** web monorepo. **Files:** `apps/api/src/routes/auth.ts`, plus a test.
- [ ] Tests: an authenticated request with the correct `currentPassword` and a valid `newPassword` returns 200, and the new password logs in. A wrong current password returns 401. No auth returns 401. Rate limited with `authLimiter`.
- [ ] Implement with the same hash and validation as register. Fixes iOS too.

## Phase 2: Core loop parity

### Task 6: Held votes for signed-out users (done 2026-12-27)
Done: a guest's vote on the home "today" card or a bill page is saved (`BillsRepository.holdGuestVote`) and sent once after sign-in or sign-up (`submitHeldVote`). It's kept for the next sign-in only on a network failure (`keepHeldVoteAfter`). Also fixed a crash: `core:datastore` lacked the kotlin-serialization plugin, so saving any held vote, the welcome-flow one included, crashed the app. Checked on the emulator against the local API: both paths record the vote exactly once.

Original plan:
**Files:** `core/data/CivicVoteStore.kt`, `feature/auth/AuthViewModel.kt`, `feature/bills/BillsViewModel.kt`.
- [ ] First check what guest mode does on a vote today. If it already blocks the vote with a sign-in prompt, decide whether to hold the vote instead (web #89 holds it).
- [ ] If holding: store `{districtId, postalCode, votes[]}` in DataStore. After sign-in or register succeeds, call `PATCH user/district` then `POST votes` once per held vote, and clear the store only on success. Test that two sign-in events submit each held vote once.

### Task 7: Account deletion and Play's deletion URL
- [ ] Verify the Account screen calls `DELETE user/account` and signs out after it.
- [ ] Web repo: Play needs a public web page where users ask for deletion. Add a "Delete your account" section to `apps/web/app/privacy` (or a `/delete-account` page) and give that URL to Play Console.

## Phase 3: Push notifications

### Tasks 8 and 9: Notifications without Firebase (done)
Decided 2026-12-27: launch on our own infrastructure only. Firebase push is deferred (see After launch).
- [x] Bell list: already built (`NotificationsSheet` in `MainSheets.kt`, from `GET /notifications`).
- [x] Background check: `NotificationCheckWorker` (WorkManager, every 3 hours, network required) reads `GET /notifications` and shows unread alerts newer than the last check as phone notifications. The first check only records where it's up to. Tapping one opens its link in the app.
- [x] `POST_NOTIFICATIONS` (API 33+) is asked once, after sign-in. One channel, "Bill updates and reminders".
- [x] No separate daily-brief reminder: the server's `notifyBriefingReady` job (7 AM local) already creates an in-app alert, which the background check picks up. A local reminder would notify twice.
- Limit: alerts can arrive up to about 3 hours late, more when Android delays background work.

## Phase 4: Links open the app

### Task 10: App Links (dropped by owner decision)
Decided 2026-12-27: website links never open the app. People use the website on their own, in a browser. No https intent-filter, no `assetlinks.json`, no iOS universal links.
- [x] Removed the old https intent-filter too, so "Open supported links" can't route the website into the app.
- [x] Kept: `parseAppLink` (`AppLink.kt`) for notification, bell and `directdemocracy://` links, with `?session=`; `/mp/{slug}` opens that MP (`slugifyMp` copies the website's rule).
- [x] Kept: `launchMode="singleTask"`, so a notification or link opens in the running app instead of a second copy (which dropped guests to the welcome screen).
- [x] Kept: shared links use www and the bill's real id plus session.

### Polish pass (2026-12-27, emulator walk-through)
Fixed:
- [x] **Sign-up failed for everyone** ("Invalid input"): the app's Json dropped default values, so `agreedToPolicies: true` was never sent. `encodeDefaults = true` (also sends `method: "email"` on three account requests). Test: `RequestEncodingTest`.
- [x] Validation errors show the server's specific reason instead of "Invalid input".
- [x] The keyboard covered the lower sign-up fields and the Create button (`imePadding`).
- [x] Removed the visible refresh buttons on Home and Polls (pull-to-refresh on Home stays).
- [x] Home streak said 0 right after the first vote: it now reloads whenever a vote is recorded.
- [x] Account "Email alerts" / "Push notifications" reset to on every visit. Email now loads from `GET /notifications/preferences`; push is stored on the device and the background check respects it.
- [x] Hid "Expenses & disclosures" and the Open Ledger tab ("currently syncing" was untrue: no server data).
- [x] Terms & Privacy row used a bell icon.

- [x] The map looked stretched (Mercator) and opened on all of Canada. Now Lambert conformal conic (StatCan's projection), opening on the user's province: from their riding when signed in, otherwise from approximate location (asked once), Ontario by default.

- [x] Performance and robustness pass (2026-12-28, release build on the emulator):
  - Startup 120-200 ms. Scrolling on Home, Bills, Brief and MPs holds 60 fps (3-4% slow frames).
  - Map panning while zoomed out dropped to ~20 fps (45% slow frames). Fixed by caching the riding shapes and drawing fills without anti-aliasing: now 4%.
  - API usage: tab switches and returning to the app make no calls. Bills (10 min), sessions (24 h) and the brief (30 min) are now saved on the device. A restart within those windows makes 1 call instead of 6, and offline shows the saved copy.
  - Retries: only gateway errors (502/503/504/408), at most twice. No retries offline, on timeouts or on a 500. Before, every failure was retried 3 times, so an outage multiplied API calls 4x and offline screens spun for ~7 s.
  - Offline: Home said "caught up" and Brief said "not available yet"; both now say the app can't reach the server, with Try again.
- [x] Emulator QA pass (2026-12-28, no physical device):
  - Random taps (monkey, ~13,000 events): no crashes or freezes. Security scan of the release APK: no keys or test hosts, login token in the Android Keystore, no backups, HTTP logging in debug only; release now also refuses plain http on Android 8.
  - Rotation keeps state. Process death: guests were sent back to the welcome screen; guest mode is now saved.
  - Slow network (3 s per response): one vote per tap even when tapped repeatedly, but nothing showed while it sent; the tapped choice now shows with a spinner. A stalled server spun for 30 s before the error; timeouts are now 10 s connect / 15 s read.
  - Largest system font: tab labels were cut off and "Abstain" wrapped; those short labels now stop growing at 1.3x. Small 360x640 screen and 1.3x font are fine.
  - Screen reader: every button has a label.
  - API calls: MP profiles fetched the hidden Open Ledger tab, and startup fetched the streak twice; both removed. Home no longer flashes "0-day streak" before it loads.
  - Still needs a real phone or Google Play's device tests: speed on a cheap phone.
- [x] Edge-case review (2026-12-28):
  - A link like `directdemocracy:bills` (no `//`) crashed the app; any page or app could send it. Fixed.
  - A damaged settings file would crash every launch; it now resets (the user signs in again).
  - Saved data trusted the phone clock: saved while the clock was set ahead, it stayed "fresh" until the clock caught up. Capped.
  - Left open overnight, Home kept yesterday's date, greeting and vote; Home and Brief now reload when the app returns on a new day (same-day returns still make no calls).
  - No app ever sent the user's time zone, so the server counted every "today" (streaks, daily act) in Toronto time. Android now sends the phone's zone when it differs. Web and iOS still don't.
  - Postal code lookup accepts dashes.
  - Checked and fine: server responses missing fields, French-locale number formatting, notification permission denied, keystore failure, account switching (saved data is public only), external links with no app to open them, odd search text, empty results.

Still open before wide release:
- [x] Skippable phone-verification screen right after sign-up (iOS has `MandatoryPhoneVerificationView`; Android only offers it in Account settings).
- [x] Bills and MPs each show two search buttons (header + in-page): top-bar search hidden on those tabs.
- [ ] Data safety form: approximate location is used on the device only (to pick the map's province) and never sent, so Play counts it as not collected. Say so if asked.
- [ ] "Anonymous product analytics" defaults to on: owner decision, and declare it in the Play Data safety form.

## Phase 5: Release hardening

### Task 11: Release build
- [x] Set `isMinifyEnabled = true` and `isShrinkResources = true`. Retrofit 2.11, kotlinx-serialization 1.7.3 and Hilt ship their own R8 rules; the existing model rules stay. APK 23.6 MB to 4.6 MB. The smoke test found one R8 break (tab detection used `route::class.simpleName`, renamed by R8), now fixed with `hasRoute`.
- [x] `compileSdk`/`targetSdk` 36 (Play requires Android 16 / API 36 for new apps from 2026-08-31). AGP 8.7.3 to 8.9.3 for API 36 support.
- [x] Signing reads `keystore.properties` (gitignored) at the repo root. Without it the release build uses the debug key (local testing only; Play rejects it). **Owner:** create the upload key (README "Release signing").
- [x] Hide any "Upgrade / Premium" button: none exists. "Activate Free Beta Pro" is free, with no payment link.
- [ ] (Deferred, not a launch blocker) Split `BillInteractiveBreakdown.kt` and `BillDetailScreen.kt` under 800 lines (move code only).

### Task 12: Play Console setup (owner)
- [ ] Choose a personal account (closed test with 12 testers for 14 days required) or an organization account (D-U-N-S number, no closed test).
- [ ] Create the app with `ca.directdemocracycanada.android`. The ID is permanent after the first upload. Turn on Play App Signing.
- [ ] Privacy policy URL `https://www.directdemocracycanada.ca/privacy`, the deletion URL from Task 7, Data safety form (account, email, postal code, votes; no data sold), content rating.
- [ ] Store listing: icon, at least 2 phone screenshots, feature graphic, descriptions. Nothing may suggest a government link.

## Phase 6: Test and launch

### Task 13: Internal then closed testing
- [ ] Internal test track: the owner and the builder.
- [ ] Closed test with 12 or more testers for 14 days (personal account only). Fix crashes from Android vitals; each fix ships as a new `versionCode`.

### Task 14: Production
- [ ] Apply for production access. Staged rollout at 20%, then 100% if the crash-free rate holds.
- [ ] Web: Play badge on the home page and `/welcome`. Analytics: Android events already post with `client = "android"`, so add a filter to the funnel dashboard.

## After launch (not in launch scope)
- **Real-time push through Firebase Cloud Messaging** (replaces the 3-hour check for instant alerts). Needs the owner's Firebase project and a service-account JSON in AWS Secrets Manager. Server: add `firebase-admin` and `fcmService.ts` next to `apnsService.ts`, called from `dispatchNotifications` for device rows with `platform === 'fcm'`; delete tokens FCM reports as unregistered. Client: `firebase-messaging` only (no Firebase Analytics), `google-services.json` git-ignored and supplied in CI from a secret, `POST devices/register` with `platform: "fcm"` after sign-in and in `onNewToken`, `DELETE devices/{token}` on sign-out. Keep the background check as a fallback.

- MP expenses ledger: server import plus `GET /api/mp/:mpId/ledger` (see Task 4).
- LessonPath (iOS `Features/LessonPath`, 14 files).
- Play Billing and server verification (`ANDROID_PARITY_MAP.md` §3.1), only if Premium launches on Android.
- MP Portal beyond the existing `MpPortalSheet`.
