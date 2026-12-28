# Samsung Galaxy S23 family

## Vertical line experiment

The [standalone display study](../../design/line-lab/index.html) works offline in a browser. Save the HTML file and open it on the affected screen. It makes no network requests, reads no device data and needs no app permissions.

1. Turn **Simulate line** off. Compare Black, Grey and White. Tap the full-screen field to exit. A line still lit on solid black is unlikely to respond to a black overlay.
2. Tap the affected column in the test area. Adjust Position and Gap in Reading to check whether moving text away from the line improves readability. There is no system overlay. Only this sample moves.
3. Compare with a screenshot viewed on a second screen. A missing line in the screenshot is consistent with a display-path issue but does not locate the fault. For a persistent line, follow [Samsung display support](https://www.samsung.com/us/support/troubleshoot/TSG10001447/).

This is a usability experiment. It cannot repair damaged display hardware. No physical panel result has been recorded.

**Status** — Installation blocked. An S23 Ultra owner reported that Google Play Protect blocked the browser-downloaded universal 1.8.0-dev APK at installation. The retired Preview 1.6.1 had installed with an older-version warning. No universal runtime checks are confirmed on this phone. Exact model code and firmware are pending.

[Google’s developer guidance](https://developers.google.com/android/play-protect/warning-dev-guidance) lists Accessibility among the sensitive declarations covered by this warning. Blackline declares an Accessibility service for the Xperia camera button. The declaration remains in the universal manifest even where the service is disabled. The exact trigger is unconfirmed. Leave Play Protect enabled and pause installation testing until the permission design and distribution path have been reviewed.

## First session

Confirm the exact public model and Android build locally. Record the Blackline version and navigation mode. Start with read-only checks. No Xperia display commands, firmware changes, app removals or special grants are part of this baseline.

| Feature | First test | Candidate equivalent |
| --- | --- | --- |
| Display | Compare the current mode and [Android-reported modes](https://developer.android.com/reference/android/view/Display#getSupportedModes()) with Samsung Display settings. Note whether adaptive refresh is enabled. | Link to system settings. Test motion smoothness and resolution separately where offered. |
| Camera button | Inspect available Side button shortcuts in One UI. Keep existing assignments. | An optional flashlight action launched by a user-configured shortcut. No Xperia key filter. |
| Shot Drop | Check the screenshot toolbar, Android share sheet and multi-window drag behavior with a disposable test image. | Explore a user-initiated share target before considering [media permissions](https://developer.android.com/about/versions/13/behavior-changes-13#granular-media-permissions). |
| Audio | Compare reported outputs before and after connecting a headset. | System sound settings. Verify Samsung-specific shortcuts separately. |
| Browser | Test tabs, predictive Back, keyboard insets, fullscreen rotation, caption visibility and Max reset with a silent sample. | Use the same player controls across devices. |
| Network | Record Wi-Fi and mobile availability. | Test simultaneous paths separately with an agreed data budget. |

Keep each result tied to the exact model and firmware. Any active test that changes a setting should record the original state and verify restoration. No Samsung hardware result has been inferred from the Sony tests.
