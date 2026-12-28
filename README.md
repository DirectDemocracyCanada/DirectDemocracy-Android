# DirectDemocracy Canada — Android

Native Android application for **DirectDemocracy Canada**, built with **Kotlin**, **Jetpack Compose**, **Hilt**, and **Material 3**, sharing the live production API (`https://api.directdemocracycanada.ca`) with the DirectDemocracy Canada web platform and iOS app.

## Features

- **Home & Daily Civic Action:** Personalized civic overview, riding snapshot, daily actions, and guided onboarding tour with the official monochrome DirectDemocracy beaver mascot.
- **Bills & Interactive Two-Beaver Debate:**
  - Federal & provincial legislature switcher, live session selector, search, status filters, and single-row topic chip rail.
  - Full live `GET /bills/{uuid}/deep-dive` integration: **The Real Question** (with debate-heat indicator), inline **Hear both sides** two-beaver arena with clickable source citations, **Quick check**, **What actually changes**, numbered **The debate** dispute tabs, **If you…** persona scenarios, **Who's on each side**, expandable parliamentary timeline, **Still unknown**, and **How we built this page** transparency log.
  - Anonymous civic voting (`Yes`, `No`, `Abstain`) with post-vote riding, MP, and national comparison sheets.
- **Daily Brief & Economy:** Daily intelligence digests, archive browser, and Canadian economic indicator charts.
- **MP Scoreboard:** Interactive House of Commons hemicycle (`343 MPs`), live personal agreement score, side-by-side `[MP | Area | You]` vote ledger, and direct MP contact tools.
- **Polls & Community:** Interactive swipeable polls and citizen initiatives.
- **Canada Map & Global Search:** Riding-level map exploration and cross-app search.

## Architecture

Multi-module Gradle project:

- `:app` — Application entry point, navigation graph, and DI wiring.
- `:core:model` — Kotlinx Serialization DTOs and domain models.
- `:core:network` — Retrofit/OkHttp clients, auth interceptors, and in-flight request coalescing.
- `:core:datastore` — Encrypted/local preferences and session metadata store.
- `:core:data` — Repositories and shared civic vote store.
- `:core:analytics` — Product telemetry tracking.
- `:core:designsystem` — DirectDemocracy semantic palette, ledger components, and official mascot assets.
- `:feature:auth`, `:feature:home`, `:feature:bills`, `:feature:briefing`, `:feature:mp`, `:feature:polls` — Modular feature screens and ViewModels.

## Requirements

- **JDK 17** (Temurin 17 recommended)
- **Android SDK** (`compileSdk = 35`, `minSdk = 26`, Build-Tools `35.0.0`)
- **Android Studio** Ladybug or newer

## Build & Verify

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew :app:lintDebug

# Build debug APK
./gradlew :app:assembleDebug
```

## Release signing

Play Console uses Play App Signing: Google holds the app signing key, you sign uploads with an **upload key**. Create it once and keep it (and its password) outside the repo, backed up. A lost upload key can be reset through Play support, but it takes days.

```bash
keytool -genkeypair -v -keystore ~/keys/dd-upload.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Then create `keystore.properties` in the repo root (gitignored):

```properties
storeFile=/Users/you/keys/dd-upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

`./gradlew :app:bundleRelease` writes `app/build/outputs/bundle/release/app-release.aab`, the file to upload. Without `keystore.properties` the release build is signed with the debug key: fine for testing a shrunk build locally, rejected by Play.

## Privacy & Security

Local configuration (`local.properties`), signing keystores (`*.jks`, `*.keystore`), and `.env` files are git-ignored and must never be committed.
