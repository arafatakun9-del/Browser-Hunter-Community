# Browser Hunter

Browser Hunter is an Android browser built around Android's native Chromium WebView, everyday browsing controls, downloads, and lightweight operation.

## Repository

- Public development repository: https://github.com/arafatakun9-del/Browser-Hunter-Community
- Active source branch: `arafat/browser-hunter-v3`
- Source baseline: private repository commit `a78d755daf19c266a49bd7e54ac7603ef9251211`
- The original development repository remains private and unchanged.

## Project principles

- Preserve the existing Browser Hunter application and its features during this repository migration.
- Use Android's native WebView engine; do not introduce another browser engine without the owner's explicit approval.
- Retain the existing browsing, navigation, tabs, settings, downloads, shield/security, and Internet Center implementation.
- Keep performance, mobile-data use, storage, and memory use in mind for modest Android phones.
- Do not claim a feature is fully verified merely because the app compiles in CI.

## Build and tests

The **Browser Hunter v3 — API 36 CI** workflow runs unit/Robolectric tests, Android 16 (API 36) emulator instrumentation/UI tests, and assembles a debug APK. Check the **Actions** tab for the latest run and downloadable artifact.

A successful CI run is not the same as testing on a physical phone. Treat the APK as a development/debug build unless a separately verified signed release is published.

## Source hygiene

Personal portrait files, private AI Studio uploads, local credentials, signing keystores, and private repository history are not included in this public snapshot. The personal portrait was referenced by launcher/home artwork, so it was not published; a neutral vector placeholder keeps the same Android resource name and all references buildable. No personal photo is exposed.

## Change control

Suggestions and pull requests may be reviewed, but no third-party code, feature, dependency, or design change will be merged or adopted without the owner's explicit approval. See [Contributing](CONTRIBUTING.md), [Project handoff](PROJECT_HANDOFF.md), and [Known limitations](KNOWN_LIMITATIONS.md).
