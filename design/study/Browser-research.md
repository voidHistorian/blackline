# Blackline browser, best-of research

29 Dec 2026, 17:05 IST. Desk research only. No code, device or Figma changes. S23 work paused at AV's request.

AV's ask (16:49 IST): "look at all the top browsers and how they approach things, [media] downloads and everything, and keep the best of all of them... in terms of usability it should actually make sense."

## Where Blackline is today

Bottom address row, 6-icon bar (back, forward, reload, media, download, file). Private only: session ends on app switch, no bookmarks or history, tabs only from tapped links (max 4), one 32 MiB temporary file or a streamed save to Downloads. Blocking is by domain (HaGeZi), so ads served from the same host or inside the stream stay. Strong media panel and Cinema already.

## Tags

- D = fits the current disposable session
- B = needs work to continue in the background (foreground service)
- K = needs something kept between sessions or across app switches

## Area by area

| Area | Best in class | Seen in | What Blackline takes | Tag | Feasible in WebView |
| --- | --- | --- | --- | --- | --- |
| Layout | One bottom bar that shrinks on scroll, swipe it sideways to change tab, up for all tabs | Safari iOS 26 (Bottom/Compact), Chrome, Samsung Internet | Shrinking bottom bar, swipe for tabs, fewer bar icons (move media/file into a menu) | D | Yes |
| Tabs | Grid switcher with a + button, close per tab | Safari, Chrome, Brave | Real tab grid and new tab, raise the cap | D | Yes |
| Ending | Fire button, per tab or all | DuckDuckGo Fire Tabs | Keep the X, add burn per tab in the grid | D | Yes |
| Lock | Private tabs survive leaving the app, locked by password | Samsung Internet Secret mode, DuckDuckGo app lock | Session survives a quick app switch, locks with PIN, ends after a timeout | K | Yes (fingerprint broken on this Xperia, so PIN) |
| Downloads | List of downloads, progress, pause and resume, keeps going in background | Chrome, Brave, Samsung Internet (Brave's is often reported flaky) | Downloads sheet with several files, pause/resume over HTTP ranges, notification while running | D, B for background | Yes, ranges already exist in FileRanges |
| Media saving | Save a page's video or audio for offline | Brave Playlist | Save the playing file when it is a direct file; say clearly when a stream can't be saved | D | Partial: direct files only, not HLS, DRM or blob |
| Background media | Audio keeps playing with the screen off, pop-up player | Brave, Samsung Video assistant | Background audio and picture in picture | K + B | Yes, only if the session can survive app switch |
| Blocking | Per-site shield with counts, cosmetic hiding of ad boxes, YouTube ad handling | Brave Shields, uBlock Origin (Firefox), DuckDuckGo YouTube blocking | Add element hiding (EasyList cosmetic rules) on top of domain lists | D | Partial: hides empty ad boxes; YouTube-style ads need scriptlets, fragile |
| Reading | Reader view | Safari, Firefox | Reader view (Readability.js, Apache 2.0) | D | Yes |
| Page tools | Force dark, desktop site, text size, find | Samsung Internet, Brave, Chrome | Add force dark and desktop site to the shield menu | D | Yes |
| Search | Suggestions while typing, bangs | Chrome, DuckDuckGo | Opt-in DuckDuckGo suggestions (sends keystrokes, off by default); bangs work already | D | Yes |
| Start page | Favourites / speed dial | Safari, Vivaldi, Opera | Optional pinned sites, stored on the phone | K | Yes |
| AI summary | Summarise page | Arc Search | Skip: needs an outside AI service | n/a | n/a |

Already turned down: volume and brightness swipes (AV, 28 Dec). Already chosen: bottom address (28 Dec study).

## The one decision first

Most of the useful extras (background audio, downloads that keep going, not losing pages when a message comes in) depend on whether the session survives leaving the app.

Reco: keep private by default, but let the session survive app switches behind a PIN lock and end it after a set time away or on X. Example: Samsung Internet Secret mode, DuckDuckGo app lock.

## Build order once decided (each its own item, pictures first)

1. Tabs: grid, new tab, swipe the bar (D)
2. Downloads sheet with several files, pause/resume (D, then B)
3. Page tools: reader, force dark, desktop site (D)
4. Element hiding on top of domain blocking (D)
5. Background audio and picture in picture (needs the lock decision)

## Sources

- [Safari iOS 26 layouts (MacRumors)](https://www.macrumors.com/guide/ios-26-safari-features/), [three tab bar designs (iDownloadBlog)](https://www.idownloadblog.com/2025/06/12/ios-26-safari-tab-bar-designs/)
- [Brave Android download manager complaints](https://community.brave.app/t/download-manager-issues-on-brave-android-downloads-stop-broken-notifications/647261), [What's new in Brave Android](https://brave.com/whats-new/android/)
- [Samsung Internet support](https://www.samsung.com/au/support/apps-services/use-samsung-internet/), [Samsung Internet features](https://www.samsung.com/my/apps/samsung-internet)
- [DuckDuckGo updates](https://duckduckgo.com/updates), [DuckDuckGo YouTube ad blocking (gHacks)](https://www.ghacks.net/2026/07/09/duckduckgo-browser-adds-built-in-youtube-ad-blocking-on-ios-mac-windows-and-android/)
