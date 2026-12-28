# Contributing to Blackline

A short, reproducible observation is useful even if you never write Java. Start with a [device report](https://github.com/voidHistorian/blackline/issues/new?template=device-report.yml) or describe one specific feature in an issue. Separate what you measured from what you inferred.

## Build locally

Use Node.js 22 or newer, JDK 21 or 23, Android SDK Platform 36 and Build Tools 36.0.0. Set `ANDROID_HOME` to the SDK and put the JDK on PATH or set `JAVA_HOME`. The build has no npm dependencies and runs offline with those tools installed.

```sh
node tools/build.mjs --test
node tools/build.mjs
```

The first command checks display profiles, download measurements, file ranges, private file buffers, simulated 5 GiB transfers, local domain filtering, browser address handling, double clicks and feature access rules without an Android SDK. The default build repeats those tests and uses the SDK constants to test audio labels and dashboard readings. It checks the manifest permission list, signs with a fresh disposable test identity and verifies the resulting `out/blackline-test.apk`. A test build cannot update a release installation. A fresh test key also prevents updating an earlier test build. Keep the production app installed on your regular phone and use an isolated test device for experimental work.

`node tools/build.mjs --unsigned` produces an aligned unsigned APK for maintainers to sign separately with Android apksigner. Official signing keys never enter the repository or CI.

## One Android build

The same APK targets Android 16 with Android 11 as the minimum. Keep the existing package identity. The separate Preview build is retired. Read the [device research guide](docs/devices/README.md) to add evidence for another model. Keep portable functions independent of vendor permissions and use feature-specific eligibility checks.

## Publishing update packages

Use a stable GitHub release tagged `vX.Y.Z` with a signed `Blackline-X.Y.Z.apk` asset. Increment both semantic version and Android version code. The APK version name must match the tag without the v. Never publish a development or disposable test build. Verify the GitHub SHA-256 asset digest, package name, production signing certificate and an in-place upgrade before announcing availability. The app checks the 30 most recent releases and skips drafts, prereleases and retired Preview packages. Keep the repository URL in UpdateRelease and project links aligned if the project moves.

## Browser filters

The app runs offline checks against a bundled table. To reproduce that table from the [pinned HaGeZi revision](https://github.com/hagezi/dns-blocklists/tree/e3ecf06ea1f0fb55d552796dcfc1ac38c73a4bef/wildcard), save the three original files without changing line endings.

| File from `wildcard/` | Local path |
| --- | --- |
| `multi-onlydomains.txt` | `build/bl-multi.txt` |
| `pro-onlydomains.txt` | `build/bl-pro.txt` |
| `ultimate-onlydomains.txt` | `build/bl-ultimate.txt` |

Run `node tools/pack-filters.mjs` from the root. The packer checks SHA-256, combines duplicate domains and records each list membership separately. A normal build needs only the checked-in table. To update, review the upstream license and changes, refresh the revision, date, hashes and test counts, then run the host checks. They also guard against common direct logging calls. These checks cannot determine what Android or WebView logs.

For a device test use synthetic content in a disposable install. Verify the initial Strict selection and test each level across launches. A site pause, blocked count, cookies and local storage should reset after closing. Keep browsing data out of issue reports.

## Optional feature checks on Android 11

Use a fresh emulator with a disposable build. Record results separately from physical Xperia tests.

1. Open Blackline. Expect no prompt, no active Accessibility service and no Shot Drop jobs. The display and shutter controls should report unsupported on the emulator.
2. Open Shot Drop, deny media access, then open Dashboard and Audio. Refresh the dashboard and check both pages remain usable.
3. Allow media access and display over other apps. Verify the app has no jobs until you switch on thumbnails. With standalone Shot Drop installed, cancel the confirmation first and check again.
4. Turn on thumbnails. Expect one image watch and one repair job. Restart immediately, unlock, and take a screenshot before opening Blackline. Check the thumbnail appears and closes on screen-off.
5. Turn the switch off and restart. Expect no thumbnail jobs or enabled boot receiver. Check the feature remains off even when its permissions are still available.
6. Enable again and revoke overlay access. Return to Blackline. Restoring access after the app detects revocation must leave the switch off.

For the job check, filter the emulator's `dumpsys jobscheduler` output locally for registered `dev.xperia.displayswitch/.ShotJob` entries. Keep raw output private. On a supported Xperia, test the Accessibility switch separately with the standalone flashlight service disabled.

## Review checklist

1. Keep the change focused. Include host tests and tell us what hardware, if any, ran it.
2. For display changes cover Auto, 4K, interrupted transitions and unexpected settings. Verify gestures after returning to the previous app. Include recovery steps.
3. Before proposing support for another firmware, verify its window manager interface and initial display metrics independently. Removing the device checks can send a different instruction on that build.
4. Explain each new permission, which action requires it and what works when denied. Keep unrelated tools independent of privileged display access.
5. Share concise results. Exclude full logs, identifiers, credentials, private keys, personal screenshots, APKs, bundled proprietary firmware and third-party code without permission.

Submit a pull request from a fork. By contributing, you offer your original code and app resources under GPL-3.0-only and original documentation under CC BY-SA 4.0. Retain attribution for any compatible material you reuse.
