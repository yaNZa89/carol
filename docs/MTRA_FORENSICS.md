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


## Converter reader code-window analysis (2026-11-29)

A follow-up static-disassembly pass captured the code around the converter's TRA reader, record loop, keyframe helpers, and primitive readers.

- Workflow: [46238716528](https://github.com/yaNZa89/carol/actions/runs/46238716528)
- Artifact: `mtra-vendor-sdk-forensics` (expanded `converter-xrefs.json`, including selected code windows).
- Executable identity remains the preserved M3DConverter 5.1 PE32 x86 binary; the executable was not run.

### Confirmed low-level reader primitives

The converter contains small cursor-based readers with repeatable byte behavior:

| Address | Observed operation | Safe interpretation |
|---|---|---|
| `0x426e00` | Reads two successive bytes and combines them as low/high byte | 16-bit little-endian unsigned value |
| `0x426e20` | Reads four successive bytes and combines them in little-endian order | 32-bit little-endian integer |
| `0x426e60` | Reads four bytes and loads the resulting 32-bit value onto the x87 floating-point stack | IEEE-754 float32 reader is strongly indicated |
| `0x426ea0` | Calls the float reader three times and stores three 32-bit values | Three-component float vector reader |
| `0x426ee0` | Adds a supplied count to the cursor pointer | Cursor advance helper |

These primitives establish endianness and several scalar/vector read widths in the converter. They do not by themselves identify the semantic fields of an MTRA type-3 record.

### Record-loop observations

The code window around `0x41a000` shows a repeated record-processing loop:

- The outer loop advances its record pointer by `0xac` bytes (172 bytes) per iteration.
- It reads multiple fixed-width values and several three-component float groups through the helpers above.
- A count returned by the 16-bit reader is passed into a helper that allocates an array of 8-byte entries initialized to the pair `(-1, 0)`.
- A subsequent loop reads 16-bit values and float32 values into an array of 8-byte entries.
- Additional channel-like groups are read as three-component float data.

This is strong evidence for the converter's internal parsed-record layout and typed input operations. It is **not yet proof** that the 172-byte object is byte-for-byte the compiled MTRA segment type 3; the function is part of the TRA-to-MTRA conversion path and its source-side object layout must not be conflated with the output record format.

### Keyframe diagnostic re-interpretation

The `Keyframe overflow` string xref lands inside a routine that checks a large dynamic stack allocation and follows a stack-probing/exception path when the requested size exceeds 0x1000. Therefore this string reference is not, on its own, evidence of the MTRA type-3 binary record boundary or a type-3-specific frame-count limit. Do not use it to infer a segment length.

### Next reverse-engineering step

Trace the caller/callee boundary between the TRA record parser and the MTRA writer, including the exact function that emits the `segment format %d: %dbytes %dsegments` diagnostic. Record:
1. which parsed source fields populate each 172-byte object offset;
2. how the converter groups or transforms those objects into MTRA output segments;
3. the writer's emitted type byte, payload length, element count, and per-keyframe encoding;
4. whether the type-3 segment is generated by a distinct branch or by a shared channel serializer.

Until the writer's output path or paired source/output fixtures establish the mapping, keep the Carol MTRA type-3 parser unchanged and retain unknown payloads as opaque diagnostics.


## Cross-asset scope check for segment type 3 (2026-11-29)

The original asset-inventory artifact was re-opened and its 11 MTRA analysis results were grouped by resource identity:

| Animation resource | Related asset family | v5 parser result |
|---|---|---|
| `m_pc1.mtra` | Player (`pc1_gard_00`) | Type 3 at action 0, segment 31 |
| `m_aputo.mtra` | Aputo monster family | Type 3 at action 2, segment 4 |
| `m_rango.mtra` | Rango monster family | Type 3 at action 1, segment 26 |
| `m_ranpos.mtra` | Ranpos monster family | Type 3 at action 0, segment 22 |
| `m_reusu.mtra` | Reusu monster family | Type 3 at action 0, segment 2 |
| `m_mosu.mtra` | Mosu monster family | MTRA version 4; not parsed by the v5 reader |
| `m_nikuyaki.mtra`, `m_pikkeru.mtra`, `m_mushi.mtra`, `m_tsuri.mtra`, `m_hue.mtra` | Small creature / NPC-like animation assets | Fully parsed as v5; no type 3 encountered |

This provides a more useful scope boundary:

- Type 3 is confirmed in the player animation and in four of the five larger monster animation resources that are version 5.
- The fifth larger monster resource (`m_mosu.mtra`) is version 4, so its segment-type distribution remains unknown; it must not be counted as a type-3 negative.
- Five smaller creature/NPC-like MTRA resources were fully consumed by the current v5 parser without encountering type 3. Their current segment types are among 1, 4 and 6.
- Therefore, type 3 is **not universal to every animated 3D asset** in the extracted sample. It is, however, shared across the player and multiple large-monster animation resources. It may represent a specialized animation channel used by those rigs, but its semantics are still unproven.

This classification is based on paired asset naming and the extracted asset inventory; it does not yet establish which exact bones or transforms type 3 drives. The parser remains unchanged. The next task is to inspect the newly expanded converter code windows around the conversion entry and failure/writer paths, then trace the source-TRA object fields into emitted MTRA segments.


## TRA reader / animation-record structure (2026-11-29, static converter trace)

The expanded converter report now exposes a stronger source-side trace:

- The conversion entry around `0x4087f4` passes the status text `Converting TRA files to MTRA` into the conversion/logging helper, then continues through the TRA processing path.
- The path around `0x415f77` constructs a parsed TRA-side object, calls `0x41f390`, then passes the resulting object to `0x419f20`.
- `0x419f20` validates a 32-bit marker `0x1234567B`, reads two 32-bit header values, and allocates an array of records using a `0xAC` (172-byte) stride. The record count controls the loop.
- For each record, the parser reads a length-prefixed name/string, four 3-float vectors (12 float32 values total), then ten channel/track blocks. The ten channel blocks are selected by walking the constant/data range `0x479D60` through `0x479D88` in 4-byte steps. Each block contains a count followed by repeated pairs of a 32-bit frame/index and a float32 value.
- The four vector triplets are stored at record offsets `+0x04`, `+0x10`, `+0x1C`, and `+0x28`; the track-pair arrays are attached to the record's track storage. The converter later calls `0x419720` for each record.
- `0x419720` passes several groups of track arrays to `0x4197C0`, then sends the final group to `0x419340`. The latter routines operate on keyframe-like pair arrays and floating-point values. Their precise semantic labels (translation/rotation/scale or other channels) are not proven yet.
- The output-side path selected around `0x40892C` calls `0x414CD0` or `0x414D30`; these routines serialize multiple fixed-size fields through the shared `0x41CE70` helper and finalize through `0x414F30` / `0x41CFB0`. This is a promising output-writer boundary, but we have not yet mapped its emitted byte stream to MTRA segment type numbers.

### What this does and does not establish

This confirms that the vendor converter's TRA input contains per-record vector data plus ten scalar keyframe channels, and that a later stage processes those channels before output serialization. It does **not** yet prove which of those ten channels becomes MTRA type 3, nor whether a channel maps to a bone transform, a visibility/attribute track, or another animation property.

The existing parser for MTRA type 3 remains unchanged. Next: trace the `0x414CD0 / 0x414D30` writer boundary and the helper `0x41CE70`, then compare emitted segment headers and payload lengths against known MTRA files. Do not implement type 3 until that mapping is demonstrated.


## Output buffer helper trace (2026-11-29)

The next disassembly artifact completed successfully (GitHub Actions run [46239553348](https://github.com/yaNZa89/carol/actions/runs/46239553348)) and exposed the shared helper at `0x41CE70`.

- `0x41CE70` is a bounded append/copy routine: it receives a buffer descriptor, a source pointer, a byte width, and a repeat/count value; it copies the requested bytes into the output buffer and grows the backing allocation when required. It sets an error state on allocation/size failure.
- Both `0x414CD0` and `0x414D30` call this helper repeatedly with field widths including 2, 4, and 16 bytes, then finalize through the surrounding conversion/output path.
- `0x414D90` is a common field-serialization routine selected with mode values 4 and 5 by those two callers. It walks a fixed collection of fields from the conversion object and appends them into the output buffer.
- The nearby string table contains `segment format %d: %dbytes %dsegments`, `polygon format`, `normal format`, and `vertex format` diagnostics, as well as `MTRA could not be created`. This places the serializer in the converter's structured binary-output area, but the exact relationship between each field and an MTRA segment type is not yet proven.

This narrows the next task: identify the object layout passed into `0x414CD0 / 0x414D30`, map each append call to its source field and count, then correlate the resulting output bytes with the headers and payload sizes in the known MTRA assets. The helper is now understood as a generic buffer writer; it is not itself the type-3 encoder.


## MB intermediate segment-format-3 builder (not yet linked to MTRA Type 3)

A whole-executable direct-call scan plus expanded windows identified a more relevant routine than the mode-4/5 serializers:

- `0x411E60` is a large buffer-building routine. Near its end (`0x41395C`), it formats the diagnostic string at `0x479B94`, which is the `segment format %d: %dbytes %dsegments` message. This ties the routine directly to segment-format output.
- At entry, it selects a segment format value in `EDI`:
  - value **3** when the four input dimension/count parameters meet the smallest-case checks (first and third values at most 1, and the second/fourth conditions satisfied);
  - value **4** for the next supported range;
  - value **5** for the larger supported range.
  The selected value is written into a 16-bit field at local output-header offset `+0x88` (relative to the function's stack frame).
- The routine later compares the selected format to 3 and conditionally omits a 4-byte header field for format 3. This is direct evidence that format 3 has a distinct output layout, not merely a label alias for format 4/5.
- It walks source records with a `0x40` stride, separates records based on flag bit `0x08` and a field equal to 3, accumulates per-track counts, and emits several arrays through the generic buffer append helper `0x41CE70`.
- Helper `0x413A20` examines signed 16-bit value ranges and selects one of four packed widths: 8-bit ([-128,127]), 10-bit ([-512,511]), 12-bit ([-2048,2047]), or 16-bit ([-32768,32767]). This is strong evidence that the segment writer contains compact quantization/bit-packing logic.
- The routines `0x414CD0` and `0x414D30` are wrappers for MTRA file versions 4 and 5, respectively; their mode argument is the MTRA file version, not a segment type.

### Current interpretation

`0x411E60` is a segment-format-3 builder for an MB-prefixed intermediate file. It is not established as the MTRA Type 3 encoder. The MB magic and file-stream wrapper show that this output is a separate file product or intermediate. Do not map its format selector to the MTRA segment tag without evidence from the MTRA writer.

The parser remains unchanged. Next: identify callers of `0x411E60`, map the generated header fields and packed arrays to the existing MTRA type-3 parser expectations, then build a fixture-level decoder test before changing runtime code.


## Segment encoder caller mapping and MTRA tag comparison (2026-11-29)

The whole-binary xref report found four direct callers of `0x411E60`:

| Call site | Immediate arguments pushed before call (right-to-left) |
|---|---|
| `0x41176A` | `1, 0, 1, 1` |
| `0x4117DA` | `2, 2, 2, 1` |
| `0x41184A` | `2, 2, 3, 1` |
| `0x4118BA` | `2, 2, 4, 1` |

The first caller's four scalar arguments cause the encoder's dimension checks to select format 3. The other three select format 4 or 5 according to the size/count checks. All four callers then pass the returned buffer through `0x41CDC0` and the same helper sequence (`0x441B84`, `0x441B07`, `0x441A1E`). This confirms the routine is one of several parallel MB intermediate-file format-building paths in the converter.

Important qualification from the expanded writer body:

- The returned intermediate buffer is prefixed by the two-byte constant `MB` (VA `0x479C68`) before its count/header fields are appended. Its callers open a path using `wb` (VA `0x479B30` contains the literal `wb`), pass the buffer to the file-stream writer, and close the stream. Thus this routine writes an MB file, not the final MTRA file.
- The function writes the selected 3/4/5 format value into an intermediate header and conditionally omits a 4-byte field when that value is 3.
- Therefore, `0x411E60` demonstrably builds an **MB-prefixed intermediate segment-format buffer**. It is not yet proven that the 3/4/5 selector is the final one-byte MTRA segment tag. The `0x41CDC0` handoff and helpers `0x441B84`, `0x441B07`, and `0x441A1E` were traced: they flush/write/close the file stream. They confirm MB-file output, not an MTRA segment conversion.

### Independent on-disk Type 3 evidence

The actual MTRA v5 asset files do contain one-byte segment tag `03`. Examples from the inventory:

- `m_pc1.mtra`: action 0, segment 31, file offset `0x2F5`; bytes begin `03 00 00 00 00 00 08 00 00 00 ...`.
- `m_reusu.mtra`: action 0, segment 2, file offset `0x6A`; bytes begin `03 00 00 00 00 00 02 00 00 00 ...`.
- `m_rango.mtra`: action 1, segment 26, file offset `0x4EF`; bytes begin `03 00 00 00 00 00 07 00 00 00 ...`.
- `m_ranpos.mtra`: action 0, segment 22, file offset `0x1E4`; bytes begin `03 00 00 00 00 00 06 00 00 00 ...`.
- `m_aputo.mtra`: action 2, segment 4, file offset `0xEC0`; bytes begin `03 00 00 00 00 00 04 00 00 00 ...`.

These on-disk records establish the presence and distribution of MTRA tag 3, but their payload layout is still unknown. The next correlation step is now the actual MTRA v5 writer and its per-action/per-segment record assembly. The MB output is kept separate until evidence links it to the MTRA payload.


## MTRA file-version writer identified (2026-11-29)

The `0x414CD0` and `0x414D30` wrappers call `0x414D90` with constants 4 and 5, then write the returned buffer to a file opened in `wb` mode. The data constant at VA `0x479C88` begins with `MT 00 00`, and `0x414D90` appends it followed by:

- the 16-bit version argument (4 or 5);
- a 16-bit field from object offset `+0x130`;
- a 16-bit field from object offset `+0x132`;
- 16 bytes from object offset `+0x134`;
- 4 bytes from object offset `+0x144`;
- subsequent variable-length data and helper-generated records.

These fields line up with the MTRA v5 parser's file header (`MT`, version, action count, segment count, 16-byte opaque field, 32-bit header word). This is strong evidence that `0x414D90` is the whole-file MTRA v4/v5 serializer, and that the argument values 4 and 5 are **file versions**, not segment types.

The v5 writer's segment payload assembly remains unresolved. The next target is to trace the object population and per-action/per-segment writer paths feeding `0x414D90`, especially the routines that append each segment's one-byte kind and its payload. Do not modify the runtime Type 3 parser yet.


## Exact MTRA segment Type 3 writer found (2026-11-29)

The per-action segment dispatch is now mapped, and it directly proves the converter's Type 3 tag:

- `0x413C60` receives a segment-record index, computes the record address from the action's segment-record array at object offset `+0x110`, reads the segment kind from record offset `+0x94`, increments that kind's counter at action offset `+0x134 + kind*2`, and dispatches through a seven-entry jump table for kinds 0–6.
- Jump-table entry **3** calls `0x4143B0`.
- `0x4143B0` starts by setting a local byte to **3** and appending exactly one byte through `0x415AD0`. This proves the converter emits the actual MTRA segment kind 3 here, not the similarly numbered MB intermediate format.
- `0x415AD0` appends a caller-supplied byte count from a source pointer into the action's output buffer at object offset `+0x148`, growing the buffer when required.

### Observed Type 3 payload structure

The Type 3 writer emits:

1. One-byte segment-kind marker `03`.
2. A group of 16-bit header fields. Three values are converted from floats at source-record offsets `+0x9C`, `+0xA4`, and `+0xAC`; another is copied from the 16-bit field at `+0xC8`. A further converted value is derived from the float at the pointed-to record at `+0xE4` via `0x414F00`. The exact grouping and semantic labels remain under investigation.
3. A count-controlled loop over records at source pointer offset `+0xCC`, with corresponding value arrays at `+0xD4` and `+0xDC`. Each iteration appends four 16-bit values: one source 16-bit field and three converted float values. Source records advance by `0x10` bytes.
4. A final 16-bit count/value after the loop.

The float conversion path uses `0x441D79` and `0x441E48`; their rounding/scaling must be decoded before implementing the reader. The helper at `0x414F00` also needs inspection.

**Confirmed:** the source record kind 3 is dispatched to `0x4143B0`, which appends the literal byte `03` to the MTRA action buffer. The earlier MB intermediate format-3 builder is unrelated to this MTRA segment-kind writer.

**Not yet confirmed:** semantic names, signedness/scaling, exact framing/byte grouping, and byte-for-byte agreement with representative player and monster payloads. Keep the runtime parser unchanged. Next inspect `0x441D79`, `0x441E48`, `0x414F00`, and the action finalizer `0x414C10`, then compare the generated structure with on-disk Type 3 payloads.


### Type 3 numeric quantization helpers (2026-11-29)

The constants referenced by the Type 3 writer and its angle helper were decoded from the converter's read-only data section:

| VA | Value | Use |
|---|---:|---|
| `0x46A240` | `4096.0f` | Primary fixed-point scale |
| `0x46A248` | `0.5f` | Half-unit bias before integer conversion |
| `0x46A250` | `0.5` (float64) | Half-unit bias in the angle helper |
| `0x46A258` | `1/(2π)` (float64) | Radian-to-turn conversion |

In `0x4143B0`, the three float fields at source offsets `+0x9C`, `+0xA4`, and `+0xAC` are each multiplied by `4096.0` and biased by `+0.5` before conversion. In `0x414F00`, the float at the referenced record's `+0xE4` path is converted using `value * 4096.0 * (1/(2π)) + 0.5`. This strongly indicates a 4096-unit fixed-point scale for the first three values and a 4096-step full-turn encoding for the angular value.

`0x441E48` temporarily sets the x87 rounding-control bits to round toward zero, executes `fistp qword`, restores the prior control word, and returns the resulting 64-bit integer in `EDX:EAX`. Combined with the explicit `+0.5` bias in the Type 3 caller, this implements round-to-nearest for ordinary non-negative inputs. Negative-value behavior should be checked against actual source samples before encoding a decoder. `0x441D79` is a preceding floating-point normalization/exception-handling helper; its full CRT/locale internals are not assigned semantic meaning yet.

This is a substantial format constraint: Type 3 is not storing raw float32 values. It stores quantized 16-bit integer values derived from scaled floats, and at least one value uses angle normalization in turns. The original source field semantics (e.g. translation/rotation component names) remain unproven.

Caution for sample analysis: searching raw files for `03 00 00 00 00 00` can find false positives inside payloads. The next `03` byte sequence is not a segment boundary unless the complete action/segment framing validates it. Do not infer Type 3 record lengths from byte-pattern scans alone.


## Type 3 record framing confirmed against the complete asset set (2026-11-29)

The writer analysis now resolves the Type 3 record framing. `0x4143B0` emits this exact byte layout:

| Field | Encoding | Size |
|---|---|---:|
| Segment kind | literal `0x03` | 1 byte |
| Three base values | signed little-endian int16, each produced from its source float using `value * 4096 + 0.5` before integer conversion | 6 bytes |
| Keyframe count | unsigned little-endian uint16 | 2 bytes |
| Keyframes | repeated `uint16 frame_index` + three signed int16 values quantized at scale 4096 | 8 bytes each |
| Angular value | signed little-endian int16, produced from radians using `value * 4096 / (2π) + 0.5` before integer conversion | 2 bytes |

Therefore the total Type 3 segment size is exactly `11 + 8 * keyframe_count` bytes, including the one-byte type marker. The three base values come from source offsets `+0x9C`, `+0xA4`, and `+0xAC`; the count comes from `+0xC8`; the keyframe index/value arrays are sourced from the records and pointers at `+0xCC`, `+0xD4`, and `+0xDC`; and the final angular value is derived from the float reached through `+0xE4`.

This framing was independently checked at the first Type 3 occurrence in all five affected v5 files. For each, the computed end offset lands exactly on the next valid segment kind (1, 1, 1, 4, and 3 respectively). More importantly, the new parser then consumed every action, segment, auxiliary table, and the fixed 20-byte trailer across the complete inventory without any trailing bytes.

### Parser implementation and validation

- `tools/inspect_mtra.py` now decodes Type 3 using `struct.unpack("<3hH", ...)`, `r.records(count, "<Hhhh")`, and a final signed int16 angle.
- `tests/test_inspect_mtra.py` adds synthetic tests for signed base values, keyframe tuples, angle values, zero-keyframe records, and the boundary before a following Type 1 segment.
- Workflow run [46241391585](https://github.com/yaNZa89/carol/actions/runs/46241391585) ran the unit tests and downloaded the preserved asset-inventory artifact from run `46220022220`. Its Type 3 inventory validation step completed successfully.
- Full preserved v5 set: **10 files parsed completely**; **104 Type 3 segments** and **564 Type 3 keyframes** decoded. The five smaller v5 resources contain no Type 3 segments and also remain fully consumed.
- `m_mosu.mtra` is the single v4 resource and remains explicitly unsupported by the v5 parser; it is not counted as a v5 failure.

The Type 3 binary framing is now implemented and validated. Semantic labels for the three base values and three keyframe channels, interpolation behavior, and the runtime mapping to skeleton bones remain separate tasks. No Type 3 values have yet been applied to a rendered skeleton, and no native Android APK/runtime test is claimed by this parser milestone.


## TRA channel grouping and Type 3 vector/angle interpretation (2026-11-29)

The next source-side trace connects the ten TRA scalar tracks to the vector/angle fields used by the segment writer:

- `0x419720` groups the ten parsed scalar tracks into three groups of three tracks, passed to `0x4197C0` as vector-like triplets, plus a final scalar track passed to `0x419340`.
- The track-offset table at `0x479D38..0x479D5C` is `0x34, 0x3C, 0x44, 0x4C, 0x54, 0x5C, 0x64, 0x6C, 0x74, 0x7C`; the matching parsed-record channel offsets at `0x479D60..0x479D88` are `0x98, 0xA0, 0xA8, 0xB0, 0xB8, 0xC0, 0xC8, 0xD0, 0xD8, 0xE0`.
- `0x41A2B0` builds the per-record conversion objects with a `0xE8` stride. It processes all ten tracks, applies a `π/180` multiplier to the final scalar track at output offset `+0x7C`, and normalizes a three-component vector from the track pointers at `+0xCC`, `+0xD4`, and `+0xDC` to magnitude 4096 before the Type 3 writer consumes it.
- The double constant at `0x46A290` decodes to `0.017453292519943295`, exactly `π/180`. The Type 3 writer's separate conversion `radians * 4096/(2π)` therefore makes the stored angular unit equivalent to `degrees * 4096/360`.

### Interpretation

This links Type 3 to a normalized three-component vector plus a separate angular value. That combination is strongly consistent with an axis-and-angle rotation representation. The converter's normalization and degree-to-radian conversion are direct code evidence; the exact MascotCapsule semantic label and how the engine applies the vector/angle to a bone are not yet confirmed. For now the parser deliberately exposes neutral names (`base_values_q4096`, `keyframes`, `angle_q4096_turns`) rather than claiming a bone-rotation API.

The same `0x419720` function also forms two other vector triplets from the remaining six source tracks. Their mapping to the other MTRA segment kinds is a useful next target; it may explain which track family Type 3 represents and how the other transform components are encoded.
