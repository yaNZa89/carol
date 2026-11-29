# Native MTRA reader checkpoint

Updated: 2026-11-29

## Cross-asset segment / skeleton correlation

The preserved asset-inventory artifact contains 11 MTRA files and paired MBAC skeleton exports. In every family, the MTRA header's segment count equals the MBAC skeleton bone count:

| Animation resource | Version | MTRA segments | Paired skeleton | Bones |
|---|---:|---:|---|---:|
| `m_pc1.mtra` | 5 | 47 | `pc1_gard_00` | 47 |
| `m_aputo.mtra` | 5 | 32 | `f_aputo` | 32 |
| `m_mosu.mtra` | 4 | 26 | `f_mosu` | 26 |
| `m_rango.mtra` | 5 | 39 | `f_rango` | 39 |
| `m_ranpos.mtra` | 5 | 38 | `f_ranpos` | 38 |
| `m_reusu.mtra` | 5 | 84 | `f_reusu` | 84 |
| `m_nikuyaki.mtra` | 5 | 5 | `f_nikuyaki` | 5 |
| `m_pikkeru.mtra` | 5 | 4 | `f_pikkeru` | 4 |
| `m_mushi.mtra` | 5 | 4 | `f_mushi` | 4 |
| `m_tsuri.mtra` | 5 | 4 | `f_tsuri` | 4 |
| `m_hue.mtra` | 5 | 4 | `f_hue` | 4 |

This is now strong cross-asset evidence that an action stores one segment slot per skeleton bone. It does not, by count alone, prove that segment index N is always bone index N; the ordering/binding check remains a separate task.

## Type 3 payload

The verified v5 writer layout is:

| Field | Encoding | Size |
|---|---|---:|
| Segment tag | literal `0x03` | 1 byte |
| Base vector | 3 signed little-endian int16 values, 12.12 fixed point | 6 bytes |
| Keyframe count | unsigned little-endian uint16 | 2 bytes |
| Keyframes | unsigned uint16 frame index + 3 signed int16 values | 8 bytes each |
| Angle | signed little-endian int16, 1/4096-turn units | 2 bytes |

Total size: `11 + 8 * keyframe_count` bytes.

The converter trace shows the three-component vector is normalized and the separate angle is converted from degrees/radians into 4096 steps per turn. This is consistent with an axis-angle-like rotation channel, but the exact Mascot Capsule semantic names and runtime application convention are not yet proven. The Java API therefore retains neutral field names and does not apply Type 3 values to a bone yet.

## Native Android implementation

Added `native-android/app/src/main/java/com/yanza/monsterhunter/MtraFile.java`.

- Reads MTRA v5 from an `InputStream` or byte array.
- Validates the `MT` signature, header counts, every action and segment, auxiliary records, 20-byte trailer, and exact end-of-file consumption.
- Reads segment types 0–6; Type 3 values are exposed as signed base values, keyframe tuples, and signed angle.
- Preserves each segment's array index without prematurely treating it as a confirmed bone ID.
- Rejects unsupported versions and unknown segment tags explicitly; it does not silently skip bytes.

## Validation performed

The Java reader was compiled with Java 8 source/target compatibility and run against the 10 preserved MTRA v5 binaries:

- 10 files parsed.
- 110 actions.
- 5,859 action-segment instances.
- 104 Type 3 segments.
- 564 Type 3 keyframes.
- Every file reached the exact 20-byte trailer and ended with zero trailing bytes.

The single MTRA v4 file (`m_mosu.mtra`) is intentionally rejected by this v5 reader. Its header still declares 26 segments, matching the paired 26-bone skeleton, but its version-specific payload has not been decoded.

## Remaining work

1. Prove segment-index-to-bone-index ordering from the converter's action writer and paired model data.
2. Decode interpolation/time behavior and validate the axis-angle application convention.
3. Add a runtime pose evaluator and CPU-side skeleton deformation, then render an animated player/monster model.
4. Add the extracted player OBJ/texture/skeleton/MTRA resources to the Android asset pipeline; the current repository tree does not yet contain the renderer's expected `player.obj` and `gard_00.png` assets.
5. Build the API 19 APK and validate it on a physical Android 4.4 target. No playable game or device-tested APK is claimed at this checkpoint.
