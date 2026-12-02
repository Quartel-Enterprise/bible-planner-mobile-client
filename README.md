# Bible Planner

A Compose Multiplatform application for planning and tracking your Bible reading progress.
[Bible Planner](https://www.bibleplanner.app/) helps you stay organized with structured reading
plans, progress tracking, and a beautiful, customizable interface.

[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/docs/multiplatform.html)
[![Compose Multiplatform](https://img.shields.io/badge/Compose-Multiplatform-4285F4?logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![supabase-kt](https://img.shields.io/badge/supabase--kt-3FCF8E?logo=supabase&logoColor=white)](https://github.com/supabase-community/supabase-kt)
[![Firebase](https://img.shields.io/badge/Firebase-DD2C00?logo=firebase&logoColor=white)](https://firebase.google.com/)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](./LICENSE.md)

| Android | iOS | Web | Desktop |
| -- | -- | -- | -- |
| [Google Play Store](https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=en) | [App Store](https://apps.apple.com/us/app/bible-planner-reading-plans/id6756151777) | Available just for development at the moment | Available just for development at the moment |

## 📱 Screenshots

Every image below is rendered from the Android app's real screens by
[`./gradlew updateReadmeScreenshots`](docs/store-listing-screenshots.md#the-readme-grid) — none of
them is captured by hand.

| The plan | The day | The study |
| :--: | :--: | :--: |
| <img src="docs/screenshots/plan.png" width="250" alt="The reading plan, with today's reading and the week's progress"> | <img src="docs/screenshots/day.png" width="250" alt="A day's passages, ticked off chapter by chapter"> | <img src="docs/screenshots/study.png" width="250" alt="The daily study: a summary of the passage, chapter by chapter"> |

| The books | A book | The reader |
| :--: | :--: | :--: |
| <img src="docs/screenshots/books.png" width="250" alt="All 66 books with per-book progress"> | <img src="docs/screenshots/book.png" width="250" alt="A book's chapters, with the ones already read checked"> | <img src="docs/screenshots/reader.png" width="250" alt="The reader, showing Genesis 1"> |

| Highlights | The chat | Light or dark |
| :--: | :--: | :--: |
| <img src="docs/screenshots/highlights.png" width="250" alt="Verses highlighted in three colours"> | <img src="docs/screenshots/chat.png" width="250" alt="A chat about the passage of the day"> | <img src="docs/screenshots/plan_light.png" width="250" alt="The same reading plan in the light theme"> |

## ✨ Features

- **A plan that keeps its place.** Chronological or book order, day by day, with the streak and the
  progress of the whole year on one card.
- **A reader built for the plan.** The day's passage opens in the app, with the font, size and
  ruler set the way you read.
- **Highlights and notes**, on the verse, synced to your account.
- **A study of every reading** — a summary, the historical context and the questions the passage
  raises — plus a chat that already knows the passage.
- **The whole Bible, tracked.** All 66 books, per-chapter progress, favourites and search.
- **Yours.** Light or dark, Material You, three languages, and everything synced across devices.

## 🖥️ Shared logic, native screens

The plans, sync, study and every screen's state are Kotlin Multiplatform code shared by all the
apps; each platform draws its own native UI on top of it (see
[the native UI migration](docs/architecture/native-ui-migration.md)). Each one lays out for the
window it is given — on an Android tablet, the book screen splits into two columns:

<img src="docs/screenshots/wide_book.png" width="820" alt="The book screen on a tablet, progress and synopsis beside the chapter grid">

## 🧱 Tech stack

Kotlin Multiplatform (Android, iOS, JVM desktop) and Compose Multiplatform, with Koin for DI, Room
and DataStore for local storage, Ktor for networking, Navigation 3 for routing, Supabase for auth
and sync, RevenueCat for subscriptions, and Firebase for Crashlytics, Analytics and Remote Config.

See [Stack](docs/architecture/stack.md) and [Module structure](docs/architecture/module-structure.md)
for the whole picture.

## 🚀 Getting started

JDK 21, an IDE, and three local files a maintainer has to give you. The whole setup, and how to run
each platform, is in [Getting started](docs/getting-started.md).

## 📚 Documentation

| Document | What's in it |
|---|---|
| [Architecture guide](docs/ai_agents.md) | The index every convention hangs off — state, use cases, DI, navigation, data sources, code style. |
| [Getting started](docs/getting-started.md) | Prerequisites, local configuration, running each platform. |
| [Code quality](docs/code-quality.md) | ktlint, the custom ruleset, and what CI runs. |
| [Testing](docs/testing/README.md) | How the suites are organised and what belongs in them. |
| [Analytics](docs/analytics/README.md) | The event catalog and the rules for adding one. |
| [Design](docs/DESIGN.md) | The Material 3 design system the three platforms share. |
| [Release process](docs/release-process.md) | How a version is cut and shipped to both stores. |
| [Store listing screenshots](docs/store-listing-screenshots.md) | How these images — and the stores' — are generated. |
| [RevenueCat setup](docs/setup_revenuecat.md) | Products, entitlements and the paywall. |
| [AdMob setup](docs/setup_admob.md) | The rewarded video that unlocks an AI study: IDs, consent, Remote Config and store declarations. |
| [Apple Sign-In setup](docs/setup_apple_signin.md) | The Supabase side of Sign in with Apple. |
| [Sentry setup](docs/setup_sentry.md) | Desktop crash reporting, where Crashlytics has no JVM SDK. |
| [Reset desktop data](docs/reset-desktop-data.md) | Wiping the local database and preferences while developing. |

## 📄 License

This project is licensed under the MIT License. See [LICENSE.md](./LICENSE.md) for details.
