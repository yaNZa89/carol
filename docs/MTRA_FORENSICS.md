# MTRA v5 forensic findings

Updated: 2026-11-29

## Evidence source

- Repository branch: `migration/asset-forensics`
- Asset inventory workflow run: [46220022220](https://github.com/yaNZa89/carol/actions/runs/46220022220)
- Artifact: `monster-hunter-i-asset-inventory` (contains extracted binary resources, mesh/skeleton exports, and `mtra-analysis.json`)
- Player animation resource: `syokibugu__23439__m_pc1.mtra`, 42,019 bytes, signature `MT 05 00`, 43 actions, 47 segments per action.
- Player mesh: `syokibugu__00003__pc1_gard_00.mbac`, 589 vertices and 47 bone records.

## Verified player skeleton structure

The exported 47-node hierarchy was checked independently against its own parent and vertex-range data:

- Exactly one root (bone 0).
- All parent indices are in range; no self-parent links.
- Parent traversal finds no cycles.
- 41 bones have non-empty vertex ranges.
- Non-empty ranges cover vertices 0 through 589 contiguously, with no gaps or overlaps.
- The exported mesh inventory reports 589 vertices and 47 bones, matching the skeleton export.

This validates the exported hierarchy's internal structure and vertex partition. It does **not** yet prove that MTRA segment indices map one-to-one to these bone indices.

## MTRA inventory results

The inventory artifact contains 11 MTRA resources:

| Resource | Format/result | Evidence |
|---|---|---|
| `m_pc1.mtra` | v5, partial | First unsupported segment type 3 at action 0, segment 31, offset 0x2f5 |
| `m_aputo.mtra` | v5, partial | Type 3 at action 2, segment 4, offset 0xec0 |
| `m_rango.mtra` | v5, partial | Type 3 at action 1, segment 26, offset 0x4ef |
| `m_ranpos.mtra` | v5, partial | Type 3 at action 0, segment 22, offset 0x1e4 |
| `m_reusu.mtra` | v5, partial | Type 3 at action 0, segment 2, offset 0x6a |
| `m_mosu.mtra` | v4 | Explicitly unsupported by the v5 parser |
| Five small effects/actions | v5, fully parsed | Types 0, 1, 4 and 6 appear in these resources |

The player resource begins with a segment-type-3 record at byte offset `0x2f5`. Its first bytes are:

```
03 00 00 00 00 00 00 08 00 00 00
8c ff fe 0c 54 09 01 00 8c ff 69 06
a7 0e 02 00 9e ff dd 01 e3 0f ...
```

Type 3 recurs in multiple unrelated v5 animation resources. The current parser intentionally stops at the first type-3 record because its framing/length has not been established. Continuing by guessing a record length would desynchronize every following segment and invalidate action boundaries.

## Interpretation boundary

- Segment count 47 matching the player skeleton's 47 bones is a useful structural lead, not proof of semantic correspondence.
- The type-3 payload's record framing, field meanings, interpolation rules, and time units remain unknown.
- Types 4 and 6 are structurally consumed in the small parsed resources, but their fields remain generically named; parsing their byte counts is not semantic decoding.
- The v4 resource requires a separate version-specific investigation.
- No keyframes have been applied to the player skeleton, and no animated playback is implemented.

## Next safe engineering step

Obtain an authoritative MTRA/TRA layout reference or derive the type-3 framing from independent, complete samples with repeatable boundary checks. Then add a parser that verifies every action boundary, auxiliary table, trailer, and full-file consumption before assigning semantics or binding tracks to bones. Keep unknown payloads as diagnostics until that proof exists.


## Newly found upstream research and a concrete recovery route

The initial type-3 blocker is confirmed to be a gap in the public reverse-engineering toolchain, not an isolated bug in this project:

- The upstream [j2me-preservation/MascotCapsule](https://github.com/j2me-preservation/MascotCapsule) repository contains `tools/mtratool.py`. Its MTRA v5 reader supports segment types 0, 1, 2, 4, 5 and 6, and explicitly leaves type 3 unimplemented. The current Carol parser follows the same known record framing.
- The upstream repository also preserves HI Corporation's SDK material, including `Docs_Resources_SDK/m3dconverter_v5_1.zip`, `Docs_Resources_SDK/pvmicro_v5_0.zip`, and the TRA4 data-format documentation. The TRA4 specification is for the authoring/interchange format; it is useful for understanding animation channels but is not, by itself, a byte-layout specification for this compiled MTRA v5 type-3 record.
- The upstream format research article states that MTRA records are per-bone segments and correspond conceptually to source TRA animation data, while also documenting that decoding required reverse-engineering the vendor converter. This matches the evidence here and cautions against treating a TRA4 source record as if it were directly identical to an MTRA record.

### Recommended recovery plan

1. Inspect the preserved HI Corporation M3DConverter 5.1 and PVMicro 5.0 packages in an isolated, non-emulator analysis job. Record package contents, executable architecture, imports/strings, and whether PVMicro can load the Monster Hunter player MTRA alongside the MBAC.
2. If the vendor viewer can play the actions, use it as an independent oracle: capture action/frame counts and compare selected poses against the 47-bone hierarchy. This validates semantics without pretending the public parser already understands type 3.
3. Reverse the type-3 record from the converter's own reader/writer path, or from paired source TRA and compiled MTRA samples produced by the official converter. Require exact action-boundary and trailer validation before accepting any inferred record length.
4. Only then implement type 3 in `tools/inspect_mtra.py`, add fixtures from every affected resource, and bind tracks to the mesh skeleton. Keep unknown type-3 bytes opaque until this validation passes.

### Important distinction

The official SDK archives are preserved by the upstream public research repository, not by Carol. Carol remains the only active Monster Hunter project repository. The next task is to use those references as forensic inputs and commit only original analysis notes, scripts, and verified findings here; do not import unrelated projects or claim the proprietary SDK is already running.


## Vendor converter static inspection (CI result)

The first vendor-SDK inventory completed successfully in GitHub Actions:

- Run: [46221427847](https://github.com/yaNZa89/carol/actions/runs/46221427847)
- Artifact: `mtra-vendor-sdk-forensics`
- `M3DConverter5.1.exe`: PE32 x86 GUI executable, 651,264 bytes.
- `PVMicro5.0E.exe` and `PVMicro5.0J.exe`: PE32 x86 GUI executables.
- Converter archive SHA-256: `4a52b5ea5cb4c4b06e037c4ca56921bc507ad53300c8dfc933f1486fe31e64c7`.
- Viewer archive SHA-256: `05b2b173b1995437af923f06ae04b58e17d4a720ae5222dd97b46fce654e1358`.

The converter contains diagnostic strings that give us concrete reverse-engineering anchors: `segment format %d: %dbytes %dsegments`, `Keyframe overflow`, `tra read error`, `MTRA could not be created`, and `Converting TRA files to MTRA`. The viewer contains `Mtra`, `bone : %d`, and `Index error` / `Begin error` / `End error` diagnostics. The converter imports standard Win32 GUI/runtime libraries; no separate Mascot DLL was listed in its import table.

These strings are evidence that the vendor converter has explicit segment-format and keyframe processing paths. They are not yet proof of type-3 field meanings. The follow-up workflow now performs static x86 code-reference analysis around these strings (without executing the archived binaries); its report must be reviewed before any parser change is accepted.
