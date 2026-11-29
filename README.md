# Monster Hunter i for SH — Native Android 4.4

This repository is the single working home for the **Monster Hunter i for SH** native Android port.

## Target

- Android 4.4 KitKat / API 19
- Native Android application and rendering/runtime port (not a DoJa emulator wrapper)
- Physical keypad / D-pad controls as the primary input method
- Touchscreen gameplay controls are out of scope

## Repository layout

- `source/`: original DoJa package inputs (`.jar`, `.jam`, `.sp`)
- `tools/`: read-only asset inventory and format decoders
- `.github/workflows/`: reproducible CI asset-forensics workflow
- `docs/`: migration notes, verified findings, and project status

## Verified source inputs

| File | SHA-1 |
|---|---|
| `mhi_9.jam` | `0c4bf166e66ff630c40fd140e0088c664abc2e91` |
| `mhi_9.jar` | `a428d67e6dd3dfedebc2d003763c80c90613b83d` |
| `mhi_9.sp` | `6a8d22866e5a5dc855ad5ad9bd56962d78eadfde` |

These inputs were copied from `yaNZa89/Project-Doja-API-19`, branch
`feature/mhi-asset-forensics`, commit
`6eb251f425ca5f41763db825f8d40cf423a6cf36`.

## Current verified progress

- JAM/JAR/SP metadata parsing and nested ZIP extraction.
- 19 MBAC assets extracted and converted to OBJ.
- Geometry inventory: 7,079 vertices and 9,647 polygons.
- BMP textures and MTRA animation containers extracted.
- Example mesh `pc1_gard_00.mbac`: 589 vertices, 439 triangles, 295 quads, 47 bones.
- `m_pc1.mtra`: 42,019 bytes, version 5; 43 actions and 47 segments per action in the inspected structure.

## Known incomplete work

- Full MTRA keyframe decoding and binding animations to skeletons are not complete.
- A complete native Android runtime, renderer, battle/gameplay loop, and keypad mapping have not yet been verified in this repository.
- Do not claim an installable APK or playable native port until a real API-19 build and emulator/device smoke test pass.

## Build and test

The asset-forensics workflow runs the inventory and conversion tools on GitHub Actions.
It is not a native Android APK build. See `docs/PROJECT_STATUS.md`.

## Scope guard

Keep this repository focused only on Monster Hunter i for SH native Android API 19.
Do not merge unrelated PocketDoJa, Pocket Duel, or Harvest Moon work here.
