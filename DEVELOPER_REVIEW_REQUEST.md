# Browser Hunter — Community Developer Review Request

**Owner:** A. M. Arafat  
**Repository:** https://github.com/arafatakun9-del/My-new-project-of-browser  
**Active development branch:** `arafat/ci-build-debug-apk`  
**Android application ID:** `com.am.arafat.browserhunter`  
**Latest verified CI build:** #85 — success  
**Build run:** https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/41784055800

## Why this project exists

I am an Android-only user and beginner. I wanted a genuinely useful, fast, lightweight browser for a modest phone (4 GB RAM, especially Realme C71). The main reason for this project is a capable download manager—not simply another browser. I need help from experienced Android developers to review the real code, find defects, and improve it safely.

Please do not assume that a successful CI build means every feature is finished or tested on a physical phone.

## What I originally asked for

1. A fast, lightweight Android browser using the native Android Chromium WebView engine only. Do not add Firefox or another browser engine.
2. A clean, phone-first UI with minimal clutter and subtle A. M. Arafat branding.
3. Desktop-site mode.
4. Efficient tabs: hibernate/destroy background WebViews and restore them when selected; keep RAM use low.
5. A practical downloader for direct PDF, ZIP, APK, image, audio and video URLs, with queueing, pause/resume/cancel, background operation, recovery after interruption, and correct file validation.
6. Share-link handling and the best technically reliable media extraction possible, without pretending that every platform or protected stream can be downloaded.
7. Background media/audio playback where technically and policy-compliant.
8. An embedded lightweight Gemini-powered assistant, with short conversation context and safe API-key handling.
9. Privacy and security controls: private/incognito browsing, cookie/history separation, safe WebView settings, app-switcher preview protection, secure download-state storage, and a careful audit of authentication and API keys.
10. Bengali-friendly, simple instructions and builds that can be installed directly on an Android phone.

## What is present in the current code (not a claim of complete QA)

- Native Android WebView/Chromium; no Firefox engine.
- Compose-based browser UI, tab manager, desktop-mode support and background-tab hibernation logic.
- Download manager with queueing, pause/resume/cancel, range/chunk handling where supported, temporary partial files, recovery metadata and foreground service.
- Android Keystore-backed encryption for download-state metadata.
- Direct-file detection for supported URLs.
- Embedded Gemini API assistant and short recent-message context.
- Privacy/security foundations that still need a feature-by-feature audit.

## Known limitations that need honest treatment

- No yt-dlp binary/runtime is bundled.
- YouTube downloading is not implemented as a reliable supported feature.
- Facebook/TikTok extraction is best-effort and only works when an accessible direct media URL is exposed; login-protected, DRM, HLS/DASH and changing site formats may fail.
- The yt-dlp release metadata check does not install or update an extractor runtime.
- A Gemini API key placed in an Android client can be extracted. Recommend a protected backend or properly restricted keys/quotas before public production use.
- Biometric/PIN gating, cookie isolation, app-switcher protection, background playback, and all security claims must be verified in code and on real devices before calling them complete.
- CI success is not physical-device QA or Play Store release readiness.

## Latest build status

GitHub Actions run #85 completed successfully. The `testDebugUnitTest` and `assembleDebug` tasks passed and the workflow uploaded a `Browser-Hunter-debug-apk` artifact. This is a **debug APK artifact**, not a signed production release. Release build was skipped because release-signing secrets were not configured. The debug signing key may be ephemeral, so later builds may not upgrade an earlier installation; test carefully and back up user data.

## What we ask volunteer developers to do

Please review the source code and provide concrete, evidence-based feedback. Pull requests are welcome.

Priority review areas:
1. Correctness and crash risks in downloads: HTTP Range/206 validation, servers that ignore Range, redirects, cookies/auth headers, large files, duplicate names, storage full, network loss, cancellation races, process death and corrupted-file prevention.
2. Android foreground-service behavior and notification permissions on Android 13–16.
3. WebView lifecycle, renderer crashes, tab restore, memory pressure and 4 GB device performance.
4. Security: SSL error handling, Safe Browsing, cleartext/HTTPS downgrade, incognito cookies/history, recent-app screenshots, biometric/PIN design, storage and API-key architecture.
5. Gemini model/API availability, quotas, error handling, cancellation and secure key management.
6. Accessibility, Bengali/English localization, UI simplicity, battery/data use and real-device compatibility.
7. A reliable, lawful approach to supported media downloads—please do not add fragile or misleading universal-download promises.

### Contribution expectations

- Inspect the existing implementation before replacing it.
- Explain the bug/risk and why the proposed change fixes it.
- Prefer small, focused pull requests with tests.
- Do not add a new browser engine or heavy runtime without explaining the RAM, APK-size, battery and maintenance cost.
- Never commit API keys, passwords, keystores, signing files, personal data or private tokens.
- Clearly label features as implemented, partially implemented, unsupported or physically tested.
- If possible, test on a real 4 GB Android phone and report Android version/device details.

I am grateful for constructive review, bug reports, code improvements and practical suggestions. Please help turn this early working build into a stable, genuinely useful Android browser.
