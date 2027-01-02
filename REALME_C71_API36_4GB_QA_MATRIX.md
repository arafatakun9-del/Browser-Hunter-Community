# Browser Hunter — 4 GB / Android 16 QA matrix

## Purpose
Run the existing Browser Hunter source in the public community repository under an Android 16 (API 36) emulator constrained to 4096 MB guest RAM. This is a resource-class regression pass, not proof of behavior on a physical Realme C71.

## Environment and provenance
- Test branch: `qa/realme-c71-api36-4gb`
- Base source: public repository branch `arafat/browser-hunter-v3`
- Emulator: API 36, Google APIs, x86_64, 4096 MB guest RAM.
- The emulator's current hardware profile remains Pixel 2; it does not reproduce Realme UI, chipset, thermal behavior, modem, camera, or OEM background-process policies.
- Do not merge this QA branch or copy it back to the private development repository without explicit approval.

## Existing automated coverage to rerun
- Robolectric/unit suite: verify all tests and report exact pass/fail/ignored counts.
- Android instrumentation suite: verify every existing test and preserve JUnit/HTML/logcat diagnostics.
- Search: Google, Bing, DuckDuckGo; submit query, wait for page, follow a result link, navigate back.
- Tabs: create, switch, close; verify independent navigation state after activity recreation.
- Saved data: bookmarks/history search, add/delete, cancel destructive confirmation.
- Settings: JavaScript, search engine, data saver, background audio/update preferences persist after relaunch.
- Downloads: Android DownloadManager enqueue/completion and visible downloads state.
- Internet Center: Quick Test and Full Diagnostics open; confirm no fabricated throughput/latency values.
- Website Security Monitor and WebView hardening: open/close, strict untrusted-content defaults.
- Menus, PIP safe fallback, and home-screen UI controls.

## Additional manual/real-device checks still required
Mark each item PASS / FAIL / BLOCKED with device, Android build, steps, expected result, observed result, and screenshot/log where useful.

1. **Realme C71 identity:** confirm exact model/variant, Android 16 build number, RAM variant, display scale and navigation mode.
2. **Every visible control:** tap each Home, address/search, bottom navigation, overflow/menu, Settings, dialog, toggle, and secondary action; verify resulting screen/state and Back behavior.
3. **Shield / ad blocking:** use a known safe test page and a controlled set of supported test domains; verify block/allow decisions, false positives, cache behavior and responsiveness. Do not infer effectiveness from unit tests alone.
4. **Downloads:** image, video, ordinary file and APK test fixtures; check notification, progress, completion, open/share, duplicate names, cancellation, denied storage/network and retry behavior. Use benign test files only.
5. **4 GB memory pressure:** repeat tab switching, long pages, menus and downloads while observing app process memory, LMK/reloads, freezes and ANRs. Emulator RAM limits are only an approximation.
6. **Lifecycle/background:** screen off/on, app switch, process recreation, incoming notification/call interruption, orientation and returning from Settings/download UI.
7. **Network variability:** Wi-Fi/mobile data, weak signal, offline/reconnect, slow response and DNS failure. A cloud emulator does not represent the user's carrier or signal.
8. **Internet Center accuracy:** compare reported values against a reputable independent speed test on the same physical connection; verify permission/privacy messaging.
9. **Battery/thermal/long session:** 30–60 minute browsing session, repeated media/page loads, CPU/battery/temperature and memory trend.
10. **Portrait/branding preservation:** verify existing launcher and Home branding assets are unchanged.

## Reporting rules
- Never mark a physical-device-only item PASS from an emulator run.
- Separate automated pass, emulator-only pass, manual physical-device pass, fail, and blocked.
- A successful CI build is not itself a pass for every app option.
- No production source, personal image, or branding asset changes are part of this QA-only branch.
