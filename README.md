# System

> You do not rise to the level of your goals, you fall to the level of your systems.

A personal app for a to-do list, learning timetables, a task timer and self development, in an adventurous game look. Linux desktop first, Android later, one Kotlin codebase.

## What's in it

- **To-do list:** the quest board, with views (all open, due this week, completed), quest details you can edit, and the New quest form that links a quest to a campaign part, the skill tree (phase 3), or leaves it as a side quest.
- **Timer:** boss fights. Start, pause and resume a quest; every session is saved; deleting a session puts its time back on the countdown. A quest only finishes when its countdown reaches 0, even if the app was closed. Then the victory screen shows the loot and any level-up. The free timer is still there for plain countdowns.
- **Progress:** 1 finished minute = 1 XP, a level every 100 XP, and a streak of days in a row with at least one finished quest. Finished time goes to the campaign part the quest was linked to.
- **Timetable:** the Courier campaign, loaded from its own module, with its map and 12 stages.
- **Today:** your level and XP, and the quest that's running now.
- **Self development:** a placeholder until phase 3.

Everything is saved in `~/.local/share/system-app/system.db`, outside the project, so rebuilding or reinstalling never touches it.

## Requirements

- JDK 21 (`sudo apt install openjdk-21-jdk`)
- Nothing else: the Gradle wrapper downloads Gradle and all libraries on the first run.

## Everyday commands

| What | Command |
| --- | --- |
| Run the app | `./gradlew :app-desktop:run` |
| Run all tests | `./gradlew allTests` |
| Build and test everything (what CI runs) | `./gradlew build` |
| Build the Ubuntu/Debian package | `./gradlew :app-desktop:packageDeb` |
| Install that package | `sudo apt install ./app-desktop/build/compose/binaries/main/deb/system-app_*.deb` |

## Modules

| Module | What it holds |
| --- | --- |
| `core` | The rules, with no UI: tasks and links, the countdown and sessions, rewards, XP and levels, habits, the timetable model |
| `ui` | The game look: colours, fonts, cards, buttons, chips, bars, the top bar |
| `feature-todo` | The quest board (phase 1) |
| `feature-timer` | The timer: free timer now, task timers in phase 1 |
| `feature-timetable` | Campaigns: the list, the map and the stages |
| `feature-selfdev` | The skill tree (phase 3) |
| `timetables/courier` | The Courier timetable |
| `app-desktop` | The Linux desktop app and its .deb packaging |

## The rules in `core`

- A task is on its own, or linked to a timetable and one part (Theory, Practical or Research), or to a self development item. The link and the countdown length are set when it's created.
- A task only finishes when its countdown reaches 0. Then its whole length goes to its parent, and to XP (1 minute = 1 XP).
- Deleting a session puts its time back on the countdown. Once a task is done, its sessions are locked.
- The free timer is a plain countdown: it stops at 0 and adds nothing anywhere.
- A daily habit needs one check-in a day. An hourly habit needs a check-in for every hour in its window. The streak counts full days in a row.
- Every 100 XP is a level.

## Adding a feature (the CI/CD loop)

1. `git switch -c feature/quest-board`
2. Build it, with tests.
3. Push and open a pull request. The **CI** workflow builds everything and runs all tests.
4. Merge when it's green.
5. Release it: `git tag v0.2.0 && git push origin v0.2.0`. The **Release** workflow tests again, builds the `.deb` and attaches it to a GitHub Release.

## Campaigns

Every campaign is 5 weeks on a fixed template: Roadmap → Foundations → Build → Review & Test → Share.

- **Ports and adapters.** Core owns the rules (`CampaignRules`, `CampaignTemplate`, `CampaignBuilder`)
  and the `CampaignSource` port. Two kinds of adapter plug into it:
  - shipped modules under `timetables/` (Courier is the test campaign);
  - the database (`CampaignRepository`), for campaigns made in the app with **+ New campaign**.
- **Deadline.** First day + 35 days. Finish every part of all 5 weeks before then,
  or the campaign is archived. Its history is kept.
- **Bring back.** An archived campaign can restart, from today and with every status back to To do,
  once you've completed another campaign since it was archived.
- **Week 4** has three review checkpoints: after 3, 7 and 14 days.

## Self development

Items are grouped by type. Five types come built in (Habits, Goals, Reflection, Books, Courses),
and you can add your own with **+ New type**. A type is a template: its extra fields
(a book's Author), what its steps are called, and how progress is measured:

- **Steps**: steps Done out of the total (books, courses, goals).
- **Check-ins**: every day, or every hour between two times. For an hourly habit, every hour
  must be checked in for the day to count. Missing a day resets the streak to 0.
- **Minutes**: time from finished linked quests against a target.

Quests can link to an item; when one finishes, its minutes go to that item.

Ports and adapters, as with campaigns: core owns the rules (`SelfDev`, `Habit`, `Reminders`)
and the `SelfDevPort` and `Notifier` ports. `SelfDevRepository` (SQLite) and `DesktopNotifier`
(`notify-send`) are the desktop adapters.

### Reminders

While the app is running: an hourly habit gets a notification at the start of each hour in its
window, and a last call at :50 if it isn't checked in. A daily habit is reminded from 20:00.

## XP

| Source | XP |
|---|---|
| Finished quest | 1 per minute |
| Daily check-in | 10 |
| Hourly check-in | 2 per hour |
| Streak milestone | +25 every 7th day in a row |
| Step Done | 25 |
| Campaign complete | 200 |

Each reward has a key and is recorded once in a ledger, so nothing can be farmed.
Undoing a check-in takes its XP back. When a campaign misses its deadline, the XP from quests
linked to it is lost, once per run, and bringing the campaign back doesn't return it.

## Today

The first screen. On the left, the **player card**: level, rank, XP bar, streak, XP earned today,
and badges. On the right: the motto, **today's quests** (the running one with Resume, then open
quests due today or overdue), **this week's stage** of each live campaign, and **today's XP log**,
newest first.

- **Streak:** any day you earned XP counts (a finished quest, a check-in, a step Done, a bonus).
  Losses don't. Today counts once it has something; until then the streak runs to yesterday.
- **Ranks:** Learner (levels 1–4), Apprentice (5–9), Adept (10–14), Expert (15–24),
  Master (25–49), Legend (50+).
- **Badges:** On a roll (7 days in a row), Unstoppable (30), Legendary streak (100). Earned once
  and kept, even if the streak later breaks. A notification shows when one unlocks.

## Changing the database

The database is never deleted. To change a table:

1. Change its `CREATE TABLE` in the `.sq` file to the new shape.
2. Add `N.sqm` next to the `.sq` files, where N is the current version (the highest `N.db` in
   `data/src/commonMain/sqldelight/databases`). Put the SQL that upgrades an old file in it,
   such as `ALTER TABLE item ADD COLUMN archived_on INTEGER;`.
3. Run `./gradlew :data:generateCommonMainSystemDatabaseSchema` to save the new `N+1.db` snapshot.
4. `./gradlew build` checks that the migration turns the old snapshot into the new schema.

The app upgrades your file the next time it starts.

### Shipping a campaign as a module

1. Add a module under `timetables/` with an object built with `CampaignBuilder.build(...)`
   and an adapter object that implements `CampaignSource`.
2. Include it in `settings.gradle.kts` and add it as a dependency of `app-desktop`.
3. Add the adapter to `TimetableRegistry.sources`.

To retire it, undo those three steps.

## Android

The phone runs the same app as the desktop, from the same code:

- `app-shared` holds the app and its stores (`commonMain`); only the clock and time zone differ by
  platform (`DeviceTime`, through `expect`/`actual`).
- `app-desktop` and `app-android` are thin launchers that pass in their own database and notifier.
- Layout follows Android's window size classes: under 600dp wide (a phone held upright) the sections
  move to a bottom bar and each screen shows its list or its detail, with Back between them.
  600dp and up shows them side by side.

Build a signed APK locally with `./gradlew :app-android:assembleRelease`. The signing key
lives outside the project: `~/.gradle/gradle.properties` holds `signing.keystore`,
`signing.storePassword`, `signing.keyAlias` and `signing.keyPassword`. CI reads the same values from
the repository secrets `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD` and `SIGNING_KEY_PASSWORD`.
**Back up the key and its password:** without them, the installed app can't be updated.

## Releasing

1. `./gradlew clean build`: every test, desktop and Android, plus the migration check.
2. `XDG_DATA_HOME=/tmp/system-dev ./gradlew :app-desktop:runDistributable`: the desktop app exactly
   as it's packaged must open without errors.
3. Merge to `main`, then `git tag vX.Y.Z && git push origin vX.Y.Z`. The Release workflow attaches the
   `.deb` and a signed `system-app-X.Y.Z.apk`.
4. Desktop: `gh release download vX.Y.Z --pattern "*.deb" --dir /tmp/system-deb` and
   `sudo apt install /tmp/system-deb/*.deb`.
5. Phone: `gh release download vX.Y.Z --pattern "*.apk" --dir /tmp/system-apk` and
   `adb install -r /tmp/system-apk/*.apk`. It installs over the previous version and keeps your data.
## Fonts

Bungee and Nunito are from Google Fonts, under the SIL Open Font License. Their licences are in `licenses/`.
