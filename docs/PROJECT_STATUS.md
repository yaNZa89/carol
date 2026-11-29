# Project status — migration baseline

Updated: 2026-11-29

## Active objective

Port Monster Hunter i for SH into a native Android application compatible with Android 4.4 / API 19. Primary input is the target phone's physical keypad; do not build touch-only gameplay controls.

## Verified assets and tooling migrated

The initial migration branch contains:
- Original `mhi_9.jar`, `mhi_9.jam`, and `mhi_9.sp` inputs.
- JAM/JAR/SP inventory and nested archive extraction.
- MBAC v5 geometry subset decoder to OBJ plus skeleton JSON.
- MTRA v5 structural inspector.
- GitHub Actions workflow for asset-forensics CI.

Source repository and provenance:
- `yaNZa89/Project-Doja-API-19`
- Branch: `feature/mhi-asset-forensics`
- Source commit: `6eb251f425ca5f41763db825f8d40cf423a6cf36`

## Confirmed technical findings

- 19 MBAC assets extracted and converted.
- 7,079 vertices and 9,647 polygons total.
- Example `pc1_gard_00.mbac`: 589 vertices, 439 triangles, 295 quads, 47 bones.
- BMP textures and MTRA files extracted.
- `m_pc1.mtra`: 42,019 bytes, MTRA version 5, with 43 actions and 47 segments/action in the current structural inventory.

## Gaps / next engineering stages

1. Recover and verify any prior native Android implementation, APK artifacts, and historical branches before concluding they are missing.
2. Complete MTRA keyframe decoding, skeleton hierarchy validation, and animation-to-mesh binding.
3. Decode scene/map/model/texture formats needed for the first native render.
4. Establish Android API 19 Gradle project and native rendering loop.
5. Implement physical D-pad/key mapping and in-game menu navigation.
6. Add a repeatable CI APK build.
7. Test actual install, launch, sustained runtime, and gameplay input on API 19 emulator/device.

## Important distinction

The migrated workflow is asset-analysis CI only. It does not build an Android APK and is not proof that the game is playable.
