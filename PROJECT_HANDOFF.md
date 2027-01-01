# Browser Hunter — project handoff

## Current source baseline

- Public repository: https://github.com/arafatakun9-del/Browser-Hunter-Community
- Active branch: `arafat/browser-hunter-v3`
- Source snapshot: private repository commit `a78d755daf19c266a49bd7e54ac7603ef9251211`
- Private source repository: remains private and unchanged.
- Private CI build #139 completed successfully before migration. That result belongs to the private repository; it is not evidence that this public branch has built yet.

## Migration objective

Move the complete tested application source, build configuration, resources, tests, and Android 16 CI workflow into this public repository without changing application behavior. Exclude only personal portrait/AI Studio uploads and obsolete repository-specific workflow/documentation.

## Preserve existing application scope

Continue from the current source rather than rewriting it. Preserve the native Android WebView browser, navigation and tabs, settings, download implementation, shield/security components, Internet Center, UI resources, and automated tests.

## Validation sequence

1. Compare the public branch file inventory against the source snapshot, accounting for documented privacy exclusions.
2. Run unit/Robolectric tests.
3. Run Android 16 API 36 emulator instrumentation/UI tests.
4. Assemble and verify the debug APK artifact.
5. Inspect workflow logs and test reports.
6. Keep the private repository private and unchanged.

CI emulator validation is not a substitute for physical-device testing. Do not describe the app as fully production-ready based only on CI.
