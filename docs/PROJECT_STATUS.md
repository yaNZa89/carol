# Project status — native Android 4.4 port

Updated: 2026-11-29

## Active objective

Port Monster Hunter i for SH into a native Android application compatible with Android 4.4 / API 19. The target interaction is the phone's physical keypad: D-pad for navigation/rotation, center/Enter for confirm, left/right softkeys for secondary actions, and Back for reset/back. Do not build touch-only gameplay controls.

## Recovered native Android implementation

The prior native work was found on yaNZa89/Project-Doja-API-19 branch feature/mhi-asset-forensics and migrated into this repository:
- native-android/app/src/main/AndroidManifest.xml
- native-android/app/src/main/java/com/yanza/monsterhunter/MainActivity.java
- native-android/app/src/main/java/com/yanza/monsterhunter/HunterRenderer.java
- native-android/app/src/main/java/com/yanza/monsterhunter/MtraFile.java
- Gradle project files under native-android/

The renderer is a GLES2 OBJ/texture preview. It is not a game engine or playable port. Current keypad actions rotate and pitch the preview, zoom with softkeys, toggle auto-rotation with center, and reset with Back. The MTRA reader is not yet connected to the renderer.

## Verified source assets and tools

- Original source/mhi_9.jar, source/mhi_9.jam, and source/mhi_9.sp are preserved.
- JAM/JAR/SP inventory and nested archive extraction.
- MBAC v5 geometry subset decoder to OBJ plus skeleton JSON.
- MTRA v5 Type 3 framing and keyframe decoding are implemented in tools/inspect_mtra.py and the native Java MtraFile reader.
- Ten MTRA v5 files parse completely: 104 Type 3 segments and 564 Type 3 keyframes; all actions, segments, auxiliary tables, and fixed 20-byte trailers are consumed with no trailing bytes.
- One MTRA v4 file remains explicitly unsupported by the v5 reader.
- Across all 11 preserved MTRA/model pairs, the MTRA header segment count exactly matches the paired MBAC skeleton bone count (47, 32, 26, 39, 38, 84, 5, 4, 4, 4, 4). This supports one segment slot per bone, but exact segment-index-to-bone-index ordering still needs proof.
- Player skeleton hierarchy independently validated: 47 nodes, one root, valid acyclic parent graph, and contiguous non-overlapping vertex ranges covering all 589 vertices.
- Type 3's numeric layout is confirmed; its three-vector plus angle fields are consistent with an axis-angle-like rotation representation. The exact engine convention and interpolation behavior are not yet confirmed.
- Detailed converter evidence and semantic boundaries: docs/MTRA_FORENSICS.md.
- Native reader implementation, sample-validation totals, and remaining tasks: docs/MTRA_ANDROID_READER.md.
- Added a non-emulator CI workflow to inspect the preserved HI Corporation M3DConverter 5.1 and PVMicro 5.0 packages without executing vendor binaries.
- 19 MBAC assets extracted and converted; 7,079 vertices and 9,647 polygons total.
- Example pc1_gard_00.mbac: 589 vertices, 439 triangles, 295 quads, 47 bones.
- m_pc1.mtra: 42,019 bytes, MTRA v5, 43 actions and 47 segments/action.

Source provenance:
- Repository: yaNZa89/Project-Doja-API-19
- Branch: feature/mhi-asset-forensics
- Source commit: 6eb251f425ca5f41763db825f8d40cf423a6cf36

## Current build/test status

- Native Gradle project has been migrated into this repository.
- The failed emulator-based workflow has been removed at the project owner's direction. No emulator is being built or maintained as a project deliverable.
- The native MTRA reader compiled with Java 8 source/target compatibility and parsed all 10 preserved v5 MTRA binaries. This is a parser-level test, not an Android APK build.
- GitHub Actions build [46270961300](https://github.com/yaNZa89/carol/actions/runs/46270961300) succeeded and produced the API 19 debug APK (87,001 bytes). It packages player.obj, gard_00.png, player.skeleton.json, and player.mtra from the preserved asset artifact.
- This is still a static 3D preview APK. No installation, rendering, or gameplay validation on a physical Android 4.4 device has been performed.

## Latest MTRA investigation checkpoint (2026-11-29)

- Latest successful MTRA vendor-SDK analysis run: [46241588365](https://github.com/yaNZa89/carol/actions/runs/46241588365). Its artifact includes expanded converter xrefs and the complete 11-file MTRA inventory.
- The converter Type 3 writer layout is confirmed: tag byte, three signed 12.12 values, keyframe count, repeated frame-index/three-value records, and a final signed angle.
- The Type 3 reader is now implemented in both the Python asset inspector and native Java MtraFile class. The Java reader validates exact end-of-file consumption.
- The segment count matches the paired skeleton bone count in all 11 available animation/model families. Index ordering is not yet proven.
- Type 3 appears in the player and several large-monster animations; it is absent from the five small-creature/NPC-like v5 files in this sample. It is not a universal channel across every animated object.
- The converter's source-side track trace indicates a normalized three-component vector and a separate angle; axis-angle-like rotation is a working interpretation, not yet a verified runtime API.
- Full details: docs/MTRA_FORENSICS.md and docs/MTRA_ANDROID_READER.md.

## Remaining stages

1. Make the player mesh/texture/skeleton/MTRA asset staging reproducible and durable; the current build workflow downloads the preserved asset artifact and stages the files into the APK.
2. Prove segment-index-to-bone-index ordering and validate Type 3 interpolation/time behavior.
3. Add a runtime pose evaluator and skeletal deformation, then render animated player and monster models.
4. Decode scene/map/model/texture resources needed for the village and battle scenes.
5. Build the native game loop, player movement, camera, HUD, menus, combat and save/state handling.
6. Expand physical keypad mapping into actual game controls.
7. Build the API 19 APK and validate on a physical Android 4.4 target when available.

## Scope boundary

This repository is only for Monster Hunter i for SH native Android API 19. Keep unrelated emulator projects, PocketDoJa, Pocket Duel, and Harvest Moon work out.
