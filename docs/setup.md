# Install, switch and recover

This guide covers the 4K display tile. Skip the ADB grant if you only want the [other tools in the development build](features.md).

## Check compatibility first

The tested configuration is a SoftBank 802SO already running UK J8110 firmware. The app checks Sony, model J8110, Android 11, build `55.2.A.4.332`, the owner profile and the initial 1096 × 2560 at 420 dpi. Those checks cannot identify every hardware or carrier difference. Other variants are unverified. Changing firmware is outside this guide.

1. Download the APK and checksum from the [same release](https://github.com/voidHistorian/blackline/releases/latest). Compare the SHA-256 digest using `sha256sum av-xperia-1.2.0.apk`, macOS `shasum -a 256 av-xperia-1.2.0.apk` or PowerShell `Get-FileHash .\av-xperia-1.2.0.apk`.
2. Use [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) on a trusted computer. Enable USB debugging and authorize only your own computer. Run `adb devices -l` locally. Replace `SERIAL` in every example with the intended wired Xperia's identifier. Keep it private.
3. Check these values and save your existing size and density privately. Stop if the phone differs, either override is already set or you cannot use ADB to recover.

```sh
adb -s SERIAL shell getprop ro.product.model
adb -s SERIAL shell getprop ro.build.display.id
adb -s SERIAL shell getprop ro.build.version.sdk
adb -s SERIAL shell am get-current-user
adb -s SERIAL shell wm size
adb -s SERIAL shell wm density
```

Expected in order — J8110, 55.2.A.4.332, 30, 0, physical size 1096x2560 and density 420. Existing 4K display users should select Sony Auto before upgrading.

## Install

```sh
adb -s SERIAL install -r --user 0 av-xperia-1.2.0.apk
```

Open **AV Xperia** on version 1.2.0 or **Blackline** on the 1.6.0 development build. The status screen works without the grant. Stop if it reports an unsupported device. The package name remains `dev.xperia.displayswitch` for compatibility with the original tile. If Android reports a signature mismatch, stop and check the source of both APKs.

**WRITE_SECURE_SETTINGS allows much more than display changes.** Review the [tile source](../app/src/main/java/dev/xperia/displayswitch/DisplayTile.java) and grant access only if you trust this build. The tile uses the window service for display size and density. The development build includes network status for Dashboard and Internet access for [Private browser](features.md#private-browser), [Network check](features.md#network-check) and [Dual download](features.md#dual-download). Dual download requests a cellular network during the transfer with CHANGE_NETWORK_STATE.

```sh
adb -s SERIAL shell pm grant --user 0 dev.xperia.displayswitch android.permission.WRITE_SECURE_SETTINGS
adb -s SERIAL shell cmd statusbar add-tile dev.xperia.displayswitch/.DisplayTile
```

Swipe down twice. If the tile is missing, use the pencil to add **4K display**. Save your work first. Android can recreate apps during a size change. Tap the tile and wait for the brief rotating screen to close. Check gestures, keyboard, layout and the return to Sony Auto while the cable is available. Disable USB debugging after setup if you no longer need it.

## Recovery and removal

Select **Sony Auto** before uninstalling or revoking access. Removing the tile alone leaves the current profile applied. **Tap to reset** means the two settings are mismatched. **Custom size** means AV Xperia will leave that combination alone.

If the display is unusable and you started with stock values, use the previously authorized computer. These commands clear size and density overrides.

```sh
adb -s SERIAL shell wm density reset
adb -s SERIAL shell wm size reset
adb -s SERIAL shell wm size
adb -s SERIAL shell wm density
```

Verify that only the physical values remain. If the gesture area is stale, rotate into a landscape app and return to portrait. Once back on the original profile, remove the tile and access if desired.

```sh
adb -s SERIAL shell cmd statusbar remove-tile dev.xperia.displayswitch/.DisplayTile
adb -s SERIAL shell pm revoke --user 0 dev.xperia.displayswitch android.permission.WRITE_SECURE_SETTINGS
adb -s SERIAL uninstall --user 0 dev.xperia.displayswitch
```
