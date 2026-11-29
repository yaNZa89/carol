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
- native-android/: Android application prototype and GLES2 renderer
- .github/workflows/: asset analysis and native API-19 build/smoke-test workflows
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
- m_pc1.mtra: 42,019 bytes, version 5; 43 actions and 47 segments/action in the structural inventory.
- Native Android project recovered: API 19 minimum, portrait Activity, GLES2 model-preview renderer, and physical D-pad/softkey input hooks.
- Native preview CI now builds an APK and is configured to boot an API 19 emulator, install the APK, launch it, and retain evidence.

## Important limits

The recovered Android app is currently a static 3D model viewer prototype, not the full game:
- No battle loop, player movement, menus, combat, map traversal, or complete gameplay yet.
- MTRA keyframe decoding and animation-to-skeleton binding are incomplete.
- Skeleton JSON is exported but not yet consumed by the renderer.
- The current model preview and API-19 workflow still need a confirmed successful CI run and visual render inspection.

Do not describe the APK as playable or device-verified until the API-19 emulator/device test passes and the expected model is visibly rendered.

## Scope guard

Keep this repository focused only on Monster Hunter i for SH native Android API 19.
Do not merge unrelated PocketDoJa, Pocket Duel, or Harvest Moon work.
