# Migration log

Consolidation into yaNZa89/carol.

## Source provenance

- Source repository: yaNZa89/Project-Doja-API-19
- Source branch: feature/mhi-asset-forensics
- Source commit: 6eb251f425ca5f41763db825f8d40cf423a6cf36
- Carol working branch: migration/asset-forensics
- Original JAM/JAR/SP files were copied byte-for-byte; their Git blob SHAs were checked against the source repository.
- No original source file in the old repository was modified or deleted.

## Migrated native implementation

The source branch comparison revealed the native Android project that had not been identified in the initial branch inventory. The following files were recovered and copied:
- Android manifest and Gradle configuration.
- MainActivity.java and HunterRenderer.java.
- Native preview build workflow, adapted from test-assets/ to Carol's source/ paths.
- The original chained workflow-run smoke test was consolidated into the same workflow to avoid dependence on a workflow file existing on the default branch.

The renderer is currently a static-pose GLES2 model viewer with keypad-driven viewing controls. It is not a playable Monster Hunter game.

## Workflow distinction

- .github/workflows/mhi-asset-forensics.yml: read-only asset inventory and conversion artifact workflow.
- .github/workflows/native-monster-hunter.yml: native APK build plus Android 4.4/API 19 emulator install/launch smoke test and evidence artifacts.

No successful native workflow run has been confirmed yet. Do not report a passing APK or playable game until the CI evidence is inspected.
