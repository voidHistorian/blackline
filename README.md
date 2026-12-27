# AV Xperia

A small Android app and a public lab notebook for the original Sony Xperia 1. The first tool is a **4K display** Quick Settings tile. The first research question was simple. When Android says 4K, how much detail actually reaches the display hardware?

[Download the signed APK](https://github.com/voidHistorian/av-xperia/releases/latest) · [Setup and recovery](docs/setup.md) · [Findings](docs/findings.md) · [Contribute](CONTRIBUTING.md)

> **Experimental · One handset tested.** The original 4K display 1.1 tile was tested on a SoftBank 802SO running Sony's UK J8110 Android 11 build `55.2.A.4.332`. AV Xperia 1.2.0 adds a status screen and shares the tile's device checks. The public build has host tests and APK verification. A full handset retest of 1.2.0 is pending.

## Jio on Android 11

[Read the Jio VoLTE field report](docs/jio-volte.md) for the configurations we tried, how we verified calls and SMS, and what remains untested. The app does not change carrier settings.

## What the tile does

| Profile | Android rendering size | Density | Use it for |
| --- | --- | --- | --- |
| Sony Auto | 1096 × 2560 | 420 dpi | Everyday use with less rendering work. Supported video can still reach 4K. |
| 4K display | 1644 × 3840 | 630 dpi | Fine text, graphics and apps that can use the larger canvas. |

The tile changes size and density together so text and controls stay roughly the same physical size. Android draws up to 2.25 times as many pixels. Apps and video services still choose their own content quality. Both modes stay at 60 Hz. Battery savings and optical detail remain unmeasured.

The display switch needs a **one-time ADB grant of WRITE_SECURE_SETTINGS**, a broad permission. Read the [setup and recovery guide](docs/setup.md) before granting it. No root, bootloader unlock, Internet permission, Accessibility service or persistent helper is required. The app shows status and opens documentation links in your browser. Only the Quick Settings tile changes the display.

## What surprised us

A 4K application buffer sometimes ended up in a lower-resolution hardware mixer. Fullscreen video could reach the 4K mixer even while Android reported its default mode. On the tested phone, changing both size and density brought Home and Settings to the full-size hardware path too.

[See the measurements and how to repeat them](docs/findings.md). The notes also cover HDR, gesture navigation, animation timing and firmware compatibility.

## Help us test

- **Another Xperia variant?** [Share a read-only display report](https://github.com/voidHistorian/av-xperia/issues/new?template=device-report.yml). A different firmware needs its own evidence before enabling writes.
- **Same build?** Check whether Home, Back and Recents keep working after switching in both directions. Tell us which navigation mode you used.
- **Want to build something?** Start with the [contribution guide](CONTRIBUTING.md). Useful next studies include controlled battery measurements and checking how individual apps render at each size.

Please leave phone identifiers, screenshots containing personal information and raw device logs out of the repository. This independent community project has no affiliation with Sony.

## Licensing

Code, scripts and application resources are [GPL-3.0-only](LICENSE). Original written documentation and research are [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). These licenses allow commercial reuse under their terms. Credit AV Xperia contributors, link to the relevant revision and identify documentation changes. External references retain their own terms.
