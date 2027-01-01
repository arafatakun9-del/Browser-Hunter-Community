# Known limitations and verification status

- A successful CI build proves only the tasks that actually ran in that workflow.
- Android emulator tests do not replace real-device testing.
- WebView behavior and downloadable file availability depend on Android and the target website.
- Safe Browsing and shield behavior should be described only within the sources and rules actually implemented.
- Media extraction must not be advertised as universal; protected, authenticated, DRM, or segmented streams may not be downloadable.
- Any API key embedded in an Android client can potentially be extracted. Never commit a real key.
- Stable signing and release readiness must be verified separately from debug APK builds.

## Required QA

- Search and navigation across supported search engines.
- Tab creation, switching, history restoration, and activity recreation.
- Settings and every user-facing control.
- Real Android DownloadManager behavior and representative file types.
- Shield/domain checks, cache/storage budget, and network-loss behavior.
- Internet Center Quick Test and Full Diagnostics, including honest network speed/latency reporting.
- Android 16 API 36 emulator UI tests and a later physical-device smoke test.
