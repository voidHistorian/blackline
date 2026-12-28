# Choose your tools

These instructions cover the 1.8 series development builds. The [display setup](setup.md) is optional. The display permission cannot turn on the screenshot watcher or the camera shortcut through this app's interface.

## Installation and updates

Use the same signed Blackline APK on Android 11 or later. If Play Protect blocks installation, stop and keep protection enabled. See the [S23 Ultra report](devices/samsung-galaxy-s23.md). The original AV Xperia and Blackline builds share one package. Blackline Preview used a separate package and signing key. Install Blackline alongside Preview, check the new app and keep any needed files before deciding whether to remove Preview. Private session data and Preview settings do not migrate.

**Settings → Device support** lists general tools and device restrictions. **XPERIA ONLY** marks specific Sony integrations. The display tile and Shutter Light require the tested J8110 build. Shot Drop is limited by Android version. Other phones show their reported display modes and a route to system settings. Using these tools requires no Xperia display grant.

**Settings → App updates → Check for updates** contacts GitHub on demand. A separate tap downloads a newer package. Blackline checks the release checksum, version, package name and signing certificate. Android can require [install access](https://developer.android.com/reference/android/content/pm/PackageManager#canRequestPackageInstalls()) for Blackline. Enable it only if you want to install the verified update, return to Blackline, tap Install update and confirm in Android. You can revoke that access afterward. No other tool needs it. No polling or silent installs.

## Dashboard and Audio

Tap **Battery** or **Free space** on the light overview to open Dashboard. All meters show the remaining amount. Tap a recognized Xperia display profile for the scale comparison and switching instructions. The display tile still controls the actual profile. Project links are under the top-right settings button. The browser button stays above the navigation area.

Open **Device dashboard** from Settings for the same snapshot. Refresh or return to update it. Android grants network-state access automatically. Dashboard reads Android's status locally. LTE signal can be stale. Tap a camera shortcut to open an installed camera app.

Open **Audio** to inspect device capabilities. The listener stops when you leave the page. These two pages need no media, overlay or Accessibility grant.

## Private browser

Open **Private browser** for one temporary session. Enter an HTTPS address or a domain. Submitting search terms sends them to DuckDuckGo. The start page is local. There is no regular mode, bookmark store, history list or automatic download.

**Private tabs.** A tapped HTTPS link that requests a new window can open a child tab. Up to four pages can be stacked, including the first. Back walks this tab’s history and then closes it. Tap the number with × beside the address to return to the previous tab immediately. Tabs share the same disposable site data. Windows without a user gesture are refused. External app links and insecure destinations remain disabled.

**Optional keyboard.** Choose **In-app keyboard** on the welcome screen or under the shield. It starts off each session. With it enabled, Address and Find use Blackline's own English keys, digits and symbols. The app does not open a system keyboard connection for those fields or offer clipboard and suggestion tools. Website input fields still use your usual keyboard. Turn the option off for other languages, dictation or normal keyboard editing. Submitted text still reaches the destination.

**End the session** with the X to the right of the shield, Back at the first page, or by leaving the browser. Android stopping the activity ends the session, including when you switch apps. Back closes an open media or find panel first, then navigates through the session. Save anything you want to keep before leaving. Changing apps during a transfer can interrupt it.

**Shield** opens the session's blocked request count, **Find on page** and **Text size**. Tap **Ad and tracker blocking** on the start page or choose **Blocking level** from the shield to change how aggressively Blackline filters page requests. The selection persists across sessions. Changing it reloads the current page unless blocking is paused there.

| Level | Local [HaGeZi list](https://github.com/hagezi/dns-blocklists) | When to use it |
| --- | --- | --- |
| Balanced | Multi Normal | Try this if playback or sign-in breaks. |
| **Strict (default)** | Multi Pro | Everyday ad and tracker filtering. |
| Maximum | Multi Ultimate | Most aggressive filtering. Some pages may stop working. |

If a player or login breaks, pause blocking for the current hostname from this menu. That reloads the page. Resume it from the same menu or close the session to clear all exceptions.

The selected list matches domains and their subdomains locally. No remote filter lookups or automatic list updates run. The counter covers blocked page resources, including repeated requests. Direct page navigation and explicit file transfers are exempt. [WebView interception](https://developer.android.com/reference/android/webkit/WebViewClient#shouldInterceptRequest(android.webkit.WebView,%20android.webkit.WebResourceRequest)) misses some redirects and resource types. Ads embedded in a stream or served by the same host as the content may remain visible.

**Downloads.** Hold a direct file link, use a website's download button, or tap the down arrow for the current address. Check the host and filename before choosing.

- **Temporary** holds one file of up to 32 MiB in memory. Starting another temporary download replaces it. The folder button offers preview for supported image, audio and video types, **Save a copy** and **Discard**. Other types can be saved or discarded.
- **Save to Downloads** streams a persistent copy into shared storage without a fixed app size limit. Available space, the filesystem and the server still matter. For long transfers, select **Keep screen on during this transfer** if you want to prevent automatic sleep. This can use more battery and keeps the page visible. Leave the browser open until saving finishes. Tap the progress message to cancel. That copy is outside the session and remains visible after you close it. Delete it separately if needed.
- The browser uses one normal connection. It makes a direct HTTPS request and can include session cookies for the same origin only. Redirects, blob URLs, protected streams and downloads requiring a form submission may fail. Dual download is separate so the browser does not automatically share private links across networks.

**Media.** Start playback on the page and tap the bottom play icon. Use the timeline, ten-second skips, pause, mute, 0.5× to 3× playback speed, loop and fit or fill. The CC button cycles through available subtitle or caption tracks and off. Swipe the bottom row for **Site controls**, then use the player's fullscreen button where available. Tap the play icon again to hide the panel.

**Cinema.** Use a website player’s fullscreen button or preview a temporary video. Tap the picture for the top toolbar. Pinch out or tap **Fill** to crop the picture without stretching. Pinch in or tap **Fit** to see the entire frame again. Some site controls and burned-in subtitles can fall outside the crop. When the site hides the video dimensions, Fill estimates a 16∶9 source. Try **Rotate** for vertical videos.

- **Max** requests maximum brightness for this window. Tap it again to restore brightness. Leaving fullscreen or losing focus restores the earlier override. Android and thermal limits still apply. HDR depends on the source, decoder, player and screen. Max does not convert SDR or change Sony display settings.
- Double-tap the left or right side to seek ten seconds when the video supports it. Tap the speed to cycle. CC appears when a web player exposes caption tracks. Embedded players may require their own controls.
- **Lock** blocks picture touches. Tap to reveal **Unlock**. Android Back still exits fullscreen. There are no volume or brightness swipes. Use the phone's volume buttons.

Blackline prioritizes playing audio or video on the top page. Live streams may have no seekable duration. Embedded or protected players may require their own controls. The site and system player determine resolution, formats and bitrate. Playback ends when the session closes.

### Privacy limits

The browser saves your blocking level as a preference. Its own code keeps no browsing log, search log, list of blocked domains or analytics feed. The blocked request count, site exceptions, find text and page zoom last only for the session. WebView maintains page history for Back while open. Sites receive requests and DuckDuckGo receives searches you submit. Android and WebView may generate their own diagnostics. Files you explicitly save to Downloads remain outside the session.

Each launch uses a dedicated process with a [fresh WebView data directory](https://developer.android.com/reference/android/webkit/WebView#setDataDirectorySuffix(java.lang.String)). Blackline blocks third-party cookies, cleartext browsing, local file and content access, site permission prompts, uploads and external app launches. JavaScript, first-party cookies and site storage work during the session. No JavaScript bridge is exposed. The window requests [Android screenshot protection](https://developer.android.com/security/fraud-prevention/activities#flag_secure). This is a mitigation with limitations, especially on Android 11.

WebView may write temporary site data to private app storage. Closing the session clears WebView data and removes the session profile. Abrupt termination may leave files until another launch. This does not guarantee forensic erasure. The process shares Blackline's Android app identity. Sites, network operators, the keyboard, clipboard and enabled accessibility services can still observe some activity. Keep WebView updated. The browser provides neither a VPN nor an encrypted vault.

## Network check

Open **Network check** for the active connection and, on mobile data, the last available [LTE signal readings](https://developer.android.com/reference/android/telephony/CellSignalStrengthLte). RSRP measures signal power in dBm. RSRQ measures signal quality in dB. Less negative values generally indicate better reception. Congestion and interference can affect speed even with strong reception.

**Test speed** starts one HTTPS request to [Cloudflare's download endpoint](https://github.com/cloudflare/speedtest). Each tap can use 2 MB plus connection overhead. Cloudflare sees the connection's IP address. Blackline does not attach phone identifiers, signal readings or results. Android automatically grants Internet access to the package. The test only runs when requested. Tap Cancel or leave the page to stop it.

The app divides 16 megabits by the time to fetch 2,000,000 bytes, including connection setup. Small transfers can underestimate sustained throughput. An incomplete transfer does not produce a speed. Results stay in memory on this screen. Closing it clears the comparison.

For a placement check, leave Wi-Fi off and pause other downloads. Test at your desk and near a window, then reverse the order. Four full tests use 8 MB plus overhead. Prefer a spot that repeatedly performs better. The app leaves APNs, network selection and VoLTE alone.

## Dual download

1. Connect to Wi-Fi. For dual mode, leave mobile data on too. A validated default Wi-Fi network is required. A VPN as the default connection or a roaming mobile network prevents dual mode.
2. Open **Dual download**. Paste a public direct HTTPS file URL, or tap **Use 10 MiB sample** to fill in the OVHcloud test URL. Selecting the sample alone sends no request.
3. Tap **Wi-Fi only** for a baseline, then **Download with both**. Keep the screen open. Tap **Cancel** or leave the page to stop. The result shows each connection's contribution and the combined rate while transferring file ranges. The timer excludes the initial link check, saving and hashing.
4. Regular files appear in Downloads after all parts arrive. The sample is discarded and its SHA-256 appears on screen so you can compare runs. Repeat the comparison in reverse order before choosing a mode. A slow mobile path can make a transfer take longer.

The file host receives the link and sees both IP addresses in dual mode. Use links that can be shared publicly. Avoid sign-in URLs or private tokens. The app requests at most half the file over mobile, up to 32 MiB for a regular file or 2 MiB for the sample. Network overhead and retries can add to the data billed. Wi-Fi may also be metered.

Blackline requests mobile connectivity only during the dual transfer using Android's [network request API](https://developer.android.com/reference/android/net/ConnectivityManager#requestNetwork(android.net.NetworkRequest,%20android.net.ConnectivityManager.NetworkCallback)) and the normal CHANGE_NETWORK_STATE permission. It directs individual HTTPS requests to [specific networks](https://developer.android.com/reference/android/net/Network#openConnection(java.net.URL)). Downloads in other apps keep their usual routes. No new storage permission is required.

Supported links use HTTPS on the standard port, no redirects, precise byte ranges, a consistent [strong ETag](https://www.rfc-editor.org/rfc/rfc9110.html#section-15.3.7.3) and a known file length. There is no fixed file size cap. Allow space for the temporary ranges and the finished copy, roughly twice the file size plus 8 MiB. Blackline checks each partial response before assembling the file. The server's version tag guards against mixing revisions. It cannot establish that a file is safe to open.

## Shutter Light

1. On the tested UK J8110, open **Shortcuts → Shutter Light → Open Accessibility**. If the standalone Shutter Light service is running, turn that service off first.
2. In Android Settings, choose **Blackline · Shutter Light** and enable the service. Android displays an Accessibility warning. Decline it if you do not want hardware key events delivered to this service.
3. With Camera closed, press the camera button fully twice, quickly. Repeat to turn the light off. The service ignores other keys, passes every event through and stores no keystrokes. It does not request screen contents or gesture injection. The flashlight could switch on in a pocket.
4. Disable **Blackline · Shutter Light** in Accessibility to stop it. If the light is on, use the flashlight tile to turn it off.

## Shot Drop

1. On Android 11 or 12, turn off thumbnail display in standalone Shot Drop if installed. Blackline can open that app but cannot see its private switch.
2. Open **Shortcuts → Shot Drop** and tap **Allow media access**. Android's read permission covers more than screenshots. The watcher queries recent images in screenshot folders. Denying access leaves the other tools available.
3. Tap **Manage overlay access**, select **Blackline** and allow display over other apps. Return and enable **Show screenshot thumbnails**. Both permissions can be granted while the switch remains off.
4. Take a screenshot. Hold the thumbnail to drag it into an open destination, tap to share or swipe left to dismiss. After six seconds the image tucks into an edge tab. The overlay closes on screen-off. A drop or share gives the recipient read access to that image. Dismissal leaves the original saved.
5. Turn the feature off to cancel its jobs and disable its startup receiver. Remove media access and overlay access separately using the two settings links. When Blackline detects a missing grant, it stops the watcher. After restoring access, check the switch again.

Android grants startup permission at installation. Only an enabled Shot Drop uses it. An image-change job and a twice-daily repair job keep the watch active. Battery optimization exemption is optional and affects the whole app. No exemption is applied automatically. The development build does not request Android 13+ photo permissions.

## Moving from separate apps

Blackline cannot import other apps' grants. Keep the standalone apps installed until the integrated features work for you. Disable each standalone shortcut before enabling its replacement. To go back, disable the integrated feature, remove any access you no longer want, then re-enable the standalone app. Dashboard needs no migration.

Android enforces access at the app level. These switches control code paths in one package. They do not isolate the tools from each other at the operating system level. Review the build and only grant access you trust the entire app to hold.
