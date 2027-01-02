# DualClone Architecture

This document describes the layers of DualClone, how a clone or remove travels from a tap to the package manager, and the decisions behind the design. DualClone is a single Gradle module with strict package layering.

## Layers

```text
ui              Compose screens, sheets, dialogs, navigation, view models
core            Shared UI text type and the design system (tokens, typography, components)
domain          Pure Kotlin models, repository and gateway interfaces, parsers, policies, backup codec
data            Room database, repository implementations, preferences
shizuku         ShizukuGateway implementation, process runner, binder lifecycle
update          The only package that uses the network: update check, APK download, SHA-256 check, install hand-off
work, receiver  Background reconcile worker and the runtime package event monitor
di              Hilt modules
```

Dependencies point inward. `ui` depends on `domain` and `core`. `data` and `shizuku` implement `domain` interfaces. `domain` imports nothing from Android UI or from `data` and `shizuku`. `ArchitectureTest` fails the build when `ui` imports the Shizuku transport or the Shizuku API, when the pure `domain` packages import Android types, when `domain` imports `data`, `ui` or `shizuku`, or when anything outside `update` touches the network.

### Package map

| Package | Contents |
| :--- | :--- |
| `core/common` | `UiText`, a string resource or plain text value that view models emit so they never hold a `Context` |
| `core/designsystem` | Spacing, shapes, typography and motion tokens, contrast-safe status colors, buttons, cards, sheets, dialogs, palette grid |
| `domain/model` | `Profile`, `ProfileKind`, `CloneState`, `CloneEntry`, `OpResult`, `ListResult`, `PmErrorCode` |
| `domain/repo` | `ShizukuGateway`, `ProfileRepository`, `CloneRepository`, `AppOpsRepository` and related ports |
| `domain/pm` | `PmOutputParser`, which turns `pm list users`, `pm list packages`, `install-existing` and `uninstall` text into typed results |
| `domain/policy` | `ProfilePolicy`, the single place that decides which profiles are valid clone targets |
| `domain/backup` | Backup JSON codec and the restore planner |
| `data/db` | Room entities and DAOs for the catalog, clone state, AppOps presets and the command log |
| `data/repository` | Implementations of the domain repositories |
| `shizuku` | `ShizukuManager` for binder state, the command runner and gateway implementations |
| `work` | Periodic reconcile worker |
| `update` | Update check, APK download, SHA-256 verification and install hand-off. The only package that uses the network |
| `ui/screen`, `ui/sheet`, `ui/components` | Home, Settings, diagnostics, bottom sheets and cards |
| `ui/viewmodel` | State holders that call repositories |

## Multi-user model

DualClone reads the profile list with `pm list users` and maps each entry to a `Profile`.

| Profile | How it is recognized | Clone target |
| :--- | :--- | :--- |
| Primary (User 0) | User id 0 | Never. It is the source of packages |
| Samsung Dual Messenger (User 95) | User id 95 | Yes |
| Work or other managed profile | `FLAG_MANAGED_PROFILE` (0x20) | Yes |
| Samsung Secure Folder (User 150) | Knox user id 150 | No. Guidance card only, no shell command is sent |
| Other full users | Neither of the above | Hidden unless the advanced switch is on |

A profile with `FLAG_QUIET_MODE` (0x80) is paused. DualClone shows a Paused chip and warns before operating on it.

Cloning runs `pm install-existing --user <id> <package>`. Removing runs `pm uninstall --user <id> <package>`. The APK is shared with User 0, so there is no version drift between a clone and its host.

## Command path

1. A view model calls a use case or repository, for example `CloneRepository.clone`.
2. The repository validates the package name with `PackageValidator` and checks `ProfilePolicy`. DualClone's own package is always refused.
3. The repository calls `ShizukuGateway.run`. The Shizuku implementation starts the process through Shizuku, drains stdout and stderr concurrently so a large output cannot block on a full pipe, and destroys the process at the deadline.
4. `PmOutputParser` turns the raw output into a `PmErrorCode` or success.
5. After a mutation the repository verifies it with `pm path --user <id> <package>`. Only a verified result flips the state to cloned or removed. `OpResult.Success` carries `verified`.
6. The result, user id and exit code are appended to the command log, which is capped at 500 rows.

`ShizukuGateway` is an interface. Production binds the Shizuku implementation. Unit tests use a fake. The emulator test suite binds a gateway built on `UiAutomation.executeShellCommand`, so CI needs no Shizuku.

## Clone state

Clone state is written by one repository with a per-profile mutex. A failed `pm list packages` never overwrites known state with an empty set. It marks the state as stale. Each package in a profile is classified as installed, hidden, suspended or not installed, because a frozen app is missing from the default package list but still exists.

State is refreshed on resume, after every mutation, from dynamic package change broadcasts while the process is alive, and by the reconcile worker. Android 8 and newer do not deliver implicit package broadcasts to manifest receivers, so the process-bound registration is the live source and the periodic worker is the fallback.

## Persistence

Room stores the app catalog, clone state, AppOps presets and the command log. The schema is exported to `app/schemas/` and committed. Version 1 is the baseline, so there is no migration test yet. Every schema change must add one. Search is a plain `LIKE` query over the catalog. The catalog is a few hundred to a few thousand rows, so no full-text index is used. Theme settings live in preferences.

## Background work

`ReconcileWorker` runs on a battery-not-low periodic schedule, on package events and on demand. It refreshes the catalog, reconciles clone state with the operating system, prunes orphan rows and re-applies saved AppOps presets. It reports through a status line in the app and posts no notification.

## Clones removed at boot

Samsung's Dual App agent (`com.samsung.android.da.daagent`) handles BOOT_COMPLETED in `DualAppIntentReceiver`. For every package in the Dual Messenger profile it keeps the package when it is whitelisted, is one of the agent's default packages, has `com.android.shell` as its initiating package, or has no launcher activity. It deletes every other launchable package with `deletePackageAsUser`, so the app data goes too. This was read from the agent's dex on a Galaxy Tab S10 Ultra running Android 17 and matched 16 test apps. The initiating package belongs to the original app in User 0, so DualClone cannot change the outcome for a clone without reinstalling the original through adb.

DualClone recovers instead of preventing. Reconcile keeps a clone it created, in Dual Messenger only, as `LOST` when the package disappears while the original is still installed, and stamps the row with the moment the loss was noticed. `BootReceiver` schedules `RestoreAfterBootWorker` 90 seconds after the boot broadcast so the run never races the agent's cleanup. The worker reconciles, then re-installs the `LOST` clones noticed after that broadcast, and retries while Shizuku is not ready. Clones lost earlier, for example removed by hand, are not restored automatically. Home offers a Restore button for every `LOST` clone, and a Settings switch turns the automatic restore off. A restored app starts empty because its data was deleted with the clone.

A `system_server` restart without a kernel reboot, such as a scheduled Auto restart, follows the same path. AOSP's `UserController` does not skip `BOOT_COMPLETED` after a runtime restart, and the restore window starts when `BootReceiver` runs rather than at kernel boot, so each restart gets its own window. Shizuku is the weak link. In an Android 16 emulator run, with a restart forced by `am hang --allow-restart`, the Shizuku server process (13.7.0, thedjchi fork) survived but the new DualClone process could not reach it, and the worker restored the clone only after the server was started again. The forced restart also put the freshly installed app in the `NEVER` standby bucket, which held the job until the bucket was set back by hand. Samsung devices and Samsung's own Auto restart are untested.

Prevention is a second, opt-in path. Android refuses to let the shell change one component of another app (`pm disable` on the receiver fails with `Shell cannot change component state`), so the only lever is the whole package. `SamsungAgentGuard` runs `pm disable-user --user 0 com.samsung.android.da.daagent` or `pm enable`, and always reads the state back with `pm list packages -d --user 0`. A disabled agent receives no BOOT_COMPLETED, so no cleanup runs and clones keep their data. The Settings switch is hidden when the agent is not installed or Shizuku cannot tell. The agent also owns the Samsung Dual Messenger settings and its whitelist sync, so the switch is off by default and its text names that cost. Rejected levers: the agent's whitelist has no write path for the shell, hiding a package before shutdown leaves a clone that cannot run, and reinstalling the original through adb to make its initiating package `com.android.shell` is undone by the next Play update.

## Knox Secure Folder

Knox blocks shell access to User 150. DualClone never sends a command to it. The profile appears as a chip with a lock badge, and tapping it shows a guidance card with a shortcut that opens Secure Folder.

## Launcher ghosts

After a verified removal in a work profile, Samsung One UI Home can keep a stale icon in the Work tab. The package manager state is already clean at that point, so DualClone cannot detect it. Settings offers Refresh launcher, which runs `am force-stop com.sec.android.app.launcher` through Shizuku on devices where that package exists, and an automatic restart toggle scoped strictly to work profiles. Dual Messenger removals do not trigger launcher restarts because Dual Messenger icons update cleanly via framework package broadcasts. `scripts/device/ghost_probe.py` reproduces and diagnoses the case.

## Design decisions

* Single module. A multi-module split adds build time and Hilt wiring that a codebase this size does not need. Package layering and an architecture test hold the boundaries.
* `pm` text parsing behind `ShizukuGateway`. A typed binder call to the package manager is possible later and would only change the gateway.
* Backups hold the clone list and AppOps presets. App data is not backed up because shell access cannot read another profile's data directory without root.
* Network contained in one package. `update/` owns every network call and the install hand-off. Nothing else may import `java.net`, `javax.net`, OkHttp or Retrofit. An architecture test and `scripts/release/check_network_imports.py` enforce it. See `docs/UPDATES.md`.
* One launcher entry. LeakCanary was removed because it added a second launcher icon.
* Adaptive icon content sits inside a 52 percent safe zone so Samsung squircle and circle masks never clip it.
* App cards use two lines so the app name gets the full width. The profile badge sits on the second line.
* System apps are filtered on every tab, using both `FLAG_SYSTEM` and `FLAG_UPDATED_SYSTEM_APP`.
* External links resolve the default browser first, so document apps that register for http links do not intercept them.
* Launcher restart scoped to work profiles. Dual Messenger package changes broadcast cleanly through Samsung framework intents. Automatic launcher restarts are scoped strictly to work profile removals to avoid unnecessary home screen redraws.
* Startup grace period for destination state. A 1500 millisecond grace window prevents empty profile guidance cards from flashing during cold boot before Shizuku profile discovery completes.
* Expandable fast-scroll rail. A 4dp thumb when idle expands smoothly into the full alphabet rail with haptic feedback and a floating preview bubble only during touch and drag. App cards reclaim full horizontal width with zero rail padding, and system gesture exclusion is active only while dragging.
* Direct list start without group headers. Group letter headers and top reconcile status are removed from the main column so cards start immediately beneath filter tabs. Quiet reconcile timestamps sit in the list footer.
* Profile notices are dialogs. A paused profile, a copy of DualClone inside a profile and a failed profile scan open as a dialog styled like the Secure Folder one, so the list never shifts down. A notice shows once, stays dismissed while the problem lasts and returns when the problem returns or the profile chip is tapped again. A notice with no action shows one tonal Dismiss button on the right.
* Debug builds are labelled DualClone Debug through a debug-only `app_name` string.
* The updater opens the APK connection while `SHA256SUMS.txt` loads, which removes one redirect chain from the wait before the first byte. `UpdateClient.downloadApk` takes a `beforeBody` hook that runs after the response headers and before any byte is stored, and `UpdateEngine` uses it to wait for the checksum list. The list is not fetched during the update check, because the check contacts only the GitHub API. The sheet shows an indeterminate bar until bytes flow. The connect timeout is 4 seconds per address because the download host has several addresses and some networks stall on the first one (measured 11.5 s with 10 s and 6.7 s with 4 s). Racing the addresses (happy eyeballs) would remove the rest of that stall. The platform `HttpURLConnection` tries addresses one at a time and cannot race them, OkHttp 5 can (fast fallback, on by default, a new attempt every 250 ms), and the project allows no HTTP library. So racing is a decision not to do it while that rule stands, not a pending bug. Debug builds log each hop (host, status, milliseconds) and the download phases through Timber with the tag text UpdateTiming, release builds plant no tree and log nothing.
* Modal dialog button layout. Multi-action alert dialogs place dismiss buttons on the left and primary actions on the right with natural button widths and an expanding spacer, preventing label truncation when button labels exceed standard widths.

## Testing

| Suite | Where | What it covers |
| :--- | :--- | :--- |
| Unit tests | `app/src/test` | Parser fixtures, validators, policy, clone state machine, backup codec, migrations |
| Instrumented e2e | `app/src/androidTest/.../e2e` | Clone, verified remove, profile listing and manifest invariants on an emulator with a managed profile, run by `.github/workflows/e2e.yml` |
| Device suite | `scripts/device/e2e_test.py` | UI flow on a real device, including Samsung Dual Messenger, Knox and launcher ghosts |
| Ghost probe | `scripts/device/ghost_probe.py` | Package manager and launcher state around a clone and remove cycle |
| Release checks | `scripts/release/verify_release.py` | Signature, exact permission allow-list, one launcher activity |

See [SETUP.md](SETUP.md) for commands.

## Background and goals

This section explains the platform constraints and design reasoning behind the layers above.

### Background

Android has supported multiple users since 5.0. Samsung One UI uses a lightweight secondary user for Dual Messenger. It is user id 95 on the devices this project was developed on, and it is created the first time you enable Dual Messenger for an app. Cloned apps run in that user with their own data, and One UI marks their launcher icons with a badge.

One UI Settings only offers Dual Messenger for a short list of apps, mostly messengers. The restriction is in the Settings UI. At the package manager level, any app that is installed for the primary user can be installed for the secondary user with `pm install-existing`, which a privileged shell can run.

### Alternatives

* Work profile managers such as Island and Shelter create a managed profile. That works for any app, but it adds work profile UI such as the Work tab, a briefcase badge and a paused state, and it isolates more than some people want.
* Other Shizuku based clone tools exist. DualClone does not benchmark against them or make claims about their behavior.
* Samsung Secure Folder is a separate Knox container and cannot be driven from a shell.

### Design goals

#### Fast, local catalog

The installed app list is cached in a local Room database, so the Home screen has data to show while the package manager is queried. Search runs over that table. No startup time or search latency figure is published because none has been measured for a release build.

#### Local by default, network for updates only

Package operations and app catalog queries execute locally on the device. Network connectivity is restricted to querying GitHub Releases for signed APK updates and downloading them upon user request. All network operations reside in the `update` package, and `scripts/release/check_network_imports.py` fails the build if network imports appear anywhere else. See [docs/UPDATES.md](docs/UPDATES.md).

#### Honest about platform limits

* Knox Secure Folder blocks shell access. DualClone explains that and opens Secure Folder instead of failing with an error.
* A paused work profile cannot receive package changes reliably. DualClone shows the state and warns first.
* Samsung One UI Home can keep a stale icon after a clone is removed from a work profile. DualClone offers a manual launcher refresh and an automatic toggle scoped to work profiles.
* Clones share the APK with the primary user, so there is nothing to update separately. Updating the host app updates every clone.

#### Verified changes

A command that exits with success is not treated as proof. DualClone checks the package manager again after every clone and removal and records the result in a local command log.

#### One launcher entry

Debug tooling must not add icons to the app drawer. The app registers a single launcher activity, and the release check fails if there are more.
