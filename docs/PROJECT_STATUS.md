# Project status — native Android 4.4 port

Updated: 2026-11-29

## Active objective

Port Monster Hunter i for SH into a native Android application compatible with Android 4.4 / API 19. The target interaction is the phone's physical keypad: D-pad for navigation/rotation, center/Enter for confirm, left/right softkeys for secondary actions, and Back for reset/back. Do not build touch-only gameplay controls.

## Recovered native Android implementation

The prior native work was found on yaNZa89/Project-Doja-API-19 branch feature/mhi-asset-forensics and migrated into this repository:
- native-android/app/src/main/AndroidManifest.xml
- native-android/app/src/main/java/com/yanza/monsterhunter/MainActivity.java
- native-android/app/src/main/java/com/yanza/monsterhunter/HunterRenderer.java
- Gradle project files under native-android/

The renderer is a GLES2 OBJ/texture preview. It is not a game engine or playable port. Current keypad actions rotate and pitch the preview, zoom with softkeys, toggle auto-rotation with center, and reset with Back.

## Verified source assets and tools

- Original source/mhi_9.jar, source/mhi_9.jam, and source/mhi_9.sp are preserved.
- JAM/JAR/SP inventory and nested archive extraction.
- MBAC v5 geometry subset decoder to OBJ plus skeleton JSON.
- MTRA v5 structural inspector; the first five major v5 animation resources stop at an unframed type-3 segment, and one separate resource is v4.
- Player skeleton hierarchy independently validated: 47 nodes, one root, valid acyclic parent graph, and contiguous non-overlapping vertex ranges covering all 589 vertices.
- Detailed binary evidence, upstream parser comparison, and the vendor-SDK recovery plan: docs/MTRA_FORENSICS.md.
- Added a non-emulator CI workflow to inventory the preserved HI Corporation M3DConverter 5.1 and PVMicro 5.0 packages; it reports archive contents, executable types, strings, and imports without executing vendor binaries.
- 19 MBAC assets extracted and converted; 7,079 vertices and 9,647 polygons total.
- Example pc1_gard_00.mbac: 589 vertices, 439 triangles, 295 quads, 47 bones.
- m_pc1.mtra: 42,019 bytes, MTRA v5, 43 actions and 47 segments/action in the current structural inventory.

Source provenance:
- Repository: yaNZa89/Project-Doja-API-19
- Branch: feature/mhi-asset-forensics
- Source commit: 6eb251f425ca5f41763db825f8d40cf423a6cf36

## Current build/test status

- Native Gradle project has been migrated into this repository.
- The failed emulator-based workflow has been removed at the project owner's direction. No emulator is being built or maintained as a project deliverable.
- Native APK build and rendering validation remain pending; do not claim a successful APK or playable game without actual build evidence.

## Latest MTRA investigation checkpoint (2026-11-29)

- Static converter code-window analysis is now part of the CI report. Latest successful run: [46238892863](https://github.com/yaNZa89/carol/actions/runs/46238892863), artifact `mtra-vendor-sdk-forensics`.
- Identified cursor readers for little-endian 16-bit values, 32-bit values, float32 values, and three-float vectors in M3DConverter 5.1.
- Identified a TRA-side repeated object-processing loop with a 0xAC-byte object stride and 8-byte keyframe-pair arrays. This is source-side converter evidence only; it has not been equated to the compiled MTRA type-3 payload.
- Corrected the interpretation of the `Keyframe overflow` string xref: it occurs in a large dynamic-stack-allocation/stack-probing path and does not establish the type-3 record format.
- The MTRA type-3 parser remains intentionally unchanged. No record lengths or field semantics have been guessed.
- Full details and exact static addresses are in `docs/MTRA_FORENSICS.md`.

## Remaining stages

1. Finish native asset loading and confirm mesh/texture decoding through code-level diagnostics.
2. Decode MTRA v5 type-3 keyframes and prove segment-to-bone binding. The exported skeleton hierarchy is already structurally validated; the recovery route now targets the preserved HI Corporation converter/viewer references documented in docs/MTRA_FORENSICS.md.
3. Bind animation tracks to the 47-bone player mesh and implement skinning.
4. Decode scene/map/model/texture resources needed for the village and battle scenes.
5. Build the native game loop, player movement, camera, HUD, menus, combat and save/state handling.
6. Expand physical keypad mapping into actual game controls.
7. Validate builds and runtime on a physical Android 4.4/API 19 target when available.

## Scope boundary

This repository is only for Monster Hunter i for SH native Android API 19. Keep unrelated emulator projects, PocketDoJa, Pocket Duel, and Harvest Moon work out.
