# Contributing to AV Xperia

A short, reproducible observation is useful even if you never write Java. Start with a [device report](https://github.com/voidHistorian/av-xperia/issues/new?template=device-report.yml) or describe one specific feature in an issue. Separate what you measured from what you inferred.

## Build locally

Use Node.js 22 or newer, JDK 21 or 23, Android SDK Platform 36 and Build Tools 36.0.0. Set `ANDROID_HOME` to the SDK and put the JDK on PATH or set `JAVA_HOME`. The build has no npm dependencies and runs offline with those tools installed.

```sh
node tools/build.mjs --test
node tools/build.mjs
```

The first command runs the pure Java profile tests without an Android SDK. The default build repeats the tests, checks the manifest permission list, signs with a fresh disposable test identity and verifies the resulting `out/av-xperia-test.apk`. A test build cannot update a release installation. A fresh test key also prevents updating an earlier test build. Keep the production app installed on your regular phone and use an isolated test device for experimental work.

`node tools/build.mjs --unsigned` produces an aligned unsigned APK for maintainers to sign separately with Android apksigner. Official signing keys never enter the repository or CI.

## Review checklist

1. Keep the change focused. Include host tests and tell us what hardware, if any, ran it.
2. For display changes cover Auto, 4K, interrupted transitions and unexpected settings. Verify gestures after returning to the previous app. Include recovery steps.
3. Before proposing support for another firmware, verify its window manager interface and initial display metrics independently. Removing the device checks can send a different instruction on that build.
4. Explain each new permission, which action requires it and what works when denied. Keep unrelated tools independent of privileged display access.
5. Share concise results. Exclude full logs, identifiers, credentials, private keys, personal screenshots, APKs, bundled proprietary firmware and third-party code without permission.

Submit a pull request from a fork. By contributing, you offer your original code and app resources under GPL-3.0-only and original documentation under CC BY-SA 4.0. Retain attribution for any compatible material you reuse.
