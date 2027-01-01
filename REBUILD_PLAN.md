# Browser Hunter v2 — Clean Rebuild Plan

Developer: Abdullah Al Arafat

This branch is the clean-rebuild workstream. The previous branch is preserved as a read-only reference and is not the implementation target.

## Product rules
- App name: Browser Hunter
- Android minSdk: 24; target SDK: current stable target supported by the chosen Android Gradle Plugin (target 34+).
- Kotlin, native XML Views, MVVM, Android System WebView, AndroidX WebKit.
- AMOLED dark UI, one-handed controls, 4 GB RAM device as the primary performance test target.
- No ads, analytics, telemetry, hidden tracking, or unnecessary permissions.
- No fake controls: every visible action must have a working implementation or must be clearly unavailable with an explanation.
- Do not claim Brave-equivalent protection. Report only requests actually blocked by the browser engine.

## Branding and supplied portrait
- Use the user's latest uploaded original portrait as the actual launcher icon source and the home-page / Arafat Shield portrait.
- Do not replace it with an AI-generated mockup, stock photo, illustration, or another person's portrait.
- Preserve the original face and appearance. Only crop/resize and encode into Android launcher asset sizes as technically required.
- Do not create a decorative/illustrated substitute.

## Core architecture
- Native XML Views + Kotlin + MVVM; avoid Compose unless a measured requirement justifies it.
- Android System WebView with AndroidX WebKit feature checks.
- Room for bookmarks/history/site-level protection statistics; DataStore for preferences.
- Keep browser state and UI state separate.
- Background work only when a user-started download or media task requires it.
- Use bounded caches, tab hibernation, and lifecycle-safe WebView cleanup.

## Delivery sequence
1. Audit the inherited source, Gradle configuration, manifest, build workflow, and test coverage.
2. Establish the new XML/MVVM application foundation and dependency baseline.
3. Add the real portrait assets and adaptive launcher icon.
4. Build the homepage, address/search bar, quick dials, bottom navigation, and three-page menu.
5. Implement real navigation, tabs, history, bookmarks, private sessions, and site settings.
6. Implement downloads with queue, pause/resume where supported by the server, retry, cancel, notifications, and recovery.
7. Implement layered ad/tracker protection and Arafat Shield dashboard.
8. Implement advanced tools only where Android WebView APIs support them reliably.
9. Add privacy settings, permission controls, tests, and performance work.
10. Run CI unit tests and APK build; inspect artifacts and report verified results.

## Arafat Shield reporting rules
- Show per-site and global counts for blocked ad requests, tracker requests, pop-ups, and redirects as separate categories.
- Show the actual blocked host/domain and rule source where available.
- Distinguish unique blocked domains from total blocked requests.
- Estimate saved data only when response sizes are known; otherwise label it unavailable rather than inventing a value.
- Store statistics locally. Do not upload browsing history or visited URLs.
- Provide per-site protection controls and a site allowlist.
- Use filter lists only after checking license, update source, size, and parsing compatibility. Updates must be bounded and fail safely offline.

## Engineering constraints
- WebView interception is incomplete by design: do not claim visibility into every request or block every script/redirect.
- Do not globally disable JavaScript APIs such as eval; avoid breaking normal websites.
- Document-start scripts, proxy features, safe browsing, and force-dark behavior must be guarded by WebViewFeature checks.
- DoH must be implemented at a network layer that actually controls DNS; do not label a UI toggle as DoH if WebView traffic bypasses it.
- Background media and PiP are best-effort, subject to Android lifecycle, website behavior, and platform restrictions.
- Userscripts and element hiding must be isolated, opt-in, and restricted to user-approved site patterns.
- Never embed API keys, signing credentials, or private tokens in source code.

## Quality gates
- Every visible button has a defined action and a test.
- Unit tests for URL normalization, ad rules, statistics, settings, and download state transitions.
- Instrumented/manual test checklist for navigation, tabs, private session isolation, download controls, shield dashboard, permissions, and lifecycle.
- Build failures must be diagnosed from logs before any retry.
- APK size is optimized after functionality; a sub-3 MB total APK is a stretch goal, not a promise.
