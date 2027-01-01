# Browser Hunter — Engineering Audit & Next Milestone (2026-12-23)

## Scope and evidence

This audit is based on the existing Kotlin/XML source at commit `6b7a148668fd665a2094c9ce11041f982d090ecd`, the Android 16 CI workflow and its test logs, the project master/product-decision documents, Android platform documentation, and public open-source browser architecture references. It is a source/CI audit, not a physical-device certification.

## Confirmed current CI baseline

- Workflow run #113 completed successfully: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/51345588699
- Unit/Robolectric tests passed.
- Android 16 API 36 instrumentation suite contains 15 tests. Two tests failed on the first attempt with Espresso `RootViewWithoutFocusException` (Website Security dialog and Downloads empty state); the complete suite passed on the workflow's second attempt.
- Debug APK was assembled and uploaded (3,378,140 bytes). This is a debug artifact, not a signed production release.
- CI success verifies the configured tests and APK assembly only. It does not establish real-device performance, all-site compatibility, full ad-block compatibility, or release readiness.

## Architecture and implementation findings

### Browser engine and memory

- The app uses Android System WebView (Chromium-based), not a bundled full Chromium browser.
- This is a sensible low-footprint choice for a 4 GB phone, but WebView does not expose all full-browser engine capabilities. Mozilla documents GeckoView as a browser-oriented, self-contained engine; its architecture is more capable but would add engine/runtime footprint and migration complexity. Replacing the current engine is not a safe incremental fix for this release.
- The current browser creates one active WebView and persists a bounded list of up to four tab URLs. Switching tabs reloads a URL into the same WebView; per-tab back/forward history, scroll/form state, and independent live page sessions are not retained. This is a material daily-use gap and remains a release blocker.
- The Activity is large and contains UI, WebView callbacks, storage, downloads and diagnostics together. Future refactoring should extract tested services incrementally, not rewrite the app.

### Security

- Untrusted pages receive conservative file/content access settings, mixed content is blocked, JavaScript window creation is disabled, and Safe Browsing is enabled when the WebView provider exposes the feature.
- TLS certificate errors are cancelled; the app does not offer a bypass.
- No JavaScript interface was found in the inspected Activity path.
- Saved MHTML archives temporarily require file access, but the app checks the canonical file is inside its own saved-pages directory and keeps cross-file URL access disabled. This path needs dedicated adversarial tests.
- WebView is not equivalent to Chrome's full multi-process/site-isolation architecture. Chromium's own WebView security guidance documents this limitation; the app must not claim Chrome-equivalent isolation.

### Shield and content blocking

- Current configured feed sources are URLhaus, Phishing Army and AdGuard Hostlists Registry. Local domain matching and bounded caching are present.
- The current matcher is not a full EasyList/ABP engine. Cosmetic filters, scriptlets, all redirect/resource semantics and every site-specific compatibility exception are not implemented. Do not claim Brave Shields compatibility.
- The app relies on Android WebView Safe Browsing for supported malware/phishing checks and uses its own local feeds for additional matching. Feed freshness depends on successful network updates.
- More threat sources should only be added after checking each source's schema, licensing/terms, rate limits, indicator type and privacy implications. A URL feed must not be misrepresented as a domain feed.

### Everyday browser features

- Bookmarks and History are persisted in SharedPreferences and bounded/ordered history is retained.
- Before this milestone, the Bookmarks/History dialogs only displayed a static list: no search and no individual delete action. This audit milestone adds filtering and per-entry deletion.
- Downloads use Android DownloadManager and forward the current WebView cookie where available. Retry is a fresh download, not a true resume. Pause/resume is owned by Android DownloadManager and is not app-controlled. Real file-type, authenticated-download, interrupted-network and storage-permission E2E tests remain required.
- Tabs are capped at four and only URLs are persisted; per-tab navigation stacks remain incomplete.
- Internet Center reports Android network metadata, DNS timing and HTTPS reachability. It does not measure throughput, packet loss, jitter or ISP identity; Cloudflare Speed Test is an external handoff.

### UI and performance

- The existing “glass” surfaces are gradient/shape/stroke treatments. They are not evidence of true frosted blur across every screen.
- CI verifies selected home-surface backgrounds, not all dialogs/settings/small-screen layouts.
- No physical 4 GB device benchmark, long-session memory profile, startup measurement, battery test or ANR soak test has been completed.

## This milestone

1. Make Bookmarks and History searchable, tap-to-open, and long-press-to-delete with persisted changes.
2. Add deterministic unit coverage for case-insensitive filtering and blank/unmatched queries.
3. Stabilize Android 16 UI tests by waiting for the focused app/dialog window after menu transitions, addressing the first-attempt focus flakes rather than treating the retry as a clean first-pass.
4. Preserve existing navigation, security, downloads, Shield and settings behavior.

## Release gates still outstanding

- Correct per-tab session/back-forward state and process-death restoration.
- Real local deterministic WebView navigation tests: links, redirects, JavaScript behavior, back/forward, reload and offline/error recovery.
- Download end-to-end tests for PDF/image/ZIP and authenticated downloads, plus cancel/retry/delete/open/share.
- Shield false-positive/false-negative tests against representative safe and blocked destinations, source expiry and stale/offline status.
- Site permission denial/grant/revocation, popup handling, TLS failure and Safe Browsing response tests.
- Small-screen and accessibility checks, strict-mode/startup/jank/memory profiling, low-memory trim and long-session soak.
- A signed release build and physical-device validation on the user's target 4 GB Android phone.

## Source references used for engineering decisions

- Android WebView security guidance: https://developer.android.com/privacy-and-security/security-tips
- Android unsafe WebView file inclusion: https://developer.android.com/privacy-and-security/risks/webview-unsafe-file-inclusion
- Android WebSettings/Safe Browsing API: https://developer.android.com/reference/android/webkit/WebSettings
- Android core app quality guidance: https://developer.android.com/docs/quality-guidelines/core-app-quality
- Chromium Android WebView security guidance: https://chromium.googlesource.com/chromium/src/+/HEAD/android_webview/SECURITY.md
- Mozilla Android Components browser architecture: https://github.com/mozilla-mobile/firefox-android/blob/main/docs/components.md
- Mozilla GeckoView architecture: https://source.firefox.dev/docs/mobile/android/geckoview/contributor/geckoview-architecture.html
- Open-source WebView browser implementation reference (SiLu Browser): https://github.com/siluyla/silu.browser
- F-Droid FREE Browser feature reference: https://f-droid.org/packages/org.woheller69.browser/


## Implementation detail recorded after the source audit

- Bookmarks and History now share a trimmed, case-insensitive URL filter. Blank queries preserve the existing order.
- Tapping a row opens its URL. Long-pressing a row asks for confirmation, then removes that one bookmark/history item and persists the updated collection.
- Empty and no-match states remain visible in the same dialog.
- Added three pure policy tests and two Android UI integration tests that seed stored data, search the real dialog, long-press an item and verify persistence after deletion.
- The Android test helper now waits for the focused app-owned window after menu actions. This specifically targets the first-attempt Espresso focus race observed in run #113; the next CI run must verify whether the flake is actually eliminated.
