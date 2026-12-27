# Jio VoLTE on a converted Xperia 1

27 December 2026 · One 64 GB SoftBank 802SO in India · Android 11 · Locked bootloader

**A Jio call connected over LTE after two changes.** Sony reported the global VoLTE modem profile and Android had a VoLTE availability override. We then saved the override and restarted once. Voice and SMS registered automatically, and the owner sent and received plain SMS.

The phone ran Sony J8110 UK build `55.2.A.4.332`. Its original hardware was an 802SO. The earlier [display measurements](findings.md) used the UK customization. The successful call used a different OEM image on the same Android 11 base.

## What changed

| Configuration | What we observed |
| --- | --- |
| Android 10, 802SO build `55.1.B.0.565`, global OEM `1320-4243 R1C` | Earlier baseline. Calls and SMS worked in both directions. Sony reported `default_global_vl`. |
| Android 11, UK OEM `1319-2847 R4C` | LTE data connected on `jionet`. The Enhanced 4G user setting and provisioning flag were on. Platform VoLTE was off, IMS was unregistered and a call failed. Sony showed the modem profile as unknown. |
| UK OEM with temporary `carrier_volte_available_bool=true` | Platform VoLTE turned on. IMS voice and SMS stayed unavailable even after a radio reconnect. We removed the override. |
| Android 11 with the earlier global OEM | Sony reported `default_global_vl`. The selected carrier XML contained the true flag, but the phone service still returned false after a configuration refresh. IMS remained unregistered. |
| Global OEM plus the same temporary flag | IMS registered. With Wi-Fi off, the IMS call state reached active and the owner confirmed the call worked. |
| Global OEM plus the saved flag, after one restart | The persistent flag was present and the temporary override was gone. IMS voice and SMS returned without the USB helper. Android validated LTE data. Plain SMS worked in both directions. |

Only the active OEM partition changed during the Android 11 carrier experiment. The phone stayed on slot A with green Verified Boot. All 23 mounted OEM files matched the earlier working snapshot. We left the modem firmware, APNs and network selection alone. The OEM change also replaced system overlays and changed the installed package list, so this test cannot isolate the modem profile as the sole cause.

## How to interpret the result

LTE data can work while calls fail. IMS is the service the phone registered with for voice and SMS. We checked Android's effective VoLTE setting, IMS registration and voice and SMS capabilities separately, then verified real use. The state of the IMS access point alone was inconsistent across working configurations.

The flag came from Android 11's [carrier configuration test API](https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/android-11.0.0_r1/telephony/java/android/telephony/CarrierConfigManager.java#L4061-L4098), using the authorized USB shell. The app has no carrier configuration control. One reboot passed. We have yet to test incoming and outgoing calls separately after reboot, SIM swaps, updates or long-term reliability.

**No speed improvement was measured in this experiment.** We saw LTE Bands 3 and 40, sometimes with weak signal. Android's connectivity check can pass even when individual requests time out. To compare reception, repeat the same transfer in two places with Wi-Fi off, alternate the order and record the band when available. Compare several runs before drawing conclusions.

## Help reproduce the observations

Please share the original model, current Android build, OEM customization, modem profile if known, IMS voice and SMS status, and which real calls or plain SMS worked before and after a restart. Reports from existing setups are welcome. Leave out numbers, subscriber and device identifiers, cell IDs, locations, screenshots and raw logs.

Firmware changes can prevent booting, interrupt service or require a wipe to recover. We have no verified rollback on this combination. Do not rely on this single report to choose firmware. No firmware images, signing material or flashing tools are distributed here.
