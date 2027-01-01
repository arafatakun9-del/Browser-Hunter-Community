# Browser Hunter — Product Decisions & Engineering Guardrails

> Canonical working brief for continuing the existing Browser Hunter Android project. Read this before changing UI, security, storage, or background behavior. This document records agreed product decisions; it does not claim that every item is implemented.

## Project continuity

- App: **Browser Hunter**
- Package: `com.am.arafat.browserhunter`
- Platform/stack: native Android, Kotlin + XML, Chromium-based Android WebView.
- Repository: `arafatakun9-del/My-new-project-of-browser`
- Active working branch: `arafat/browser-hunter-v3`
- Continue the existing repository and architecture. Do not create a replacement app, rewrite it in another language, or discard existing working features, tests, security behavior, workflows, or user data.
- Target practical use on 4 GB RAM Android phones. Physical-device performance must be measured before making device-validation claims.
- Preserve the existing launcher icon.

## Product principles

1. A credible, practical Chrome alternative: fast, dependable, understandable, and secure.
2. Security and privacy by default; collect and retain as little personal browsing data as possible.
3. Avoid unnecessary storage, RAM, battery, network traffic, dependencies, analytics, and always-running services.
4. Prefer Android/WebView native capabilities and small components over duplicate heavy engines.
5. Do not promise perfect protection or claim parity with Chrome internals where Android WebView does not expose equivalent capabilities.
6. Preserve old features and all existing Settings controls. New UI must not silently remove, rename beyond the agreed labels, or break existing controls.

## Navigation and Settings UI

- Bottom navigation has exactly four compact primary actions: **Back | Forward | Home | Settings (gear)**.
- Remove the separate Tabs button from the bottom bar. Tabs remains available inside the Settings control center.
- The former Menu contents move into the Settings control center. The button is labelled **Settings** and uses a gear icon/animation; it is not a separate Menu button.
- Keep every pre-existing Settings option and control accessible and functional. Organize into clear sections if needed, but do not discard controls.
- The existing Settings page/options should remain distinct and understandable within the control center; avoid duplicate ambiguous “Settings” entries.
- Keep **ARAFAT THE HUNTER** as a separate security panel, not inside Settings and not attached to the address bar.
- ARAFAT THE HUNTER uses the user's hyena-head logo/mascot identity. It is displayed in a dedicated area near the top of the browser (user described roughly two inches of top area); do not place it beside the address bar.
- The Shield panel is independent and website-aware.
- UI must adapt to both full-screen and short/low-height screens. Avoid clipped controls; allow appropriate panel scrolling and respect system insets.
- Preserve the app's wallpaper/glassmorphism work and the user's portrait rules already documented elsewhere: launcher icon unchanged; portrait is not retouched; wallpaper affects app chrome, not website content.

## ARAFAT THE HUNTER security architecture

### Threat intelligence sources

Planned sources:
1. Google Safe Browsing — mandatory baseline, always enabled, not user-disableable.
2. PhishTank — optional, individually toggleable.
3. OpenPhish — optional, individually toggleable.
4. URLhaus (abuse.ch) — optional, individually toggleable.
5. ThreatFox (abuse.ch) — optional, individually toggleable.

Show source name, purpose/type of indicators, source attribution, last successful update, feed status, and the user's on/off state for optional feeds. Do not imply every source supplies identical domain-level data: some feeds provide URLs, hashes, or other indicators. Normalize according to each feed's actual schema and license/terms. Review API terms, rate limits, privacy implications, and commercial-use restrictions before implementation. Google Safe Browsing's product/API terms must be checked; use an appropriate supported integration and do not assume a free API is suitable for every distribution model.

### Protection behavior

- Keep WebView/Chromium Safe Browsing enabled where supported; do not add a user-facing off switch for the mandatory Google Safe Browsing layer.
- Maintain certificate/HTTPS error protection; never silently bypass TLS/certificate errors.
- Provide phishing and malware warnings, safe handling of redirects and suspicious downloads, and clear warnings for dangerous destinations.
- Add practical controls for site permissions (camera, microphone, location, notifications where supported), pop-ups, trackers, cookies, and privacy.
- Distinguish malware/phishing threats from ordinary ads, trackers, and third-party content. Do not block every third-party request indiscriminately.
- Use website-specific exceptions only for narrowly scoped optional privacy filters when appropriate. Do not let a site exception disable the mandatory Safe Browsing layer or override a certificate error.
- Do not provide a single “turn all security off” control.
- Explain when a protection layer is unavailable, stale, or unsupported rather than showing a false “protected” status.

## Threat database, lookup, and updates

### Local storage and fast checks

- Maintain a compact local threat database; keep it separate from browsing history, cookies, passwords, and other personal data.
- Do not retain unnecessary full URLs or personal browsing history as part of threat intelligence.
- Normalize hostnames/URLs safely (including IDN handling, case, trailing dots, public-suffix/subdomain rules, and canonicalization) before matching.
- Deduplicate entries and retain source attribution, indicator type, timestamps/expiry, and only metadata needed for security and diagnostics.
- Use an indexed local lookup (e.g. hash/prefix or another measured compact index) rather than opening/scanning every domain record sequentially for every navigation.
- Perform checks locally and asynchronously where possible so a threat lookup does not add avoidable page-load delay. Escalate a possible hash-prefix match to the source-required full verification step; do not treat a prefix collision as a confirmed threat.
- Check the main destination and relevant redirects/resources according to the supported WebView interception points. Be transparent about WebView limitations.

### 24-hour background update policy

- Threat feeds and the related Smart Protection/Smart Features data must be scheduled for an approximately 24-hour refresh cadence.
- Use Android WorkManager periodic work with a network-connected constraint. Android may defer periodic work; this is best-effort and not an exact-to-the-minute timer.
- **If there is no internet/network, do not start repeated failing download attempts.** Let the network constraint keep the job pending until connectivity is available. Do not run a tight retry loop while offline.
- When connectivity returns, run the pending eligible update. Apply sensible backoff only for transient failures after a real connected attempt.
- If the user disables background operation in Settings, cancel/disable scheduled background updates and other optional background work covered by that switch. Keep foreground browsing security checks active. A clearly labelled manual “Check for updates” action may remain available.
- Add a Settings control such as **Background updates** (On/Off), with a short explanation of what is paused. Persist the user's choice. Default behavior should be conservative and transparent.
- Show last successful update time and whether the database is current, stale, or waiting for internet.

### Safe update transaction

1. Keep the last-known-good database available while fetching.
2. Fetch only changed/delta data when the source supports it; otherwise download that source's current snapshot as required.
3. Validate response format, source identity, integrity/signature/checksum where provided, timestamps, and size limits before applying.
4. Normalize and deduplicate incoming indicators.
5. Merge/apply additions, updates, and explicit removals/expiry according to source semantics. Do not delete old entries merely because a partial response omitted them.
6. Commit via an atomic database transaction or safe snapshot swap.
7. If download, validation, or commit fails, keep using the previous known-good database unchanged.
8. Retain only the current usable dataset plus the minimum rollback/transaction state needed; clean temporary files after successful commit.
9. Avoid re-downloading unchanged entries where the source provides validators, version IDs, ETags, delta feeds, or update tokens.
10. Keep bounded database/cache sizes and enforce source-specific expiry rules. If data is stale, disclose it; do not silently claim full freshness.

## Background operation Settings

Provide a clear Settings option to enable/disable background updates/operation:
- On: schedule eligible periodic updates using network constraints and Android battery/background rules.
- Off: do not schedule optional background feed updates or other explicitly covered optional background jobs.
- Off must not disable foreground threat checks, WebView Safe Browsing, HTTPS/certificate protection, or other core in-session security.
- Explain that Android controls exact execution timing and that updates resume when internet is available.
- Avoid foreground services or constant polling for this feature.

## Performance and privacy guardrails

- Optimize for 4 GB RAM devices without promising unmeasured performance.
- Avoid keeping a full uncompressed feed in memory; use streaming/temporary files and compact indexes where appropriate.
- Bound caches and clear obsolete temporary update artifacts.
- Do not send a user's complete browsing history to threat-feed providers. Use privacy-preserving lookup methods supported by the selected service (e.g. hash-prefix protocols where available).
- No unnecessary analytics/telemetry SDKs, cloud browsing-history sync, duplicate filter engines, or permanent background service.
- Keep security status truthful: distinguish local cached coverage, online verification, stale feeds, and unsupported checks.
- Test performance, battery, offline behavior, update rollback, and false positives. Automated emulator tests do not replace testing on a real 4 GB phone.

## Implementation sequencing

1. Inspect existing Shield classes and current architecture before changing them; preserve useful existing work.
2. Audit current WebView Safe Browsing, website security policy, feed parser, database store, and matcher.
3. Add/verify network-constrained WorkManager scheduling and the Settings background-update toggle.
4. Implement/verify transactional feed updates and last-known-good fallback.
5. Optimize and benchmark local lookup; add tests for normalization, duplicates, source-specific parsing, prefix collisions, stale data, and offline behavior.
6. Integrate the independent top-of-browser Shield panel and agreed navigation/Settings layout without removing existing controls.
7. Run existing tests and CI; report exact commit and CI state. Do not claim physical-device validation until it has actually happened.

## Communication and completion rules

- Be candid about what is planned, changed, built, tested, and physically verified.
- Never claim a GitHub commit, build, test, APK, or device check succeeded without tool evidence.
- Preserve this document as the durable product-decision reference and update it when the user explicitly changes a requirement.


## Daily Shield background updates — implementation milestone

- Background feed updates are opt-in and default Off.
- When enabled, a unique WorkManager periodic task refreshes the existing Shield feeds approximately every 24 hours, with a 24-hour first-run delay, a connected-network constraint, and exponential retry backoff after a connected attempt fails.
- Android may defer execution because of Doze, battery optimization, or unmet constraints; no exact-time guarantee is made.
- Turning the setting Off cancels the unique periodic task. Foreground WebView Safe Browsing, TLS/certificate protection, app-open checks, and manual updates remain available.
- The existing feed parser, per-source validators, bounded download sizes, transactional database replacement, and last-known-good snapshots are reused without changing feed URLs or threat semantics.
- Automated tests verify the opt-in default, scheduling policy/constraints, Settings exposure, and Android runtime enable/disable behavior. Physical-device battery/offline testing remains required.

## Internet Center — agreed implementation boundaries

- Entry point: Settings → Browser Preferences → Internet Center. Do not add a home-screen or bottom-navigation shortcut.
- Quick Test and Full Diagnostics are on-demand and run off the main thread. Use Android's supported `ConnectivityManager`, `NetworkCapabilities`, and `LinkProperties` APIs for local connection details.
- Measure DNS lookup and HTTPS reachability with explicit timeouts. Label the timing as end-to-end DNS/HTTPS reachability; do not claim a pure TLS handshake measurement when the platform request includes DNS and HTTP.
- Do not fabricate throughput, jitter, packet-loss, ISP, or signal values when the platform/service does not expose them.
- Cloudflare's official speed test is opened as a separate supported page. Do not reverse-engineer or rely on undocumented speed.cloudflare.com endpoints; do not assume a public LibreSpeed server is available or authorized.
- Show a privacy disclosure before tests: outbound diagnostic requests reveal the user's public IP to the contacted services. Tests are never run automatically.