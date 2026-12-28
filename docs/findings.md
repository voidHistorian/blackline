# Xperia 1 field notes

These observations come from one 64 GB SoftBank 802SO. The main display tests used Sony UK J8110 Android 11, `55.2.A.4.332`, customization `1319-2847 R4C`, with a locked bootloader. Report the original model and the current firmware separately when comparing devices.

## Where the pixels went

The app buffer, Android's mode number and the last hardware scaling step answer different questions. In portrait, the display hardware divides the image into left and right halves. Checking the source and destination rectangles of each video or UI layer showed where scaling occurred.

| Test | Observation |
| --- | --- |
| Window requests 4K for static RGB stripes | Android selected mode 2 and the app drew 3840 × 1644. The mixer stayed at 2560 × 1096. |
| Fullscreen 3840 × 1644 HEVC, default Android mode | The video paths each mapped 822 × 3840 to 822 × 3840. No enlargement at that step. |
| Same chart encoded at 2560 × 1096 | The mixer still reached 4K. Each path enlarged 548 × 2560 to 822 × 3840. |
| System size and density paired at 1644 × 3840 and 630 dpi | The Home and Settings layers each used two full-size halves. Android still reported mode 1. |
| Return to Sony Auto | Size and density overrides cleared. The Home mixer returned to 1096 × 2560. |

The initial static stripe comparison looked the same to the observer. No optical resolution, subpixel sharpness or colour accuracy measurement was made. The hardware readings establish what the compositor sent downstream. Individual apps can still supply smaller buffers.

## HDR and motion

Selecting Creator mode switched Cool white balance to Medium and disabled video image enhancement. With a silent 30 fps HDR10 HEVC clip, the Qualcomm hardware decoder and compositor reported BT.2020 PQ with HDR metadata and the Sony HDR profile. SDR returned to Creator. This says nothing about streaming entitlements or measured peak brightness.

With two silent 60 fps synthetic clips, presentation timestamps gave a median of 16.570 ms at 3840 × 1644 and 16.574 ms at 2560 × 1096. Each sample contained 126 intervals. Neither had a gap above 25 ms in that run. An earlier run had one longer interval per sample. These are short samples, with no sustained thermal or gaming test. The two advertised display modes were both 60 Hz.

## Why the screen briefly rotates

On the original 1.1 tile, changing the logical height left Sony's Home gesture starting at the old height. The tile now opens a short-lived activity that changes orientation and requests the matching display mode. Three consecutive taps from Settings reached 4K, Auto and 4K. Injected bottom-edge swipes reached Home and Recents after each tap. Edge Back also worked in 4K. Physical input, reboot persistence and other launchers need independent tests.

A separate five-run comparison on Xperia Home found that reducing animation scales to 0.5× shortened the median Display transition from about 597 to 299 ms. Settings launch waits were 101 and 106 ms respectively. Faster motion alone gave no clear launch-speed gain. Blackline leaves animations untouched.

## Signed 1.2.0 retest

Upgrading in place from 1.1 kept the secure settings grant and a single first-position tile. Starting in Sony Auto, three taps reached 4K, Auto and 4K. The overview, Android display metrics and hardware mixer agreed each time. Injected Home, Recents and Back gestures worked after each change. The 4K profile survived sleep and wake. A restart and a controlled battery comparison remain untested.

## Audio outputs

A separate permission-free test build used [AudioManager.getDevices](https://developer.android.com/reference/android/media/AudioManager#getDevices(int)) and [AudioDeviceInfo](https://developer.android.com/reference/android/media/AudioDeviceInfo) on the same handset. The built-in speaker reported 48 kHz with 16-bit PCM and float PCM. The earpiece reported 48 kHz with 16-bit PCM. These are Android output capabilities. We did not play audio or measure the physical output. The Sony audio, Dolby Atmos and Android sound shortcuts opened their respective settings.

The installed Bluetooth audio policy listed SBC, AAC, aptX, aptX HD and LDAC. Bluetooth was off. No accessory or negotiated codec was tested. Android 11 keeps [the A2DP codec status method](https://android.googlesource.com/platform/frameworks/base/+/android-11.0.0_r1/core/java/android/bluetooth/BluetoothA2dp.java) outside the public SDK. Blackline avoids hidden interfaces and device names.

## Camera discovery

The Android camera service counted three devices visible to the older Camera API. A temporary app without camera permission called [CameraManager.getCameraIdList](https://developer.android.com/reference/android/hardware/camera2/CameraManager#getCameraIdList()) and found five Camera2 IDs. ID 0 groups the main (2) and telephoto (3) cameras. ID 4 is the ultrawide and ID 1 is the front camera. Only 0 and 2 advertised RAW capability. Only 0 returned a 2160p [CamcorderProfile](https://developer.android.com/reference/android/media/CamcorderProfile#hasProfile(int,int)). These IDs are specific to this test. No camera was opened and no image quality or video mode was tested.

## Firmware observations

- On this converted handset a J9110 EU installation booted but Wi-Fi failed to start and the cellular baseband was blank after a restart. Returning to UK J8110 brought back Wi-Fi and the baseband. No cause was isolated. This is a single compatibility report, not a conversion guide.
- [Jio VoLTE on Android 11](jio-volte.md) worked on this handset with the global OEM customization and a saved carrier setting. A call connected, IMS returned after a restart and plain SMS worked both ways.
- Firmware changes did not resolve the reported fingerprint failure or change Sony's bootloader eligibility result. The display switch needs neither a firmware change nor an unlocked bootloader.

## How to contribute measurements

Record device model, build, navigation style, app version and the starting profile. For read-only observations on your own device use `adb -s SERIAL shell wm size` and `adb -s SERIAL shell wm density`. Inspect `dumpsys display` and `dumpsys SurfaceFlinger` locally for the active mode, mixer dimensions and layer rectangles. Output formats differ. Transcribe only the numeric fields relevant to the test. Leave window names, account details, IDs and full dumps private.

For battery testing, repeat the same timed workload on each profile with equal measured brightness, signal, charging state, temperature and framing. Alternate order across runs. Record duration, uncertainty and energy or charge change. Pixel count alone cannot predict a battery percentage.

## Implementation references

- [Android 11 IWindowManager](https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/android-11.0.0_r1/core/java/android/view/IWindowManager.aidl) defines the private display calls. Transaction numbers were also checked against this Sony build. They are not portable across firmware.
- [Android 11 WindowManagerService](https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/android-11.0.0_r1/services/core/java/com/android/server/wm/WindowManagerService.java) handles permissions and overrides.
- [Sony Xperia 1 playback guidance](https://www.sony.com/electronics/support/mobile-phones-tablets-mobile-phones/xperia-1/articles/SX906801) describes the fit and crop trade-off.
- [Android HDR playback](https://developer.android.com/media/grow/hdr-playback) explains the video surface path.
