# System

> You do not rise to the level of your goals, you fall to the level of your systems.

A personal app for a to-do list, learning timetables, a task timer and self development, in an adventurous game look. Linux desktop first, Android later, one Kotlin codebase.

## What's in this first version (phase 0)

- The app shell: the dark top bar with the five sections, the paper background, and the game components (cards, buttons, chips, bars) with the Bungee and Nunito fonts.
- **Timetable:** the Courier campaign, loaded from its own module, with its map and 12 stages.
- **Timer:** a working free timer (15, 25, 45 or 60 minutes) that runs on the real countdown rules.
-- **To-do list:** the quest board, with views (all open, due this week, completed), quest details you can edit, and the New quest form that links a quest to a campaign part or leaves it as a side quest. Everything is saved in `~/.local/share/system-app/system.db`.
- **Today, Self development:** placeholders that say which phase brings them.
- `core`: the rules for tasks, the countdown, sessions, XP and levels, habits and timetables, with unit tests.
- CI/CD on GitHub Actions.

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

## Shipping or retiring a timetable

Each timetable is its own module, so it goes in and out through a normal release.

- **Ship one:** copy `timetables/courier` to `timetables/<name>`, change the data, add `include(":timetables:<name>")` to `settings.gradle.kts`, add the module to `app-desktop/build.gradle.kts`, and add it to `TimetableRegistry`.
- **Retire one:** remove those three lines and delete the folder.

## Fonts

Bungee and Nunito are from Google Fonts, under the SIL Open Font License. Their licences are in `licenses/`.
