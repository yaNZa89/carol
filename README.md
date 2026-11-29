# Monster Hunter i for SH — Native Android 4.4

This repository is the single working home for the Monster Hunter i for SH native Android port.

## Target

- Android 4.4 KitKat / API 19
- Native Android application and rendering/runtime port, not a DoJa emulator wrapper
- Physical keypad / D-pad controls as the primary input method
- Touchscreen gameplay controls are out of scope

## Repository layout

- source/: original DoJa package inputs (.jar, .jam, .sp)
- tools/: asset inventory and binary format decoders
- native-android/: Android application prototype, GLES2 renderer, and native MTRA reader
- .github/workflows/: source-asset analysis only
- docs/: migration notes, verified findings, and project status

## Verified source inputs

| File | SHA-1 |
|---|---|
| mhi_9.jam | 0c4bf166e66ff630c40fd140e0088c664abc2e91 |
| mhi_9.jar | a428d67e6dd3dfedebc2d003763c80c90613b83d |
| mhi_9.sp | 6a8d22866e5a5dc855ad5ad9bd56962d78eadfde |

These inputs and the native prototype were recovered from yaNZa89/Project-Doja-API-19 branch feature/mhi-asset-forensics, source commit 6eb251f425ca5f41763db825f8d40cf423a6cf36.

## Current engineering baseline

- JAM/JAR/SP metadata parsing and nested ZIP extraction.
- 19 MBAC assets extracted and converted to OBJ.
- Geometry inventory: 7,079 vertices and 9,647 polygons.
- BMP textures and MTRA animation containers extracted.
- Example mesh pc1_gard_00.mbac: 589 vertices, 439 triangles, 295 quads, 47 bones.
- m_pc1.mtra: 42,019 bytes, version 5; 43 actions and 47 segments/action.
- MTRA v5 Type 3 framing and keyframe records decoded; 10 v5 files parse fully, containing 104 Type 3 segments and 564 keyframes.
- Native Java reader added at native-android/app/src/main/java/com/yanza/monsterhunter/MtraFile.java. It validates all v5 action/segment boundaries and the 20-byte trailer.
- Across all 11 preserved MTRA/model pairs, MTRA segment count matches the paired MBAC skeleton bone count. Exact segment-index-to-bone-index ordering is still being verified.
- Native Android project: API 19 minimum, portrait Activity, GLES2 model-preview renderer, and physical D-pad/softkey input hooks.
- Emulator-based CI was removed. APK build and game runtime development remain separate native engineering tasks.

## Important limits

The recovered Android app is currently a static 3D model viewer prototype, not the full game:
- No battle loop, player movement, menus, combat, map traversal, or complete gameplay yet.
- Type 3 is parsed into a neutral vector/keyframe/angle structure, but semantic labels, interpolation, and runtime bone application remain incomplete.
- The MTRA v4 resource is not yet supported by the v5 reader.
- Skeleton JSON is exported but not yet consumed by the renderer.
- The player OBJ/texture are staged by the APK workflow from the preserved asset artifact; they are not checked into the source tree.
- The API 19 debug APK builds and packages the preview assets, but actual rendering/device validation remains pending; no emulator workflow is part of the project.

Do not describe the prototype as playable or device-verified until it has been built and validated on a real Android 4.4 target.

## Scope guard

Keep this repository focused only on Monster Hunter i for SH native Android API 19.
Do not merge unrelated PocketDoJa, Pocket Duel, or Harvest Moon work.
