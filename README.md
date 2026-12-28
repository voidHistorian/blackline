# Blackline

![BLΛCKLINE](docs/wordmark.svg)

**Android device tools and field research.**

Blackline combines display and audio information, a private browser, network tools and optional shortcuts in one Android 11+ app. **Settings → Device support** lists capabilities for the current phone. [Device research](docs/devices/README.md) tracks what has been tested across models and firmware.

[Download AV Xperia 1.2.0](https://github.com/voidHistorian/blackline/releases/latest) · [Setup and recovery](docs/setup.md) · [Findings](docs/findings.md) · [Contribute](CONTRIBUTING.md)

> **Experimental · One handset tested.** The signed 1.2.0 release upgraded the original 1.1 tile in place on a SoftBank 802SO running Sony's UK J8110 Android 11 build `55.2.A.4.332`. The status screen and display hardware agreed through three profile changes. The existing permission and tile position survived the upgrade.

## Design in Figma

Blackline shares SHWR’s design system. See the [design workflow](design/figma/README.md) for component reuse and local screen references. A Figma account is optional for contributors.

## Choose features in the development build

The signed 1.2.0 download contains the display tile and overview. The 1.8 development build combines the tools below in one app. Shutter Light and Shot Drop start off. Opening Blackline does not prompt for media, overlay or Accessibility access.

One APK serves all phones. It keeps the original Xperia package ID and signing identity. The retired Samsung Preview used a different identity and can coexist during migration. See [installation and updates](docs/features.md#installation-and-updates).

| Tool | How to use it | Access |
| --- | --- | --- |
| Private browser | Browse with local blocking, temporary tabs, optional in-app keys and fullscreen video controls. | Uses Internet access. [Session limits and storage](docs/features.md#private-browser). |
| Device dashboard | Tap Battery or Free space for battery, storage, RAM, network and last reported LTE signal. Tap Refresh to update. | Android supplies network status automatically. |
| Network check | Compare download speed and LTE readings. Each tap on **Test speed** can use 2 MB plus overhead. | Android grants Internet access automatically. Cloudflare sees your IP during a test. |
| Dual download | Download a direct HTTPS file over Wi-Fi and mobile data together, or compare Wi-Fi alone. | Android grants network control for requesting cellular service. The file host sees both connections in dual mode. [Limits and data costs](docs/features.md#dual-download). |
| Audio | Open to inspect available outputs and sound settings. | No permission prompt. |
| Shutter Light | Enable **Blackline · Shutter Light** in Accessibility on the supported J8110. Double-click the camera key to toggle the flashlight. | Android's hardware key filter. |
| Shot Drop | Allow media reading and overlays, then turn on screenshot thumbnails. Hold to drag or tap to share. | Android 11–12. Media read, display over other apps and automatic startup when enabled. |
| 4K display | Use the Quick Settings tile on the supported J8110. | Separate one-time ADB grant. |

Android grants permissions to the whole package. Blackline checks each feature separately. See [feature setup, standalone app migration and revocation](docs/features.md) before enabling a shortcut.

## Audio outputs

Open **Audio** to see the output types, sample rates and formats Android reports. The list updates as devices connect and disconnect while the page is open. You can also open Sony audio settings, Dolby Atmos, system sound and Bluetooth settings where available. This page works without the display grant and requests no additional permissions.

The list describes available outputs. Playback may use a different format. On the tested J8110 build, a separate note lists Bluetooth codecs found in the firmware. The active codec depends on the connection and is unavailable to this app.

## Jio on Android 11

[Read the Jio VoLTE field report](docs/jio-volte.md) for the configurations we tried, how we verified calls and SMS, and what remains untested. The app does not change carrier settings.

## What the tile does

| Profile | Android rendering size | Density | Use it for |
| --- | --- | --- | --- |
| Sony Auto | 1096 × 2560 | 420 dpi | Everyday use with less rendering work. Supported video can still reach 4K. |
| 4K display | 1644 × 3840 | 630 dpi | Fine text, graphics and apps that can use the larger canvas. |

The tile changes size and density together so text and controls stay roughly the same physical size. Android draws up to 2.25 times as many pixels. Apps and video services still choose their own content quality. Both modes stay at 60 Hz. Battery savings and optical detail remain unmeasured.

The display switch needs a **one-time ADB grant of WRITE_SECURE_SETTINGS**, a broad permission. Read the [setup and recovery guide](docs/setup.md) before granting it. The tile works offline without root, a bootloader unlock, Accessibility or a persistent helper. The app shows status and opens documentation links in your browser. Only the Quick Settings tile changes the display.

## What surprised us

A 4K application buffer sometimes ended up in a lower-resolution hardware mixer. Fullscreen video could reach the 4K mixer even while Android reported its default mode. On the tested phone, changing both size and density brought Home and Settings to the full-size hardware path too.

[See the measurements and how to repeat them](docs/findings.md). The notes also cover HDR, gesture navigation, animation timing and firmware compatibility.

## Help us test

- **Testing another phone?** [Share a read-only display report](https://github.com/voidHistorian/blackline/issues/new?template=device-report.yml). A different firmware needs its own evidence before enabling writes.
- **Same build?** Check whether Home, Back and Recents keep working after switching in both directions. Tell us which navigation mode you used.
- **Want to build something?** Start with the [contribution guide](CONTRIBUTING.md). Useful next studies include controlled battery measurements and checking how individual apps render at each size.

Please leave phone identifiers, screenshots containing personal information and raw device logs out of the repository. This independent community project has no affiliation with Sony or Samsung.

## Licensing

Code, scripts and application resources are [GPL-3.0-only](LICENSE). Original written documentation and research are [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). These licenses allow commercial reuse under their terms. Credit Blackline and AV Xperia contributors, link to the relevant revision and identify documentation changes. External references retain their own terms.

Blackline combines and sorts three [HaGeZi Multi lists](https://github.com/hagezi/dns-blocklists/tree/e3ecf06ea1f0fb55d552796dcfc1ac38c73a4bef/wildcard) in a [local domain table](app/src/main/res/raw/ad_domains.txt) under the [upstream GPL v3 license](https://github.com/hagezi/dns-blocklists/blob/main/LICENSE). See [how to reproduce the table](CONTRIBUTING.md#browser-filters) and [what the browser saves](docs/features.md#privacy-limits).
