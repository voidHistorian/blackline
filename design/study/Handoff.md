# Blackline design handoff

28 December 2026 · Archived prototype study · No device writes

These notes describe the design review before implementation. The Preview target has since been retired. See the [current feature guide](../../docs/features.md) for the unified app.

[Interactive review](Blackline.html) · [Five-page summary](Blackline.pdf) · [Research and decision record](Review.md)

## Morning update · Light only

The [second study](Light.html) supersedes the original Home recommendation below for the next design pass. The owner chose light mode and four details. Keep the twin segmented readings on Home, the large dial inside Dashboard, the solid and dashed scale comparison inside Display and a black Private browser button fixed above the gesture area. Keep existing SHWR sizing and navigation. Test moving the dial to Home only if Dashboard is too hard to discover. Website colors and video content remain independent of app appearance.

### Browser priorities

1. **Tapped links.** [PrivateBrowser](../../app/src/main/java/dev/xperia/displayswitch/PrivateBrowser.java) enables multiple windows but lacks [onCreateWindow](https://developer.android.com/reference/android/webkit/WebChromeClient#onCreateWindow(android.webkit.WebView,boolean,boolean,android.os.Message)). This explains a class of silent failures. A specific site was never inspected. Test local links with a blank target, a tapped scripted window, ordinary redirects and an unsolicited popup. Start with one child tab in the same disposable session. Require a user gesture, show the destination origin, apply the same scheme restrictions, blocker and permission policy from the start, and reject unsolicited windows. Back closes the child when its own history runs out. End destroys both. Avoid logging destinations.
2. **Cinema.** [SessionPlayer](../../app/src/main/java/dev/xperia/displayswitch/SessionPlayer.java) fits the image today. Browser fullscreen uses a separate WebView custom view. Validate each independently. Fit preserves the complete frame. Fill maintains aspect ratio and crops equally, about 12% off each vertical edge for 16:9 on 21:9. Offer both buttons and pinch. Keep controls and app-rendered captions outside the crop. If a site supplies its own controls or burned-in subtitles, check them on the phone and retain Fit as an escape. A separate Max action requests [window brightness](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#screenBrightness) during foreground fullscreen only. Restore the prior override on exit, loss of focus, playback errors and session cleanup. Leave system brightness, display profile and color settings alone. Confirm the [HDR playback path](https://developer.android.com/media/grow/hdr-playback) separately. Only indicate HDR when verified. Brightness alone cannot convert SDR.
3. **Optional keyboard.** Start off. Offer Blackline keys in Address and Find, without suggestions, learned history, clipboard, voice input or network requests from the keyboard. Show when the system keyboard takes over on a website. Existing [no-learning flags](https://developer.android.com/reference/android/view/inputmethod/EditorInfo#IME_FLAG_NO_PERSONALIZED_LEARNING) are requests to the keyboard. Submitted data still reaches its destination. Check focus transitions, dismissal, accessibility and non-Latin input before expanding scope. No device-wide keyboard service is proposed.

Rebuild in this directory with `node build.mjs`, then `node build-light.mjs`. Run `node check-light.cjs` using the Playwright setup below. This prototype uses a fixed illustration and simulated tabs, brightness and keyboard. It performs no browsing. Desktop checks passed at 320, 390, 728 and 1250 pixels in Edge and WebKit. Two-finger input was emulated in Edge. Android verification is pending.

## Original comparison

Open the HTML directly in a modern browser. All prototype resources are inline. No network is needed. The editorial links are voluntary exits to the cited public sources. There is no input for a real address or keyword. All numbers, readings, privacy settings, playback, connections, transfers and permission states in the study are fictional.

## Recommendation to test

Start with **Pick**, the bottom address field and grouped shortcuts. Keep the 4K tile as the only way to change the Xperia display. Start in Preview with the feature set allowed by its then-separate manifest. Keep the full Xperia version on its existing route during comparison. No native design change has been approved by this review.

| Task from Home | Full 1.6 baseline | Pick | Risk or recovery |
| --- | --- | --- | --- |
| Open browser | 1 tap | 1 tap | Test unintended launches next to the system gesture area. |
| Inspect capacity | 1 | 1 | Both readings lead to Dashboard. Name them as remaining charge and free space. |
| Open network check | 1 | 1 | The test itself still needs a deliberate second action. |
| Open Dual download | 1 | 1 | A, B and C take 2. Keep a dedicated row if this task matters. |
| Open audio tools | 1 | 1 | Capabilities and the route in use are distinct. |
| Inspect one shortcut | 1 | 2 | Restore named rows if people have to open the group to check state. |
| Find setup or recovery | Direct project row after scrolling | Settings or Display | Keep both recovery paths in production. The prototype models the guide, not external project navigation. |

Counts are path lengths from the existing implementation and the proposed model. No speed or preference result was inferred from them.

## Source of truth

- [Overview](../../app/src/main/java/dev/xperia/displayswitch/Overview.java) renders different content for the preview and full package. [Page](../../app/src/main/java/dev/xperia/displayswitch/Page.java) defines the existing groups and the inset behavior.
- [Dashboard](../../app/src/main/java/dev/xperia/displayswitch/DashboardActivity.java) uses the used fraction in its bars. The proposed gauges instead represent remaining fractions. Do not reuse the used fraction without converting it.
- [Network check](../../app/src/main/java/dev/xperia/displayswitch/NetworkCheck.java) owns the speed test. [Dual download](../../app/src/main/java/dev/xperia/displayswitch/DualDownload.java) owns the explicit route and progress. The production limits stay in [FileRanges](../../app/src/main/java/dev/xperia/displayswitch/FileRanges.java).
- [Browser](../../app/src/main/java/dev/xperia/displayswitch/PrivateBrowser.java), [session lifecycle](../../app/src/main/java/dev/xperia/displayswitch/BrowserSession.java) and [media controls](../../app/src/main/java/dev/xperia/displayswitch/WebMediaControls.java) own private behavior. The HTML is only a state sketch. Never implement a native browser by loading the prototype as a remote page.
- [Features](../../app/src/main/java/dev/xperia/displayswitch/Features.java) and [watcher](../../app/src/main/java/dev/xperia/displayswitch/Watch.java) keep grants separate from activation. [Audio](../../app/src/main/java/dev/xperia/displayswitch/Audio.java) reports supported formats.

## Component and token mapping

The native SHWR Settings screen and Blackline Page agree on a neutral base and grouped rows. The historical Orbit token file also includes colored surfaces for other launcher tasks. For example, its canvas is #0C0C14 while Settings uses #0C0C0C. Preserve those distinctions. Keep the current role of the launcher canvas intact.

| Role | Current dark reference | Proposed light | Treatment |
| --- | --- | --- | --- |
| Base | #0C0C0C | #FCFCFB | Use a semantic surface alias in each theme. |
| Group | #1C1C1C | #EEEFEB | 22 dp outline. Do not nest panels to simulate hierarchy. |
| Main text | #F6F6F6 | #141414 | 17 sp medium labels, 32 sp native detail headings. |
| Secondary text | #B9B9B9 | #595957 | 14 sp, multiple lines allowed. |
| Rule | #363636 | #D0D1CC | Decorative separation. Status cannot rely on a divider. |
| Accent | #A39DFF | #5D4DC3 | Mark detail only in the study. Keep selection identifiable in grayscale. |
| Controls | 48 dp minimum | Same | Retain 54 dp minimum switch row and 18 dp page inset. Use the system action style first. |

The HTML uses scalable 418 × 975, 411 × 882 and 393 × 851 logical frames. The phone comparison is smaller than real size. Treat its outline, fonts, status symbols, corner radii and keyboard silhouette as approximations. Keep controls away from the display cutout and live system edges. On native layouts, test 130% and 200% font scaling, optional hardware keys, both hands, and RTL.

## Figma change list

The live shared bridge was unavailable. This file is a specification, separate from the app’s earlier standalone import experiment. No Figma IDs were inferred. Do not run the legacy standalone importer in SHWR.

1. Follow the existing shared workflow to verify the file, lock, current page list and selected main components. Recheck the proposed **07 — Blackline** name against the live page list.
2. Place existing Settings rows, permission steps and action instances first. Keep icons linked. Compare a matching SHWR and Blackline feature with both grants off, then one allowed and revoked.
3. Compose **Remaining capacity** from two labeled meters sharing one Dashboard destination. For missing data render a dash, accessible “Unavailable” label and no arc. For a real zero render zero and an empty track. For full charge leave space for 100% and the unit.
4. Compose **Private session** with visible End, top or bottom address, editing, hidden address, recoverable origin, Strict selected, site paused and restored. Pair **Download destination** with no file, replacement warning, public confirmation, cancellation, low space and completed state.
5. Compose **Media** with seekable, live, unavailable, protected, no subtitles, captions on and landscape. Compose **Network** with offline, current route, running, route lost, previous sample and unverified connection. Keep component variants local until there is a second use case.
6. Compare at all three sizes in both themes. Verify live links and read back changed nodes. Keep a before snapshot and an archive description. Avoid wholesale token imports. No sharing or publication is part of this study.

## Acceptance run

Use synthetic content. Record only the device class, configuration, task, first control chosen, corrections and whether the user correctly explained the result. Do not collect typed queries, browsing screens, files, personal identifiers, server addresses or raw logs.

| Drill | Pass condition | Reversal |
| --- | --- | --- |
| Find power and space | Can state remaining percentage and available GB | Replace the second ring with text if misread. |
| Switch display | Names Quick Settings and can find recovery | Restore the visible tile instruction. |
| Keyboard and origin | Both hands can edit, submit or cancel without obscuring the host | Retain the current field position until corrected. |
| End a session | No accidental exits, explicitly saved copy remains, temporary file is gone | Keep End explicit and avoid a gesture-only exit. |
| Network and audio | Identifies mobile cost and unsupported active-codec inference | Restore detailed labels at the decision. |
| Revoke permissions | No grant starts the watcher. Revocation stops it. | Block rollout for any failure. |

## Reproduction

Run `node build.mjs` in this directory. It reads the existing Android vectors and builds the offline HTML and embedded field notes. It changes no Android or Figma resources. The icon paths and wordmark stay with the project.

For optional inspection, use Playwright Core 1.66.1 on the Node resolution path with an installed browser. Run `node check.cjs` with `CHANNEL=msedge`, then with `CHANNEL=webkit`. The checks are for the study, independent of the Android build. Run `node print.cjs` with Edge for the five-page PDF. No server is required.

The Windows checks covered four compositions × three frames × two themes per engine. There were 1,456 state inspections including revisits in each run. They check sizes, overflow, selected state transitions and network requests. They do not establish accessibility conformance, system behavior or battery performance.

Original code and vectors follow the project GPL-3.0-only terms. Original design writing follows CC BY-SA 4.0. External sources retain their own terms.
