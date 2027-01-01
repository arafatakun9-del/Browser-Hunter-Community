# Browser Hunter — Project Handoff / Master Context

**Repository:** https://github.com/arafatakun9-del/My-new-project-of-browser  
**Working branch:** `arafat/ci-build-debug-apk`  
**Android application ID:** `com.am.arafat.browserhunter`  
**App name:** Browser Hunter  
**Owner/branding:** A. M. Arafat  
**Primary target:** Android phones with 4 GB RAM (especially Realme C71)  
**Build system:** GitHub Actions, Gradle, Java 17, Kotlin, Jetpack Compose  
**Current state:** Active development. Debug APK CI builds have succeeded; do not describe the app as fully production-tested or Play-Store-ready.

## 1. Product purpose and priorities

Build a genuinely usable, lightweight Android browser. The main differentiator is its download manager, not merely browsing. Priorities:
1. Fast, low-memory browsing with Android's native Chromium WebView engine.
2. Reliable file downloads, queue management, pause/resume/cancel, recovery and background operation.
3. Clean phone-first interface without unnecessary features or clutter.
4. Practical privacy/security controls.
5. Embedded lightweight AI assistant.
6. Keep the app compatible with modest Android phones and mobile-data users.

Do not add Firefox or another browser engine. Keep native Android WebView. Do not claim universal support for every website or media platform.

## 2. User requirements and design decisions

- Native Android app; phone-first UI; optimize for 4 GB RAM.
- Lightweight, fast startup and low background memory use.
- A. M. Arafat identity/branding; app icon is intended to use the owner's portrait where available.
- Homepage portrait watermark should be subtle (roughly 10–30% opacity) and never reduce text readability.
- Keep the interface clean and simple.
- Desktop mode must remain available but must not create excessive tabs/windows or memory load.
- Background tabs should be aggressively hibernated; save state and destroy background WebViews, restore when selected. Target no more than two live WebViews.
- On normal browser exit, do not leave a needless browser process running. Active downloads may continue only through the foreground download service.
- Download files to shared phone storage, not a hidden app-only location wherever Android storage rules permit.
- User has no desktop computer and needs copy/paste-friendly instructions and ready-to-install APKs.

## 3. Implemented or present in the current code (verify before changing)

### Browser and memory
- Android WebView / Chromium engine; no Firefox engine.
- Tab manager uses LRU-style access tracking and a maximum of two live WebViews; hibernation saves state and destroys background WebViews.
- Desktop-mode capability is present.
- WebView download listener routes downloadable URLs into the download manager.
- Share-to-download intent handling is present.
- Clean Compose-based Android UI.

### Download manager
- OkHttp + Kotlin coroutines based downloader.
- Download queue and download status tracking.
- At most two simultaneous file transfers; remaining downloads wait in queue.
- Supports direct downloadable files such as PDF, ZIP, APK, images, audio and video when a real direct URL is available.
- Pause, resume and cancel controls are present.
- HTTP range probing and chunked downloading are implemented where the server supports byte ranges; single-stream fallback is available.
- Validates partial-content/range responses and expected file lengths; merges chunk files after checks.
- Temporary partial files are used for recovery/resume.
- Download state metadata is encrypted using Android Keystore AES/GCM and AtomicFile in noBackupFilesDir.
- Process-restart recovery restores interrupted active downloads as paused items.
- Completed files are published through MediaStore into Downloads/Browser Hunter on Android Q+.
- Foreground service is used for ongoing background downloads.
- Notification now distinguishes active transfers from queued downloads.
- Cancellation checks were added during file writes so pause/cancel can interrupt active I/O more promptly.
- Foreground service uses stopSelfResult(startId) to avoid an older service start stopping a newer download session.

### Media extraction boundaries
- No yt-dlp binary/runtime is bundled.
- The extractor can attempt publicly exposed direct media URLs and accessible Open Graph video URLs for some sites.
- YouTube is explicitly reported as unsupported rather than incorrectly saving an HTML page as a video file.
- Facebook/TikTok extraction is best-effort and depends on what the website exposes; login-protected, DRM, HLS/DASH or changing site formats may not work.
- The engine update check currently checks yt-dlp GitHub release metadata; it does not install or update an extractor runtime.

### AI assistant
- Embedded Gemini assistant integration exists using the Gemini API endpoint/model configured in code (currently gemini-3.1-flash-lite).
- AI transcript is capped to the latest six messages to limit memory use.
- Do not claim an API key embedded in an APK is secret; keys in client apps can be extracted. Production deployment should use a protected backend or strict API restrictions/quotas.

### Privacy/security foundations
- Encrypted download metadata using Android Keystore.
- WebView security configuration and browser privacy controls exist in the project; audit their exact coverage before claiming all protections.
- Do not claim perfect protection, guaranteed safe browsing, or that all incognito data is forensically unrecoverable.
- Review biometric/PIN gate, cookie separation, history clearing, recent-app preview protection, SSL error handling, URL downgrade protections and API-key architecture individually before marking them complete.

## 4. Build and signing status

- GitHub Actions debug APK builds #77, #78 and #79 completed successfully.
- In build #77, KSP emitted an AWT/IntelliJ background-thread NullPointerException, but Gradle continued through Kotlin compilation and assembleDebug; the log ended with BUILD SUCCESSFUL and the APK artifact uploaded. Treat this as a tooling-side warning/error worth monitoring, not as an app runtime crash or a failed Gradle build.
- Current workflow can build a debug APK and optionally a release APK.
- **Stable signing is not active yet** until the owner configures the GitHub Actions secrets.
- Without stable signing secrets, CI generates a temporary debug keystore. APKs can be installed fresh, but a later build may not install as an in-place update because the signing certificate changes.
- A permanent debug keystore and a separate release keystore are being prepared for the owner. Never commit either private keystore or passwords to the source repository.
- To enable stable CI signing, configure all four debug secrets:
  - `BROWSER_HUNTER_DEBUG_KEYSTORE_BASE64`
  - `BROWSER_HUNTER_DEBUG_STORE_PASSWORD`
  - `BROWSER_HUNTER_DEBUG_KEY_ALIAS`
  - `BROWSER_HUNTER_DEBUG_KEY_PASSWORD`
- For signed release builds, also configure all four release secrets:
  - `BROWSER_HUNTER_RELEASE_KEYSTORE_BASE64`
  - `BROWSER_HUNTER_RELEASE_STORE_PASSWORD`
  - `BROWSER_HUNTER_RELEASE_KEY_ALIAS`
  - `BROWSER_HUNTER_RELEASE_KEY_PASSWORD`
- Use GitHub repository Settings → Secrets and variables → Actions → New repository secret. Keep keystore files and password backups private and in at least two safe offline locations. Never paste secrets into issues, chat, source code or commits.
- After stable signing is configured, build a new APK and verify the certificate fingerprint. Only then claim stable update signing is active.
- Debug and release certificates are separate; do not confuse a debug install with a Play Store release.

## 5. Remaining work / next engineering priorities

1. **Finish permanent signing setup:** owner must add the generated keystores' base64 and credentials as GitHub Actions secrets; then run CI and verify debug/release signatures.
2. **Download correctness tests:** test direct downloads for PDF/ZIP/APK/image/audio/video, 0-byte and large files, servers with/without Range support, 200 vs 206 responses, interrupted network, app process death, pause/resume, cancel, duplicate filenames, storage-full and permission failures.
3. **Queue/foreground service tests:** verify two active + queued downloads, notification updates, Android 13+ notification permission behavior, Android 14/15 foreground-service limits and service timeout handling.
4. **Recovery tests:** kill process during single-stream and chunked transfers; ensure no corrupted file is marked complete and stale temporary files are handled.
5. **Tab/memory tests:** rapid tab switching, closing active/background tabs, restore after process death, WebView renderer crash, memory pressure on a 4 GB phone.
6. **Security audit:** verify SSL errors always cancel; Safe Browsing behavior; HTTPS downgrade policy; incognito cookie/history isolation; app-switcher screenshot protection; biometric/PIN implementation; API key protection. Document limitations.
7. **Media support:** improve only where lawful and technically reliable; do not promise universal YouTube/Facebook/TikTok downloading. If yt-dlp runtime is considered, assess Android packaging, licensing, updates, battery/data use, stability and security before integrating.
8. **AI assistant:** verify current Gemini model availability, API quotas, error handling, key restrictions/backend proxy and low-memory lifecycle.
9. **Release readiness:** app icon/branding, accessibility, localization (Bengali/English if intended), crash handling, versioning, privacy policy, Play target API compliance, release signing and physical-device tests.

## 6. Working rules for the next AI/developer

- Continue from this repository and branch; inspect actual code before proposing changes.
- Make focused commits with clear messages; avoid unnecessary builds, but run GitHub Actions after meaningful code changes.
- Read complete failing logs and identify the actual failing Gradle task; do not mistake incidental AWT/KSP stderr output for a failed build if Gradle succeeds.
- Never claim a feature is complete based only on a successful APK build. CI compilation is not device QA.
- Never claim universal media downloads, perfect security, zero battery use, or guaranteed background operation.
- Preserve the Android WebView-only architecture and 4 GB RAM target.
- Do not commit signing keys, API keys, passwords, local.properties, or .env secrets.
- Provide concise Bengali explanations and phone-friendly, copy-ready instructions to the owner.
