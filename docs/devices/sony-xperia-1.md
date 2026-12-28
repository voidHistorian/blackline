# Sony Xperia 1 · J8110

Physical test on a converted 802SO running Android 11, build `55.2.A.4.332`, owner profile. Bootloader locked. Findings apply to this configuration.

| Area | Evidence | Limits |
| --- | --- | --- |
| Display | The 1.8.0-dev update retained the 3840 × 1644 override at 630 dpi. Home reported 4K. | The tile is gated to this J8110 configuration. Use [setup and recovery](../setup.md) for Sony Auto. |
| Shortcuts | Both shortcuts reported On after upgrade. | Recheck the physical camera press and screenshot drag separately. |
| Playback | In a separate offline 1.7 test package, a silent HDR10 file played from memory with BT.2020 PQ signaling. Synthetic web video accepted two-finger Fit and Fill, double-tap seek and window brightness restoration. | Streaming HDR, protected players, perceptual brightness and caption cropping remain unverified. |
| Updates | The 1.8.0-dev release check recognized the older public 1.2.0 package and offered no downgrade. | A newer signed public release is needed for a complete live upgrade. |

Further reading includes the [display measurements](../findings.md), [Jio observations](../jio-volte.md) and [feature guide](../features.md). Keep radio and display results specific to the tested configuration.
