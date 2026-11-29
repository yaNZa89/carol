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
- Build-and-emulator-smoke workflow: .github/workflows/native-monster-hunter.yml

The renderer is a GLES2 OBJ/texture preview. It is not a game engine or playable port. Current keypad actions rotate and pitch the preview, zoom with softkeys, toggle auto-rotation with center, and reset with Back.

## Verified source assets and tools

- Original source/mhi_9.jar, source/mhi_9.jam, and source/mhi_9.sp are preserved.
- JAM/JAR/SP inventory and nested archive extraction.
- MBAC v5 geometry subset decoder to OBJ plus skeleton JSON.
- MTRA v5 structural inspector.
- 19 MBAC assets extracted and converted; 7,079 vertices and 9,647 polygons total.
- Example pc1_gard_00.mbac: 589 vertices, 439 triangles, 295 quads, 47 bones.
- m_pc1.mtra: 42,019 bytes, MTRA v5, 43 actions and 47 segments/action in the current structural inventory.

Source provenance:
- Repository: yaNZa89/Project-Doja-API-19
- Branch: feature/mhi-asset-forensics
- Source commit: 6eb251f425ca5f41763db825f8d40cf423a6cf36

## Current build/test status

- Native Gradle project and workflow have been migrated and adapted to Carol's source/ layout.
- Workflow is configured to build a debug APK, boot an Android 4.4/API 19 x86 emulator, install and launch the app, check that it remains foreground without a fatal crash marker, and upload screenshots/log evidence.
- No successful run has yet been confirmed. An empty commit status is not a successful build.
- Even a successful foreground smoke test is not proof of correct 3D rendering or gameplay. The screenshot must be inspected for the actual model.

## Remaining stages

1. Run and fix the native API-19 build/emulator workflow.
2. Inspect the captured screenshot and confirm mesh and texture render correctly.
3. Fix the preview loader's assumptions (OBJ UV/texture dimensions, error visibility, and rendering diagnostics) based on evidence.
4. Complete MTRA keyframe decoding and validate the skeleton hierarchy.
5. Bind animation tracks to the 47-bone player mesh and implement skinning.
6. Decode scene/map/model/texture resources needed for the village and battle scenes.
7. Build the native game loop, player movement, camera, HUD, menus, combat and save/state handling.
8. Expand physical keypad mapping into actual game controls.
9. Verify sustained runtime and gameplay input on Android 4.4 emulator/device.

## Scope boundary

This repository is only for Monster Hunter i for SH native Android API 19. Keep unrelated emulator, PocketDoJa, Pocket Duel, and Harvest Moon work out.
