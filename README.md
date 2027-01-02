# DualClone

Clone any installed app into Samsung Dual Messenger or a work profile with one tap. No root. The only network use is the update check.

[![Release](https://img.shields.io/github/v/release/Arora-Sir/DualClone)](https://github.com/Arora-Sir/DualClone/releases/latest)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Android 9+](https://img.shields.io/badge/Android-9%2B-3ddc84.svg)](https://developer.android.com)
[![Shizuku](https://img.shields.io/badge/Privileged%20API-Shizuku-8a2be2.svg)](https://shizuku.rikka.app)
[![Network: updates only](https://img.shields.io/badge/Network-updates%20only-success.svg)](#privacy)

[Download the latest APK](https://github.com/Arora-Sir/DualClone/releases/latest) | [Subscribe in Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.mohitarora.dualclone%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FArora-Sir%2FDualClone%22%2C%22author%22%3A%22Arora-Sir%22%2C%22name%22%3A%22DualClone%22%7D) | [Report an issue](https://github.com/Arora-Sir/DualClone/issues/new/choose)

<!-- Screenshots use demo data only. See the README screenshots section of CONTRIBUTING.md. -->
<p>
  <img src="docs/screenshots/home.png" alt="Home screen with the Cloned tab open, showing three apps cloned into a work profile" width="240">
  <img src="docs/screenshots/settings.png" alt="Grouped settings page with theme mode, color palette and Pure AMOLED black" width="240">
  <img src="docs/screenshots/palette.png" alt="More colors sheet with the Rose, Red, Cyan, Green and Mono presets and the custom color picker with a color square, hue strip and hex field" width="240">
</p>

## What it does

Samsung One UI only lets you enable Dual Messenger for a short list of messaging apps. Underneath, Dual Messenger is an Android user profile (User 95), and Android can install any app into a secondary profile with `pm install-existing`. DualClone lists every app on the device and runs that command for you through [Shizuku](https://shizuku.rikka.app).

* Clone and remove apps in Dual Messenger, a work profile (for example one created by Island) or another managed profile.
* Removal is verified. After `pm uninstall` the app checks the package manager again before it reports success, and it asks for confirmation first because removing a clone deletes that clone's data.
* Search, sort, and filter by All, Uncloned and Cloned. Bulk clone and remove with a per-app result list.
* Fast-scroll alphabet rail that stays slim when idle and expands with a floating preview bubble during drag.
* Special Access (AppOps) controls for a clone, such as All Files Access and Display over other apps.
* Paused work profiles are detected before any operation, and a dialog explains the problem without moving the list.
* DualClone never clones itself.
* System apps and a profile owner such as Island are never listed as clones, and DualClone refuses to remove a profile owner.
* Clones without a host app (orphans) are listed and can be removed.
* Back up and restore your clone list, AppOps presets and settings to a file, or only the parts you choose, with an optional password. A restore shows a preview first and ends with a result for each item. See limits below.
* Material You theming with presets, a custom color and a pure black option.
* A local command log shows exactly which `pm` and `appops` commands ran.

## Requirements

1. Android 9 or newer.
2. [Shizuku](https://shizuku.rikka.app) running on the device.
3. A secondary profile to clone into. On Samsung, enable Dual Messenger once for any app under Settings, Advanced features, Dual Messenger. For a work profile, create one with Island or another work profile manager.

## Device support

| Device | Dual Messenger (User 95) | Work profile | Notes |
| :--- | :--- | :--- | :--- |
| Samsung Galaxy phones on One UI | Supported | Supported | Developed and tested on Galaxy S24 Ultra |
| Samsung Galaxy tablets on One UI | Supported | Supported | Developed and tested on Galaxy Tab S10 Ultra |
| Other Android devices | Not available | Expected to work | Needs a managed profile. Covered by the emulator test suite, not tested on specific hardware |
| Samsung Secure Folder (User 150) | Not supported | Not applicable | Knox blocks shell access to it. DualClone shows guidance and opens Secure Folder instead |

## Install

1. Download `DualClone-vX.Y.Z.apk` from [Releases](https://github.com/Arora-Sir/DualClone/releases/latest), or subscribe with Obtainium. Later updates can also come from inside the app, under Settings, Check for updates.
2. Check the signing certificate. The release APK is signed with this SHA-256 fingerprint:

```text
SHA-256: ce587f8d2e080c114cd3c3467a3fd2a85901e03b0e8eb23b400198559c1d54fc
```

   The same fingerprint is in the notes of every release. A different fingerprint means the APK was not built by this project.
3. `SHA256SUMS.txt` on the release holds the checksum of the APK.

To read the fingerprint of an APK yourself:

```bash
apksigner verify --print-certs DualClone-vX.Y.Z.apk
```

## Set up Shizuku

1. Install Shizuku from its [releases page](https://github.com/RikkaApps/Shizuku/releases) or from Google Play.
2. Start it. On Android 11 or newer, enable Developer options and Wireless debugging, then follow the pairing steps in the Shizuku app. On older versions, start it from a computer with adb.
3. Open DualClone and allow the Shizuku permission when prompted. If the prompt does not appear, open Shizuku, go to Authorized applications and enable DualClone.

Shizuku stops when the device reboots unless you use a start-on-boot option. The status badge on the Home screen shows whether Shizuku is ready.

## Use it

1. Pick the target profile at the top of Home.
2. Find an app and tap Clone. The button changes when the clone is verified.
3. Open the three dots on a clone for Special Access.
4. To remove a clone, tap Remove and confirm. The original app in your main profile is not touched.

After removing a clone from a work profile, Samsung One UI Home sometimes keeps the old icon in the Work tab. Use Refresh launcher under Settings, Data to force it to redraw, or switch on the automatic refresh there. Dual Messenger clones update their icons automatically and do not require a launcher refresh.

## Limits

* Only the clone is created or removed. DualClone cannot copy app data between profiles, and backups cover your clone list and AppOps presets only. Reading another profile's app data needs root, which shell access does not provide.
* Android blocks some removals through device policy. DualClone shows the reason instead of a raw error.
* On Samsung devices the Dual App agent can remove Dual Messenger clones at boot, together with their data. DualClone can re-install them, or switch the agent off so nothing is removed, but it cannot bring deleted data back. Details are in the FAQ.
* Shizuku has to be running for every clone, remove and AppOps operation. Browsing the catalog works without it.
* Play Store distribution is not possible. DualClone depends on Shizuku and on listing every installed app (`QUERY_ALL_PACKAGES`), which Google Play policy does not allow for this kind of tool. Releases go to GitHub only.
* The interface is in English and Simplified Chinese and follows the system language. Release notes, command output and the audit log are not translated.

## FAQ

**Why does DualClone need Shizuku?** Installing an existing app into another profile is a privileged `pm` call. Shizuku lets an app run it as the shell user without root.

**Is it safe?** DualClone connects to GitHub Releases to check for and download verified updates. App catalog queries, profile management, and command executions remain local to the device. Every shell argument is validated before execution, and all operations are recorded in the on-device command log.

**Why does a cloned app ask me to sign in again?** A clone has separate app data, as Dual Messenger intends.

**A Dual Messenger clone disappeared after a reboot.** Samsung's Dual App agent (`com.samsung.android.da.daagent`) runs a cleanup when the device boots. Its code deletes launchable apps from the Dual Messenger profile unless they are on Samsung's whitelist or were installed through adb, and their data goes with them. This was read from the agent on a Galaxy Tab S10 Ultra (Android 17) and matched 16 test apps, see [issue 19](https://github.com/Arora-Sir/DualClone/issues/19). Other devices may differ. The reporter also saw clones disappear after the daily Auto restart on a Galaxy Z Fold8, which restarts the Android system without a full reboot. The automatic restore listens for the same boot broadcast and ran after such a restart on an Android 16 emulator, but only once the Shizuku server had been started again. If Shizuku does not come back by itself, start it and use the Restore button on Home. This has not been tested on a Samsung device. DualClone has two answers. By default it re-installs the removed clones about 90 seconds after boot (Settings, Data, Restore clones removed at boot), and Home offers a Restore button for any it finds missing. A restored app starts empty and asks you to sign in again. For clones that must keep their data, Settings, Data has an advanced switch, Keep clones through reboot. It switches the Dual App agent off through Shizuku, so the cleanup never runs. While it is off the Samsung Dual Messenger settings screen does not open, and you can turn it back on at any time. A clone made through Samsung's own Dual Messenger screen survived a reboot with the agent on. A work profile is a third option, because store-installed clones in an Island work profile on the same tablet were not removed by the same reboots.

**An icon stayed in the Work tab after I removed a clone.** The package manager state is already clean. Use Refresh launcher under Settings, Data.

**Will updates replace my install?** Yes, as long as the certificate fingerprint matches. Obtainium and the Android installer both enforce that.

**Where do I ask questions?** [GitHub Discussions](https://github.com/Arora-Sir/DualClone/discussions). Bugs go to [Issues](https://github.com/Arora-Sir/DualClone/issues/new/choose).

## Privacy

DualClone connects to the internet to check for and download updates from GitHub Releases. The check runs manually when selected in Settings, or once daily if scheduled checks are enabled (disabled by default). The app queries the GitHub Releases API for the latest release tag, downloads the signed APK, and verifies its SHA-256 digest before launching the system package installer. The network client transmits no user identifiers, hardware serials, telemetry, or app inventory data. Full permission rationales are documented in [PRIVACY.md](PRIVACY.md).

## Build from source

See [SETUP.md](SETUP.md). Contributions are welcome, read [CONTRIBUTING.md](CONTRIBUTING.md) first. Security reports go through [SECURITY.md](SECURITY.md).

## Documentation

* [ARCHITECTURE.md](ARCHITECTURE.md) explains the layers, the Shizuku command path and the Samsung multi-user background.
* [SETUP.md](SETUP.md) covers building and device testing.
* [docs/RELEASING.md](docs/RELEASING.md) covers signing and releasing, and [docs/UPDATES.md](docs/UPDATES.md) covers how users get updates.
* [CHANGELOG.md](CHANGELOG.md) lists changes.

## Credits

* [Shizuku](https://github.com/RikkaApps/Shizuku) by Rikka for privileged binder access without root.
* [thedjchi/Shizuku](https://github.com/thedjchi/Shizuku), a Shizuku fork with start-on-boot support.
* [Island](https://github.com/oasisfeng/island) by Oasis Feng for work profile research.
* [Dual-Manager](https://github.com/trunone/dual-manager) by trunone for Samsung Dual Messenger package management patterns.
* [DarQ-Reborn](https://github.com/Arora-Sir/DarQ-Reborn) for the theming and AppOps approach.
* [Material Color Utilities](https://github.com/jordond/materialkolor) by Google, ported to Kotlin by Jordon de Hoog, for generating accent palettes from a seed color (Apache License 2.0).
* Jetpack Compose, Room, Hilt, WorkManager and Coil from the Android and open-source communities. Licenses are listed in the app under Settings.

## License

Copyright (c) 2026 Mohit Arora. DualClone is free software under the GNU General Public License v3.0, see [LICENSE](LICENSE). It comes without any warranty.
