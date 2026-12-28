# Device research

One APK. Each device record states which features were tested, on which build and what remains unknown. Record a separate result when firmware or a model variant changes.

| Device | Evidence | Next check |
| --- | --- | --- |
| [Xperia 1 J8110](sony-xperia-1.md) | Physical phone, Android 11 | Site-specific playback and captions |
| [Galaxy S23 family](samsung-galaxy-s23.md) | Play Protect blocked the universal 1.8.0-dev install on an S23 Ultra. | Permission review and read-only baseline |

## Adding a device

1. Copy the [record template](template.md) into this directory using a manufacturer and model filename. Add a row above. A [device report](https://github.com/voidHistorian/blackline/issues/new?template=device-report.yml) also works.
2. Record the model, Android release, public firmware build and Blackline version. Distinguish physical checks, emulation, owner observations and untested proposals.
3. Check the general tools first. Prefer an Android capability or a standard settings screen for portable functions. Gate vendor-specific writes on a verified model and firmware with a tested recovery path.
4. Capture the outcome of each test and how to reverse any changes. Keep unresolved cases visible. An install alone does not establish compatibility.

No USB access is needed to contribute. For an optional local ADB baseline, select the intended authorized device explicitly. `node tools/device-report.mjs` reads only from the serial selected in the local `ANDROID_SERIAL` environment variable. It prints a Markdown summary to the terminal. Review it before sharing. Keep serial numbers, account data, network identifiers, browsing history, photos and raw logs private.

Original research text is licensed under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Cite sources and identify modifications.
