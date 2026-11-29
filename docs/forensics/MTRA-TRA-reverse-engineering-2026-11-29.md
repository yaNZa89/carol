# MTRA / TRA converter reverse-engineering checkpoint

Date: 2026-11-29
Repository: yaNZa89/carol
Branch: migration/asset-forensics
Evidence source: GitHub Actions run 46221529873, artifact mtra-vendor-sdk-forensics (artifact 15293683633).

## Confirmed vendor-tool inventory

- `M3DConverter5.1.exe`: PE32 Windows GUI executable (x86), 651,264 bytes.
- `PVMicro5.0E.exe` and `PVMicro5.0J.exe`: PE32 Windows GUI executables (x86), approximately 1.89 MB each.
- Converter imports standard Win32 GUI/OLE libraries; PVMicro additionally imports WINMM and SHLWAPI.
- PVMicro's embedded strings include `Mtra`, `mtra`, and `bone : %d`, confirming that it recognizes MTRA data and exposes bone-oriented processing. This alone does not prove it can export a neutral interchange format.

## Converter behavior established from strings and xrefs

- TRA-to-MTRA conversion is a distinct path: UI string `Converting TRA files to MTRA` references code near VA 0x4087f4 and dispatches into 0x408e31.
- The converter also has a separate BAC-to-MBAC path. Its messages explicitly require a BAC file and report missing bones or polygons. This is evidence that BAC supplies structural/model-side data needed for MBAC conversion; TRA alone is insufficient for that conversion.
- MTRA creation has a separate failure branch near VA 0x414e7f (`MTRA could not be created`).
- TRA parsing failures are emitted from several branches around 0x415c1a, 0x415e8a, and 0x416012. These are error-reporting/copy sites, not yet the root parser checks.
- Keyframe overflow is emitted in a loop around 0x418ec9-0x418f58 and a later loop around 0x41a124-0x41a1e6. The latter iterates a per-track/per-record value and compares an advancing pointer against the address of the error string. This strongly suggests a bounded keyframe/track parsing loop, but the exact record layout and threshold are not yet proven.

## Meaning for the Android port

MTRA is not the complete 3D character/monster asset. Current evidence points to MTRA being motion/animation data associated with a bone hierarchy. The geometry/polygon side is handled separately through BAC -> MBAC. Therefore:
1. Do not replace MTRA with a generic static mesh or discard it if animated hunters/monsters are required.
2. Treat the runtime asset set as at least a model/rig side (BAC/MBAC) plus motion side (TRA/MTRA), pending confirmation from actual game asset headers.
3. A compatible Android 4.4 runtime can implement a new MTRA reader, but the binary layout must be derived from sample TRA/MTRA files or further disassembly; this checkpoint does not claim that the format has been decoded.

## Next concrete reverse-engineering tasks

1. Obtain one real game TRA file and its matching BAC file (same character/monster and naming stem), plus any known-good MTRA/MBAC output from the vendor tools.
2. Compare headers, lengths, bone counts, track counts, frame counts, and per-keyframe records across at least two samples.
3. Disassemble the parser entry points called from the TRA error branches and the keyframe loop; trace the functions that read record counts and allocate track buffers.
4. Run PVMicro 5.0 against a known-good MTRA and record whether it displays bone names, frame count, and animation playback. Use that to validate the semantic interpretation before writing the Android parser.

## Evidence files

The workflow artifact contains `sdk-inventory.txt`, `sdk-imports.txt`, `sdk-strings.txt`, and `converter-xrefs.json`. The current artifact is small because it contains forensic reports, not the original vendor executables or game assets.
