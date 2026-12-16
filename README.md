# Blockmate

**Offline Android app for shared housing** · Java · Room / SQLite · English and Simplified Chinese

## Project Overview

A gas bill arrives after a flatmate moves out. Another resident was away for two weeks. Who owes what, and how many payments will settle the balance?

Blockmate uses residency dates and absences to split household expenses, shows how each share was calculated, and suggests transfers between flatmates. Residents can also track rent, read building notices, and reserve second-hand items.

We built Blockmate as a **three-person university course project**. This portfolio starts with a snapshot of our finished app. The original commit history stays private to protect the contributors’ personal details. The [team credits](#team-contributors) describe each person’s work.

The app uses sample data on one device. All resident names and the building name are fictional. It has no backend, account authentication, or real payment processing.

## Screenshots

| Explore the building | Check shared expenses | Track rent |
| :---: | :---: | :---: |
| <img src="docs/screenshots/building.png" width="230" alt="An isometric apartment building with the resident’s unit lit up"> | <img src="docs/screenshots/home.png" width="230" alt="Flatmates in the living room with their individual balances"> | <img src="docs/screenshots/rent.png" width="230" alt="A tenant’s next rent due date and confirmed payments"> |

## My Contributions

| Area | What I implemented and tested |
| --- | --- |
| [Debt simplification](app/src/main/java/com/team24/blockmate/engine/DebtSimplifier.java) | I matched the largest debtor and creditor using two priority queues, with stable ID tie-breaking. Each transfer clears at least one balance. For *n* ≥ 2 nonzero balances, this gives at most *n* − 1 transfers in O(*n* log *n*) time. The greedy algorithm does not guarantee the fewest transfers. |
| [Rent calculation](app/src/main/java/com/team24/blockmate/engine/RentCalculator.java) | I anchored weekly, fortnightly, and monthly due dates to the lease start. A monthly lease starting on January 31 returns to March 31 after February 28 in a non-leap year. Only confirmed payments reduce arrears. |
| [Rent](app/src/main/java/com/team24/blockmate/engine/RentService.java) and [notices](app/src/main/java/com/team24/blockmate/ui/notices/NoticesFragment.java) | I built bilingual tenant and landlord screens, restricted payment reporting to the tenant and confirmation or rejection to the landlord, and tracked notice read status separately for each resident. |
| [Persistence](app/src/androidTest/java/com/team24/blockmate/data/repo/RoomPersistenceTest.java) | I enabled the team's existing Room implementation and added tests that close and reopen a file-backed database, check a saved reservation, and verify that resetting restores the demo data. |
| [Testing](app/src/test/java/com/team24/blockmate/engine/DebtSimplifierTest.java) and [delivery](app/src/androidTest/java/com/team24/blockmate/ui/DeliveryWalkthroughTest.java) | I checked that transfers clear all balances and respect the transfer bound across 200 seeded random cases. I also added screen tests and an eight-step Espresso walkthrough. The interface developer later improved the walkthrough's reliability. |

The [contribution log](docs/CONTRIBUTIONS.md) separates my work from the other two contributors’ work. I used Codex to help develop and test these features. The team also used AI assistance for the original data layer.

## Key Features

- **Explore the building.** Tap a lit window in the isometric tower to see residents. Open the living room to see who owes whom.
- **Review a bill.** Inspect the daily breakdown and each person's share. Tenancy charges follow residency, while usage charges account for absences.
- **Settle expenses.** Compare pairwise debts with suggested transfers. A reported payment stays pending until the recipient responds.
- **Track rent.** See arrears, pending payments, and the next due date. Rent records stay separate from flatmate debts.
- **Browse the building board.** Read notices and browse second-hand listings ordered by floor proximity.

## Technology Stack

| Layer | Tools |
| --- | --- |
| Android | Java 17, AndroidX AppCompat, Fragments, XML layouts, View Binding, Material Components, RecyclerView, Canvas |
| Local storage | Room 2.6.1 backed by SQLite |
| Build | Gradle wrapper 9.1.0, Android Gradle Plugin 8.13.2, Android SDK 34, minimum API 26 |
| Tests | JUnit 4, AndroidX Test, Espresso |

## Project Architecture

A single activity hosts the [screens](app/src/main/java/com/team24/blockmate/ui). The building and living room use custom Canvas views. A separate [scene model](app/src/main/java/com/team24/blockmate/ui/home/FlatSceneModel.java) computes seating and speech bubbles so the rules can be tested on the JVM.

The [Java engine](app/src/main/java/com/team24/blockmate/engine) stores amounts in integer cents. It allocates leftover cents by largest remainder and records adjustments as new ledger entries. Generating settlement suggestions leaves that ledger unchanged.

Screens and services access data through [BlockmateRepository](app/src/main/java/com/team24/blockmate/data/repo/BlockmateRepository.java). The app uses Room and JVM tests use an in-memory implementation. Both run the same [repository contract](app/src/sharedTest/java/com/team24/blockmate/data/repo/RepositoryContractTest.java).

The app runs Room queries on the main thread for its small demo dataset. A larger deployment would need background database access and authenticated users.

## Installation and Usage

1. Open the repository root in Android Studio. Install Android SDK Platform 34 and Build Tools 35.0.0. Use JDK 21 to run Gradle.
2. Set `ANDROID_HOME` or put `sdk.dir` in your local `local.properties`. The initial dependency download needs network access.
3. Start an API 34 emulator and run the `app` configuration. The installed app runs offline without API keys or a server.

**Existing installations.** Room preserves data across upgrades, including names from older demos. For a presentation, use a fresh emulator. If you can discard local changes, **Home → Demo tools → Reset demo data** replaces the entire local dataset.

### Try the late-bill scenario

1. Open **Home** as a resident. Starting with fresh demo data, open the overflow menu and choose **Demo tools → Add late gas bill**.
2. Select **Mia** under **Viewing as**, open Home, and go to **Settle up**. Confirm Luca's pending payment of $29.36.
3. Choose the simplified view. The [regression test](app/src/test/java/com/team24/blockmate/engine/DemoSettlementTest.java) checks these two suggested transfers.

| From | To | Amount |
| --- | --- | ---: |
| Noah | Alex | $107.10 |
| Noah | Mia | $37.14 |

Switch to **Grace** to review rent as the landlord. Each demo identity has a preferred language. Use the toolbar to switch between English and Simplified Chinese.

### Build and test

Run from the repository root.

```bash
bash ./gradlew testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. For the Room and UI tests, use an unlocked API 34 emulator with disposable data. These tests reset the demo database.

```bash
bash ./gradlew connectedDebugAndroidTest
```

The JVM suite includes 137 tests. The device suite checks SQLite persistence, navigation, payment workflows, and language switching.

## Team Contributors

| Contributor | Main responsibilities |
| --- | --- |
| Portfolio author | Debt simplification, rent calculations and screens, notices, Room activation and persistence checks, delivery walkthrough |
| Interface developer | Project setup, shared data layer integration, navigation, building and living room views, marketplace, integration review and UI refinements |
| Billing developer | Bill splitting, ledger and settlement services, Bills and Settle up screens, late-bill demo integration |

**Image credits.** The team drew the building, living room, and avatars in code. The two marketplace product photos came from a retailer listing for the offline demo. Permission to redistribute those photos has not been established.
