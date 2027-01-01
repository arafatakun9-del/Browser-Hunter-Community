# Browser Hunter

> **প্রজেক্টের নাম:** Browser Hunter।
>
> **চেনার নাম / Start phrase:** ব্যবহারকারী নতুন চ্যাটে “Browser Hunter”, “Browser Hunter Master Project”, “Master Project” বা “আমার Browser Hunter প্রজেক্ট” বললে এই একই বিদ্যমান Browser Hunter project এবং এই Project Master নথিকেই বুঝতে হবে। নথিটি খুঁজে সম্পূর্ণ পড়ে এখানকার নির্দেশনা মেনে কাজ শুরু করতে হবে।
>
> **নতুন চ্যাটের জন্য বাধ্যতামূলক নির্দেশ:** ব্যবহারকারীকে আবার লিংক, কোড, পুরোনো কাজের বিবরণ বা নির্দেশনা দিতে বলবে না। প্রথমে এই repository-তে `PROJECT_MASTER.md` খুঁজে সম্পূর্ণ পড়বে; তারপর বর্তমান branch, latest commit, Pull Request এবং GitHub Actions যাচাই করবে। এরপর সর্বশেষ বাস্তব অবস্থান থেকে কাজ চালাবে—নতুন করে project বানাবে না।
>
> স্থায়ী প্রজেক্ট নির্দেশিকা। নতুন চ্যাটে কাজ শুরু করার আগে এই ফাইল এবং GitHub-এর সর্বশেষ branch/commit/Actions অবস্থা পড়ে নিতে হবে। এই ফাইলের কোনো তথ্য পুরোনো হলে GitHub-এর বর্তমান কোড, commit ও CI-কে অগ্রাধিকার দিতে হবে।
>
> সর্বশেষ নথি আপডেট: 2026-12-22 (বাংলাদেশ সময়)
> সক্রিয় কাজের branch: `arafat/browser-hunter-v3`
> Repository: https://github.com/arafatakun9-del/My-new-project-of-browser
> Pull Request: https://github.com/arafatakun9-del/My-new-project-of-browser/pull/4

---

## 1. প্রজেক্টের পরিচয় ও মূল নিয়ম

- App name: **Browser Hunter**
- Developer / product identity: Abdullah Al Arafat
- Android application ID / package: `com.am.arafat.browserhunter`
- প্রযুক্তি: Native Android, Kotlin + XML, Android WebView (Chromium-based engine)
- বর্তমান লক্ষ্য: ৪ GB RAM-যুক্ত সাধারণ Android ফোনেও দ্রুত, হালকা, স্থিতিশীল ও নিরাপদ browser।
- উদাহরণ target device: Realme C71 (এখনো বাস্তব ডিভাইসে যাচাই হয়নি)।

### সবচেয়ে গুরুত্বপূর্ণ continuity rule

1. এটি **আগের থেকেই থাকা Browser Hunter project**। কখনো নতুন project বানিয়ে বা শূন্য থেকে rewrite করে কাজ শুরু করা যাবে না।
2. বিদ্যমান repository, source code, architecture, features, tests, workflows, commits ও history সংরক্ষণ করতে হবে।
3. কোনো ফিচার সরানো, rename করা, callback বদলানো বা আচরণ পরিবর্তন করার আগে তার প্রভাব বুঝতে হবে।
4. Java-তে rewrite করা যাবে না; বর্তমান Kotlin + XML architecture বজায় রাখতে হবে।
5. Launcher icon অপরিবর্তিত রাখতে হবে।
6. কোনো build/test বাস্তবে যাচাই না করে সফল, সম্পন্ন বা crash-free বলা যাবে না।
7. Build success মানেই পুরো app perfect, fully secure বা real-device validated নয়—এ কথা সবসময় পরিষ্কার রাখতে হবে।

## 2. ব্যবহারকারীর কাজের ধরন ও যোগাযোগের নিয়ম

ব্যবহারকারী coding জানেন না; implementation, repository inspection, code edits, commits, build monitoring ও test failure analysis সহকারীকে নিজে করতে হবে। ব্যাখ্যা সহজ, পরিষ্কার বাংলায় দিতে হবে।

- ব্যবহারকারী সাধারণত বলেন “তোমার মতো করে এগিয়ে যাও”; প্রয়োজনীয় ছোটখাটো engineering decision সহকারী নিতে পারবে, কিন্তু মূল product requirements বদলাবে না।
- কাজ করার আগে GitHub-এর বর্তমান অবস্থা পরীক্ষা করতে হবে। পুরোনো chat summary-কে live repository state ধরে নেওয়া যাবে না।
- একসঙ্গে অনেক অযাচাইকৃত পরিবর্তন না করে ছোট, যৌক্তিক, testable ধাপে কাজ করতে হবে।
- প্রতিটি কাজের পরে কী বদলেছে, কেন বদলেছে, কোন পরীক্ষা হয়েছে, কোনটি বাকি—সংক্ষেপে জানাতে হবে।
- ব্যবহারকারী progress percentage চাইলে workflow-এর বাস্তব ধাপের ভিত্তিতে আনুমানিক শতাংশ দিতে হবে এবং স্পষ্ট করতে হবে এটি GitHub-এর official progress percentage নয়।
- ব্যবহারকারী বিরক্ত হলেও শান্ত, সরাসরি ও সম্মানজনকভাবে উত্তর দিতে হবে; গালির জবাব গালি দিয়ে দেওয়া যাবে না।
- ব্যবহারকারীকে একই তথ্য বারবার বলতে বাধ্য করা যাবে না। এই নথি, repo ও আগের সিদ্ধান্ত দেখে নিতে হবে।

## 3. Brand, portrait ও visual identity

### ARAFAT THE HUNTER / security identity

- Security brand name: **ARAFAT THE HUNTER**।
- Existing Arafat Shield logo/identity-র জায়গায় custom hyena mascot ও এই branding ব্যবহার করার লক্ষ্য।
- এটি শুধু visual rename নয়; existing Shield/security behavior অক্ষত রাখতে হবে।
- Launcher icon বদলানো যাবে না।

### User portrait

- ব্যবহারকারীর সরবরাহ করা একই portrait app-এর ভেতরে circular avatar হিসেবে ব্যবহার করতে হবে।
- Portrait/face retouch, reshape, recolor বা AI modification করা যাবে না।
- Launcher icon ও app-এর wallpaper আলাদা বিষয়; wallpaper কখনো portrait বা launcher icon-কে replace করবে না।

## 4. Wallpaper ও Glassmorphism-এর নির্দিষ্ট চাহিদা

### Wallpaper selection ও persistence

- ব্যবহারকারী ফোনের Gallery/Photo Picker থেকে যেকোনো ছবি বেছে নিতে পারবেন।
- Android Photo Picker অথবা `ACTION_OPEN_DOCUMENT` ব্যবহার করতে হবে।
- প্রয়োজন হলে persistable URI permission নিতে হবে।
- অপ্রয়োজনীয় broad storage permission যোগ করা যাবে না।
- নির্বাচিত wallpaper app বন্ধ/খোলার পরও থাকবে।
- Wallpaper কেবল app chrome/UI surface-এ প্রযোজ্য; webpage-এর নিজস্ব background/content পরিবর্তন করা যাবে না।

### Visual treatment ও controls

- নির্বাচিত wallpaper-এ blur এবং dark translucent overlay থাকবে।
- Blur control: ০–১০০%।
- Dark overlay control: ০–৮০%।
- Slider-এর প্রদর্শিত percentage ও সংরক্ষিত/internal alpha value সঠিকভাবে map হতে হবে।
- আগের version-এ সংরক্ষিত preference থাকলে migration/backward compatibility বজায় রাখতে হবে।
- Wallpaper-এর রং থেকে dynamic accent/palette তৈরি হবে।
- Wallpaper না থাকলে existing/default background স্বাভাবিকভাবে কাজ করবে।

### Glassmorphism coverage

Premium, minimal, readable frosted-glass style ধাপে ধাপে app-wide প্রয়োগ করতে হবে:
- Home screen
- Browser controls / address bar area
- Bottom navigation
- Tabs UI
- Settings panel
- Browser Preferences page
- Arafat Shield UI (এর security behavior অপরিবর্তিত রেখে)
- Dialogs, bottom sheets, menus এবং সংশ্লিষ্ট app-owned surfaces

কোনো webpage-এর DOM/CSS বা webpage background-এ app wallpaper/Glassmorphism inject করা যাবে না।

### 4 GB RAM optimization

- Wallpaper bitmap decode করার সময় downsample করতে হবে।
- Blurred image/cache পুনর্ব্যবহার করতে হবে।
- প্রতিটি card/view-তে আলাদা করে expensive blur operation চালানো যাবে না।
- Native blur সমর্থিত হলে ব্যবহার; পুরোনো Android-এ lightweight fallback।
- অপ্রয়োজনীয় bitmap allocation, repeated decoding, memory leak ও heavy animation এড়াতে হবে।
- UI responsiveness, scrolling ও battery/network impact বিবেচনায় রাখতে হবে।

## 5. Navigation ও menu — সর্বশেষ user decisions

### Bottom navigation-এ চারটি compact button

1. Back
2. Forward
3. Home
4. Settings (gear icon)

- Bottom bar-এ Tabs button থাকবে না।
- Bottom bar-এ dedicated Refresh button থাকবে না।
- Old Menu panel-কে Settings নামে দেখাতে হবে; পুরোনো Menu-এর সব option রাখতে হবে।
- Tabs option Settings panel-এর ভেতরে থাকবে।
- Refresh/Stop action Settings panel-এ থাকবে।
- Existing actual browser Settings page/options-ও অক্ষত রাখতে হবে; Settings panel-এর ওই entry-টির provisional label **Browser Preferences**।
- Settings/menu panel ছোট screen-এ কেটে গেলে চলবে না; প্রয়োজন হলে scroll করবে।

### Arafat Shield-এর অবস্থান

- Arafat Shield Settings panel-এ সরানো যাবে না।
- এটি address bar/current website identity-র কাছে independent per-website security control হিসেবে থাকবে (Brave Shields-এর মতো)।
- Shield-এর existing protection logic ও state behavior অক্ষত রাখতে হবে।

### Refresh behavior

- Webpage-এর উপরে থাকলে downward pull gesture দিয়ে refresh করার ব্যবস্থা লক্ষ্য।
- Gesture কেবল WebView `scrollY == 0` এবং উপযুক্ত downward gesture-এ কাজ করবে; website-এর স্বাভাবিক scrolling hijack করা যাবে না।
- Page loading-এর সময় progress indicator দেখাতে হবে।
- Settings panel-এ Refresh/Stop থাকবে।
- Bottom navigation-এ Refresh button থাকবে না।

## 6. বিদ্যমান Browser Hunter capabilities — সংরক্ষণ করতে হবে

বর্তমান project-এ আগে থেকেই থাকা feature-গুলো inspect করে বজায় রাখতে হবে; এগুলোকে নতুন করে বানানোর অজুহাতে বাদ দেওয়া যাবে না। পরিচিত feature set:
- Multi-tab browsing
- Privacy / Ghost Mode
- Downloads
- Desktop mode
- Picture-in-Picture (PiP)
- Background playback
- Arafat Shield / website security controls
- Existing browser settings and homepage behavior
- Existing tests and GitHub Actions workflows

কোনো feature-এর বর্তমান বাস্তব implementation অজানা হলে code দেখে নিশ্চিত হতে হবে; শুধু এই তালিকার ভিত্তিতে “সম্পূর্ণ কাজ করছে” বলা যাবে না।

## 7. Current verified repository checkpoint

### Repository / branch

- Repository: `arafatakun9-del/My-new-project-of-browser`
- Active branch: `arafat/browser-hunter-v3`
- PR: #4 — https://github.com/arafatakun9-del/My-new-project-of-browser/pull/4
- Branch head at this document creation: `b8a5160bf09760af867810081ba6d630d26d9ce7`
- Commit title: `fix: show wallpaper overlay as an actual percentage`

### Latest commit work

Commit `b8a5160bf09760af867810081ba6d630d26d9ce7`:
- Renamed Settings item to “App wallpaper & appearance”.
- Overlay slider user-facing range corrected to ০–৮০%।
- Added `WallpaperSettings.kt` for conversion between percentage and Android alpha.
- Reads old stored alpha values and converts them to displayed percent.
- Writes selected percentage as alpha.
- Added Unit Test coverage for 0%, 44%, 80%, legacy values and clamping.
- This is a focused wallpaper setting correction; it does **not** mean full app-wide Glassmorphism implementation is complete.

### Latest CI history verified at 2026-12-22 checkpoint

Successful:
- Push run #43: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/50848916330
- PR run #44: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/50848930837
- Push run #49: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/50870956819
- PR run #50: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/50870971118

For #49/#50, verified successful steps included:
- Compile and run all Robolectric/unit tests
- Enable KVM for Android Emulator
- Run Android 16 (API 36) instrumentation/UI tests
- Assemble debug APK
- Upload unit test reports
- Upload Android instrumentation reports
- Upload debug APK

Failed historical runs:
- #45/#46 (commit `7f67401...`): stale test expectation after navigation change; old test referenced removed `tabsButton` and menu count was outdated.
- #47/#48 (commit `38eb797...`): another test still referenced removed `R.id.tabsButton` in `BrowserHunterDeviceTest.java`.
- Fix in commit `d1d46849ad8de2c83114fca4f3f33906edfb6f56`: instrumentation test now opens menu/settings and selects Tabs. #49/#50 passed.

### Current runs at checkpoint (must re-check before relying on this)

- Push #51: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/50875886161
- PR #52: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/50875901180
- Both use commit `b8a5160...`.
- At last direct inspection, both were `in_progress`.
- Unit tests passed in both.
- Emulator setup passed in both.
- Android 16 (API 36) instrumentation/UI tests were still `in_progress`.
- APK assembly and artifact uploads were still pending.
- Do not report these as passed until the latest Actions results confirm it.

### Why two builds appear

Workflow `.github/workflows/browser-hunter-v3-ci.yml` now runs the full CI on Pull Request events targeting `arafat/browser-hunter-recovery` or `main`. A push to the active branch updates PR #4 and triggers that single PR run. The duplicate Push-triggered full run has been removed. `workflow_dispatch` remains available for manual verification when no PR is open. Concurrency cancels an obsolete in-flight run when a newer commit arrives on the same PR.

## 8. Mandatory engineering workflow for every next task

### Before editing

1. Read this file.
2. Fetch current branch head and latest commit; do not assume checkpoint SHA is still current.
3. Fetch latest Actions runs and determine whether any run is still active.
4. If a build is running, normally wait for its outcome before pushing another code change. If a documentation-only commit is necessary, consider whether it will trigger duplicate CI and avoid interrupting/overlapping active verification.
5. Inspect the exact source files, layouts, resources, tests and workflow relevant to the requested task.
6. Search for all references to affected IDs, method names, preference keys, menu labels and callbacks.

### While editing

1. Preserve architecture and unrelated features.
2. Make small focused changes.
3. Update tests when behavior or UI structure changes.
4. When moving/renaming a control, search both unit tests and instrumentation/UI tests for old IDs and expectations.
5. Check XML IDs against Kotlin/Java references.
6. Check menu item counts, indices, accessibility labels and click paths.
7. Preserve existing callbacks and security behavior.
8. Avoid speculative broad refactors.

### Before committing

1. Inspect complete diff.
2. Check for stale references, missing resources, incorrect imports, malformed XML/Kotlin/Java, preference migration problems and unintended changes.
3. Confirm branch head has not moved; use latest parent/tree when creating Git commits.
4. Commit with a descriptive message.
5. Push only to the active feature branch unless user explicitly approves another destination.
6. Verify the commit SHA and confirm expected Actions runs were created.

### After committing: build and failure handling

1. Monitor the single Pull Request CI run for the exact head SHA. A duplicate Push run is no longer expected.
2. Inspect job steps, not just overall run badge.
3. If failed, fetch failed job logs and identify exact root cause before editing.
4. Do not guess that a failure is due to emulator memory/disk if logs show a compile/test assertion issue.
5. Inspect all affected tests before fixing.
6. Commit a targeted correction and verify new runs.
7. Do not call a build successful until:
   - Unit/Robolectric tests pass.
   - Android instrumentation/UI tests pass.
   - Debug APK assembly passes.
   - Expected artifacts/reports upload successfully.
8. If a test is skipped or unavailable, state that clearly.

## 9. Required testing strategy (beyond build success)

Progressively expand coverage for:
- Kotlin/Java compile and resource/XML validation
- Unit tests and Robolectric tests
- Android instrumentation/UI tests
- Navigation and menu routes
- Tabs creation, switching, closing and state restoration
- Back/Forward/Home/Refresh/Stop behavior
- Wallpaper picker, URI persistence, blur/overlay sliders, reset and app restart
- Dynamic palette and contrast/readability
- Shield behavior and per-site state
- Ghost Mode/privacy and data retention
- Downloads and permissions
- Desktop mode
- PiP and background playback
- Dialogs, bottom sheets, short screens and responsive layouts
- Accessibility labels, touch target sizes and text scaling
- Crash/stability and lifecycle handling
- Memory/bitmap/cache behavior on 4 GB devices
- Battery/network impact and site compatibility

**Real-device status:** No physical 4 GB Android device validation has yet been confirmed. Android Emulator CI is not a substitute for testing on the user's phone. Do not claim real-world performance or security validation until performed.

Security claims must be measured and limited; never call the browser “fully secure” without independent evidence and a clear threat model.

## 10. Future roadmap (not permission to skip current priorities)

### Current priority

Complete wallpaper settings correctness, then implement and test wallpaper-backed Glassmorphism consistently across app-owned UI surfaces while retaining all existing features.

### Later Chromium engine exploration

User has a long-term ambition for Browser Hunter to become a stronger Chrome-like alternative using Chromium. Do not switch engine immediately.
- Finish and stabilize the current WebView app first.
- Explore Chromium in a separate branch/project after architecture and resources are assessed.
- Keep app UI, security and download modules as engine-independent as practical.
- Chromium builds require substantial build machine resources; do not promise build feasibility on the user's phone.
- Plan security updates, sandbox/isolation, patch cadence, compatibility and audits.
- Do not replace the existing working app with an unverified Chromium experiment.

### Later integrated download manager

Long-term goal: integrated advanced download manager, potentially with supported-site media downloads, quality selection, queues, pause/resume and Android share-intent support.
- Keep it modular and as engine-independent as practical.
- Respect DRM, copyright, site terms and legal restrictions; do not promise downloads from every site.
- Not the immediate priority unless user changes priority.

## 11. How to start in a new chat

যদি ব্যবহারকারী শুধু **“Browser Hunter”**, **“Master Project”**, **“Browser Hunter Master Project”** বা **“আমার মাস্টার প্রজেক্ট”** বলেন, সেটিকে এই বিদ্যমান project-এ ফিরে আসার নির্দেশ হিসেবে ধরতে হবে।

1. এই repository খুলে `PROJECT_MASTER.md` খুঁজে বের করো এবং সম্পূর্ণ পড়ো।
2. ব্যবহারকারীকে আবার project-এর নাম, repository link, branch, requirements বা আগের কাজের বিবরণ জিজ্ঞেস করবে না—এই নথিতে দেওয়া তথ্য দিয়ে শুরু করো।
3. বর্তমান branch head, latest commit, PR #4 এবং সর্বশেষ GitHub Actions runs যাচাই করো।
4. এই নথির checkpoint পুরোনো হলে live repository state-কে সত্য ধরে নাও এবং প্রয়োজন হলে এই handover আপডেট করো।
5. সর্বশেষ বাস্তব অবস্থান থেকে কাজ চালাও; নতুন project বানাবে না, পুরোনো project rewrite করবে না।
6. ব্যবহারকারী শুধু project-এর নাম বললে তাকে আবার বড় prompt লিখতে বলবে না। যাচাই শেষে সংক্ষেপে সর্বশেষ অবস্থা ও পরবর্তী কাজ জানিয়ে কাজ শুরু করো।
7. কেবল কোনো অপরিহার্য product decision অনুপস্থিত থাকলে প্রশ্ন করবে; অন্যথায় নথির নির্দেশনা মেনে নিজে সিদ্ধান্ত নিয়ে এগোবে।

## 12. Update discipline for this document

After each meaningful milestone, update:
- Current branch head SHA and commit title
- Completed feature/task
- Files changed and tests added/updated
- Latest Push/PR run numbers, status and conclusions
- Known failures and root causes
- Remaining work and next exact task
- Real-device validation status

Do not rewrite history or erase old failure lessons. Keep concise historical notes where they help prevent repeating mistakes.


## 9A. বাধ্যতামূলক Quality Gate, Test Matrix ও ভুল পুনরাবৃত্তি-নিষেধ

এই অংশটি প্রতিটি code change-এর জন্য বাধ্যতামূলক। শুধু APK build হওয়া বা একটি CI badge সবুজ হওয়া মানেই Browser Hunter সম্পূর্ণ ঠিক, নিরাপদ বা বাস্তব ফোনে যাচাইকৃত—এমন নয়।

### A. প্রতিটি পরিবর্তনের আগে/পরে বাধ্যতামূলক নিয়ম

1. **Live state first:** কাজের আগে branch head, PR #4, latest commit এবং latest Pull Request Actions—সব live GitHub থেকে যাচাই করো। এই নথির SHA বা পুরোনো chat-কে বর্তমান ধরে নিও না।
2. **Change impact map:** যে ID, layout, menu, preference key, callback, class বা behavior বদলাবে, তার সব Kotlin, Java, XML, resource, unit test, Robolectric test এবং instrumentation/UI test reference search করো।
3. **Grouped delivery:** ব্যবহারকারীর চাওয়া অনুযায়ী সম্পর্কিত feature-গুলো যথেষ্ট বড়, যৌক্তিক batch-এ একসঙ্গে সম্পন্ন করো; অকারণে tiny commit নয়। তবে unrelated refactor, অনুমানভিত্তিক change, বা review/test অসম্ভব করে এমন এলোমেলো mega-change নয়।
4. **Test with the change:** behavior/UI বদলালে সংশ্লিষ্ট test একই change-এ update/add করো। শুধু production code বদলে test পুরোনো রেখে commit নয়।
5. **Diff audit:** commit-এর আগে সম্পূর্ণ diff, whitespace, imports, resource IDs, XML validity, preference migration, accidental deletions এবং unrelated file changes পরীক্ষা করো।
6. **No racing commits:** CI চলার সময় সাধারণত আরেকটি code/doc commit push কোরো না। আগে বর্তমান SHA-র একক PR run শেষ করো; জরুরি হলে কারণ লিখে তারপর করো।
7. **Root-cause only:** failure হলে exact failed step, test name, assertion/stack trace এবং job log পড়ো। প্রমাণ ছাড়া emulator, disk, cache বা network-কে দায়ী করে code change নয়।
8. **Re-verify exact SHA:** fix commit-এর পর নতুন PR run-টি একই নতুন SHA-র কি না যাচাই করো; আগের SHA-র green run নতুন code-কে certify করে না।
9. **Honest reporting:** pass, fail, skipped, pending এবং not tested আলাদা করে বলো। Emulator CI-কে physical-device test বলা যাবে না; security test না করে “fully secure” বলা যাবে না।

### B. প্রতিটি milestone-এ প্রয়োজনীয় পরীক্ষার তালিকা

- **Build / static validation:** Kotlin ও Java compile, Android resources, XML/layout/resource linking, manifest, Gradle configuration, debug APK assembly।
- **Unit tests:** utility, state, preference conversion/migration, validation, edge cases, null/empty/invalid input, boundary values।
- **Robolectric:** Android-dependent logic, Context/resources/preferences, bitmap/palette behavior এবং API configuration compatibility।
- **Instrumentation / UI tests:** বাস্তব Android runtime-এ screen launch, view visibility, click/touch, text, dialogs, settings panel, screen rotation/lifecycle যেখানে প্রযোজ্য।
- **Navigation regression:** Back, Forward, Home, Settings; Tabs open/switch/close/restore; Refresh/Stop; menu item count/order/label/click route; Shield address bar-এর পাশে independent থাকে কি না।
- **Existing-feature regression:** multi-tab, Ghost/Privacy Mode, downloads, desktop mode, PiP, background playback, homepage ও browser preferences—যা আগে ছিল তা যেন না ভাঙে।
- **Wallpaper & appearance:** gallery/photo picker, URI permission ও persistence, restart-এর পর wallpaper, clear/reset, blur 0–100%, overlay 0–80%, percentage-alpha mapping, legacy preference migration, dynamic palette, text contrast/readability।
- **Security:** WebView safe browsing/configuration, TLS/error handling, mixed content policy, file/content access, JavaScript bridge exposure, intent/deep-link validation, download destination/permission, per-site Shield state, malicious/untrusted page handling। প্রতিটি পরীক্ষার scope লিখবে; যা পরীক্ষা করা হয়নি তা claim করবে না।
- **Privacy:** Ghost Mode-এ browsing data/history/cookies/cache/download behavior-এর নির্ধারিত policy, app restart-এর পর data retention, clear browsing data, permission minimization, wallpaper URI/data handling।
- **Performance & memory:** 4 GB RAM লক্ষ্য ফোনে cold/warm start, tab switching, long-page scrolling, large wallpaper decode, bitmap/cache reuse, repeated open/close, memory growth/leak/ANR/OOM পর্যবেক্ষণ।
- **Stability & lifecycle:** crash, ANR, process death, background/foreground, activity recreation, network loss/recovery, WebView renderer loss/recovery, repeated actions।
- **Compatibility:** min/target SDK ও supported Android versions, API 36 emulator, ছোট/বড় screen, portrait/landscape, system font scaling, বিভিন্ন WebView/Chromium version এবং representative websites।
- **Accessibility & responsive UI:** content descriptions, meaningful labels, touch target, contrast, font scaling, keyboard/focus where relevant, short-screen scrolling, clipped/overlapping controls।
- **Network & battery:** slow/unstable network, offline state, reload/retry, unnecessary background requests, prolonged browsing battery/CPU impact।
- **Artifact/reports:** unit-test report, instrumentation report এবং debug APK—তিনটির upload ও availability যাচাই।

প্রতিটি feature-এর জন্য উপযুক্ত test না থাকলে test যোগ করতে হবে। সব category এক commit-এ পরীক্ষা করা বাধ্যতামূলক নয়; কিন্তু feature risk অনুযায়ী test plan তৈরি করে পর্যায়ক্রমে পূরণ করতে হবে। Release candidate-এর আগে পূর্ণ regression matrix চালাতে হবে।

### C. অতীতে পাওয়া নির্দিষ্ট ভুল ও পুনরাবৃত্তি নিষিদ্ধ

1. **Robolectric API mismatch:** Robolectric 4.14.1 API 36 নির্বাচন করতে গিয়ে `DefaultSdkPicker` / `IllegalArgumentException`-এ ব্যর্থ হয়েছিল। সমাধান: সংশ্লিষ্ট Robolectric bitmap test-কে API 35-এ pin করা; Android 16/API 36 instrumentation test ও target SDK 36 অপরিবর্তিত রাখা। ভবিষ্যতে test framework-এর supported API যাচাই না করে SDK annotation বদলানো যাবে না।
2. **Navigation refactor-এর পর stale test ID:** bottom navigation থেকে Tabs সরানোর পর পুরোনো `R.id.tabsButton` reference `AppFunctionalityTest.java`-এ রয়ে যায়; menu count-ও 9 ধরে ছিল, যেখানে নতুন menu structure অনুযায়ী 11 হওয়া দরকার ছিল। ফলে Push #45 ও PR #46 ব্যর্থ হয়।
3. **একটি test ঠিক করে অন্য test বাদ:** পরের commit `38eb797...` unit test ঠিক করলেও `BrowserHunterDeviceTest.java:139`-এ পুরোনো `R.id.tabsButton` থেকে যায়; Push #47 ও PR #48 আবার ব্যর্থ হয়। অর্থাৎ শুধু প্রথম পাওয়া reference ঠিক করলেই হবে না—পুরো repo-তে global search করতে হবে।
4. **সঠিক navigation regression fix:** `d1d46849...`-এ instrumentation test-কে Settings/menu খুলে “Tabs” নির্বাচন করতে বদলানো হয়। এরপর Push #49 ও PR #50 সফল হয়। UI route বদলালে test-ও নতুন user journey অনুসরণ করবে।
5. **Overlay percentage বনাম Android alpha:** user-facing overlay slider-এর percentage এবং Android-এর internal alpha এক জিনিস নয়। `b8a5160...`-এ conversion helper, legacy value handling, clamping ও 0/44/80% test যোগ করা হয়। ভবিষ্যতে UI percentage-কে সরাসরি alpha হিসেবে ধরে নেওয়া যাবে না; conversion এবং backward compatibility test আবশ্যক।
6. **Duplicate CI run কমানো:** আগে একই commit-এর জন্য Push ও PR event-এ দুটি পূর্ণ workflow চলত। এখন open PR-এর branch push-কে একটিমাত্র PR workflow যাচাই করে; obsolete in-flight run cancel হয়। PR বন্ধ থাকলে manual workflow_dispatch দিয়ে যাচাই করতে হবে.
7. **অতিরিক্ত documentation commit-এর CI overlap:** handover document-এর একাধিক পরপর update-ও একই workflow trigger করেছে এবং পুরোনো run pending/in-progress থাকা অবস্থায় নতুন run তৈরি হয়েছে। জরুরি নয় এমন doc update একত্রে করে, চলমান CI শেষ হওয়ার পর একবার commit করতে হবে।

**যা কখনো করা যাবে না:** stale test ID রেখে commit; menu count/label/click route না মিলিয়ে UI change; শুধু unit test চালিয়ে UI change pass বলা; failed job log না পড়ে আন্দাজে fix; পুরোনো SHA-র green result দিয়ে নতুন SHA pass ঘোষণা; failing test delete/skip করে failure লুকানো; existing feature বাদ দিয়ে test সহজ করা; emulator result-কে real-device result বলা; সীমিত test-কে পূর্ণ security audit বলা।

### D. CI-তে “সম্পূর্ণ সফল” বলার ন্যূনতম শর্ত

একটি নির্দিষ্ট commit SHA-র জন্য প্রাসঙ্গিক সব বাধ্যতামূলক job-এ compile/build, unit/Robolectric, Android instrumentation/UI, debug APK assembly এবং প্রত্যাশিত report/APK artifact upload সফল হতে হবে। কোনো ধাপ skipped, cancelled, pending বা unavailable হলে সেটি স্পষ্টভাবে জানাতে হবে। PR CI run-এর ফল এবং সুনির্দিষ্ট SHA উল্লেখ করতে হবে। CI pass হলেও physical 4 GB phone validation, broad compatibility, battery/performance এবং independent security review আলাদা কাজ হিসেবে থাকবে।


---

**Core principle:** Browser Hunter is an ongoing existing product. Preserve the user's original intent, existing code and working features; make careful incremental changes; verify every change; keep the handover current so a new chat can continue without losing project continuity.

## 13. Latest milestone — wallpaper rendering and glass surfaces

- Previous verified parent SHA: `24738e5827ce3606452268dbd5d1a0e9e4088935`; Push run #65 and PR run #66 both completed successfully.
- This grouped batch adds background-thread wallpaper decode, palette extraction and blur; bounded decode sampling; a small processed-image cache keyed by URI and blur level; stale-task invalidation on reset/activity destruction; and cache trimming under memory pressure.
- Glass surfaces are extended to the app header, Shield capsule, bottom navigation and all AlertDialogs (including Settings, tabs, wallpaper controls and modal panels). The browser's webpage content and launcher icon remain unchanged.
- Wallpaper selection continues through the system document picker with persistable URI permission; no broad storage permission is added.
- CI now uses one PR-triggered full workflow per updated PR commit; duplicate Push-triggered runs are removed. Obsolete in-flight runs are cancelled. Manual workflow dispatch remains available.
- Research basis: Android Photo Picker and persistable URI guidance, bitmap memory guidance, RenderEffect API limits, Palette guidance, Material 3 surface separation and accessibility contrast. This implementation uses a pre-blurred wallpaper plus translucent surfaces for cross-version compatibility; it does not claim real-time backdrop blur on every Android version.
- Added tests for decode sampling bounds and wallpaper cache key/blur-level behavior. CI and physical-device verification are pending for this commit.


## 14. CI failure lesson — Build #67 resource linking

- Failed SHA: `457e4e5b17e597757a2282fa4eb0e825b9b1ae61`; PR run #67: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/50889916230
- Exact failure: `app:processDebugResources` / AAPT2 resource linking rejected `android:windowDimAmount` in `BrowserHunterDialogTheme`: `style attribute 'android:attr/windowDimAmount' not found`.
- Root cause: an unsupported/misnamed Android theme XML attribute was used. The official Android `R.attr` reference documents `backgroundDimAmount` as the default dim amount for dialogs/menus. Runtime `Window.setDimAmount(float)` is a separate API; do not confuse its method name with an XML theme attribute.
- Correction: replace `android:windowDimAmount` with the documented `android:backgroundDimAmount`, retaining the intended 0.56 dim value. No unrelated code or SDK changes.
- Mandatory prevention: verify every Android XML theme attribute against the Android API reference (and the project's compileSdk) before adding it; run resource linking / `processDebugResources` before declaring the UI batch ready. A source-code research pass must confirm the exact symbol and its correct context, not just a similar API name.
- Build #67 failed before unit tests, emulator tests or APK assembly; those checks did not run and must be rerun on the correction SHA.


## 15. CI-verified milestone — opt-in daily Shield background updates

- Verified parent commit: `eb1a7678c132a9be5a7c0a4b67d18338f7fbbc1c`; PR Build #68 completed successfully.
- Build #68 passed all primary workflow steps: JDK/Gradle setup, disk checks, all Robolectric/unit tests, Android 16/API 36 instrumentation/UI tests, debug APK assembly, and all three artifact uploads (unit reports, instrumentation reports, APK). This is emulator/CI validation, not physical-device validation.
- Next grouped implementation adds an opt-in 24-hour Shield feed refresh using the already-present WorkManager 2.10.0 dependency. The request is unique, network-constrained, delayed for 24 hours on first opt-in, and uses exponential retry backoff. Android may defer the exact execution time for battery/Doze constraints.
- Background updates default Off. Turning them off cancels the unique periodic work; foreground Safe Browsing, TLS protection, app-open updates, and user-triggered updates remain active.
- Existing feed transaction, size limits, source validators, and last-known-good database behavior are reused; no feed format or source URL is changed.
- Tests are added for opt-in default, daily cadence/backoff policy, connected-network constraint, Settings entry, and Android runtime enable/disable/cancellation behavior. CI for this new batch is pending until its commit runs.
- Official implementation basis: Android WorkManager periodic requests, network constraints, unique periodic work, and WorkManager testing APIs. The 24-hour cadence is approximate; this is not an exact-time alarm.


## 16. CI failure lesson — Build #69 WorkManager API test

- Failed commit: `e3999dabc970dd31c8f2c9abae4f237e6940572b`; PR Build #69: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/50959125376.
- Exact compiler failure: `BackgroundUpdateSchedulerTest.kt:21:53 Unresolved reference: constraints`. The test incorrectly read `PeriodicWorkRequest.constraints`; WorkManager exposes configured constraints through the persisted `WorkInfo.constraints` API (available since WorkManager 2.9.0), not through `WorkRequest`.
- The production scheduler compiled; the unit-test source compilation failed. Therefore no unit tests, Android 16 instrumentation tests, or APK assembly ran in Build #69.
- Correction: keep the pure unit test limited to properties actually exposed by the request, and verify the real enqueued job through WorkManager's public `WorkInfo` API in the Android instrumentation test: default-Off preference, ENQUEUED state, CONNECTED network constraint, 24-hour repeat interval, 24-hour first-run delay, stable tag, worker class, unique-work idempotency, and cancellation when disabled.
- API basis: WorkManager 2.10.0 is already the app dependency. The AndroidX API reference documents `WorkInfo.constraints`, `initialDelayMillis`, and `periodicityInfo` from 2.9.0 onward. See https://developer.android.com/reference/kotlin/androidx/work/WorkInfo and https://developer.android.com/reference/androidx/work/WorkInfo.PeriodicityInfo.
- This correction is not considered verified until the full CI workflow passes on its new commit. No tests are weakened or skipped.


## 17. CI failure lesson — Build #71 missing WorkManager test artifact

- Build #71 commit: `8d33bf25f6083b3c574d2aa87792b41248010eca`; run: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/50961723209.
- Exact failure: `AppFunctionalityTest.java` imports `androidx.work.testing.WorkManagerTestInitHelper`, but `androidx.work:work-testing:2.10.0` was absent from the unit-test classpath. The prior correction removed this dependency even though existing Robolectric tests still require it. This was an assistant-introduced regression.
- Production source compilation succeeded. Unit-test Java compilation failed; Android 16 instrumentation tests and APK assembly were skipped.
- Correction: restore `testImplementation("androidx.work:work-testing:2.10.0")` because the consumer is in `app/src/test` (Robolectric/unit-test source set), not `app/src/androidTest`. Official Android guidance identifies the artifact and `WorkManagerTestInitHelper`: https://developer.android.com/reference/androidx/work/testing/WorkManagerTestInitHelper and https://developer.android.com/develop/background-work/background-tasks/testing/persistent/integration-testing.
- Build #70 was cancelled by the workflow concurrency policy when the next PR commit arrived; it did not complete test execution. Build #69 and #71 are failures. Build #72 must run the full workflow before this change is considered verified.


## 18. CI failure lesson and correction — Build #72 WorkInfo API mismatch

- Build #72 commit: `156fa3ad75c04d4df0b1e45bf932ae4e3fe3ca94`; run: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/50962880008.
- Verified result: all Robolectric/unit tests passed. Android 16 instrumentation compilation failed in `BrowserHunterDeviceTest.java:265`; the debug APK and APK upload were skipped. The runner retried the full instrumentation command once, and the same compile error recurred.
- Exact error: `WorkInfo.getWorkerClassName()` does not exist in WorkManager 2.10.0; Android's API reference marks it as Added in 2.12.0. The project deliberately still uses WorkManager 2.10.0.
- Official source inspection: the AndroidX WorkRequest builder automatically adds `workerClass.getName()` as a WorkRequest tag; the public WorkInfo `getTags()` API is available from 1.0.0. Therefore the 2.10-compatible assertion checks `scheduledWork.getTags().contains(ShieldFeedUpdateWorker.class.getName())` rather than calling the 2.12-only getter. The unit test also asserts the worker-class tag is present on the built request.
- No dependency upgrade or minSdk change is needed. This is a compatibility correction, not a test deletion or weakened assertion. The existing WorkManager 2.10.0 runtime/testing dependencies remain unchanged.
- Source references: https://developer.android.com/reference/androidx/work/WorkInfo (getWorkerClassName added in 2.12.0; getTags added in 1.0.0); https://android.googlesource.com/platform/frameworks/support/+/553d90d0a8cdd23770555d29609f82865de42463/work/workmanager/src/main/java/androidx/work/WorkRequest.java (worker-class tag added by the WorkRequest builder); https://developer.android.com/jetpack/androidx/releases/work (WorkManager 2.10.0 release notes).
- Build #73 must run the full workflow on its own commit SHA. No success is claimed until unit/Robolectric, Android 16 instrumentation/UI, APK assembly, and all expected report/APK uploads are confirmed.


## 19. Queued alternative validation — WorkManager 2.12.0 API path

- Build #73 is the compatibility-first path: WorkManager 2.10.0 and the worker-class tag assertion. Its run must finish before this queued validation starts.
- Build #74 is the alternative API path: update both runtime and test artifacts together to WorkManager 2.12.0, then assert the worker identity through the official `WorkInfo.getWorkerClassName()` API. The app's current `minSdk` is 24, matching WorkManager 2.12.0's documented minimum API 24; this upgrade must still pass the full test matrix before adoption.
- The CI concurrency group is changed to `cancel-in-progress: false` and `queue: max`, so Build #74 waits behind Build #73 instead of cancelling it. GitHub documents FIFO processing for queued runs in a concurrency group.
- Official references: https://developer.android.com/reference/androidx/work/WorkInfo#getWorkerClassName(); https://developer.android.com/jetpack/androidx/releases/work (2.12.0 release notes: minSdk 24); https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax#concurrency.
- Build #74 is not considered successful until Robolectric/unit tests, Android 16 instrumentation/UI tests, APK assembly, and expected report/APK uploads all complete successfully.


## 20. Premium home-screen and Hunter identity refresh

- Starting point: branch `arafat/browser-hunter-v3`, parent commit `393a45920df7451c401d94cead92f23d172ac434`. This is an incremental UI update; existing browser logic, package name, launcher icon, portrait asset, WebView and Shield implementation are retained.
- Reworked `activity_main.xml` into a scrollable, responsive home surface with a branded top bar, distinct address capsule, developer portrait hero card, four quick-launch tiles, site-protection guidance panel, and compact four-control bottom navigation (Back, Forward, Home, Settings).
- Added a dedicated hyena mascot vector for the in-app Hunter/Shield identity only. The launcher icon resources are not modified. The existing portrait resource is reused unchanged.
- Refined the glass surfaces and color palette, and updated the existing Robolectric test suite to verify the new brand text, visible tagline, four shortcut slots, Shield control and Settings navigation accessibility.
- The new home content is scrollable for short screens; the WebView container remains separate, so wallpaper and home chrome do not overlay webpage content.
- This batch is not considered complete until the unit/Robolectric suite, Android 16 instrumentation/UI suite, APK assembly and artifact upload all pass on the new commit. No physical-device test is implied by emulator CI.


## 21. Build #75 failure diagnosis and supported shortcut binding

- Build #75 (run 51018007663) failed at `:app:compileDebugUnitTestJavaWithJavac`, before emulator tests or APK assembly. Exact compiler error: Java inferred `findViewById(...)` as `View`, so `getText()` was unavailable. The production app/resource compilation had already passed.
- Fixed the assertion with an explicit `TextView` cast; retained the assertion rather than removing the test.
- Research cross-check: Android's official `View` reference marks XML `android:onClick` deprecated and explains its reflective Context lookup is fragile; it recommends `View.setOnClickListener`. Migrated the four home shortcuts to explicit Kotlin listeners and stable view IDs, and added assertions that all four controls have click listeners.
- Official reference: https://developer.android.com/reference/android/view/View#attr_android:onClick
- GridLayout is a platform ViewGroup with documented row/column specs; retained the native GridLayout and weighted columns rather than adding a UI dependency.
- Reference implementation review: SiLu Browser uses a native Android System WebView browser with a separate native home screen and dedicated settings/wallpaper modules; the same separation principle is retained here rather than introducing Compose or a second browser engine.
- Next CI must pass unit/Robolectric tests, Android 16 instrumentation/UI tests, APK assembly and artifact upload before this batch is considered build-successful.


## 20. Build #77 success and glass-dialog polish (2026-12-22)

### Build #77 — verified success
- Commit: `1f188031031929c90411b8a67bebaea0f01f35f3`.
- GitHub Actions run: https://github.com/arafatakun9-del/My-new-project-of-browser/actions/runs/51024059530
- Confirmed all 13 workflow stages successful: Robolectric/unit tests, Android 16 API 36 instrumentation/UI tests, debug APK assembly, and all three report/APK artifact uploads.
- Debug APK artifact ID: `17534101743`, 3,352,808 bytes. This is emulator/CI validation, not physical-device testing.

### Next focused UI batch
- Added a shared glass-dialog treatment to the Settings pages, Tabs dialog, Browser Preferences, wallpaper options and wallpaper sliders.
- Dialogs use the existing `glass_panel` drawable, a consistent dim-behind flag and 68% dim amount. This is a translucent glass-style surface; it is not advertised as true real-time backdrop blur.
- Added a Robolectric regression test for Settings and Tabs dialog dim behavior.
- Existing actions, menu entries, tab state and wallpaper controls remain unchanged.
- Research references: Android View graphics effects and blur support (API 31+) and the Android storage/photo picker documentation; open-source WebView browser UI patterns were reviewed. Any future live blur must be implemented on app-owned surfaces only and tested against memory/scroll performance.

### Validation expected for next run
- Full `gradle clean testDebugUnitTest`.
- Android 16 API 36 instrumentation/UI suite.
- Debug APK assembly and artifact upload.
- No physical 4 GB device test is claimed.

---

## 22. USER-APPROVED PRODUCT DIRECTION LOCK — 2026-12-22

এই অংশটি ব্যবহারকারীর স্পষ্ট অনুমোদনে Browser Hunter-এর স্থায়ী product strategy এবং কাজের অগ্রাধিকার হিসেবে lock করা হলো। পরবর্তী সব চ্যাট, feature planning, implementation, code review ও release decision-এ এই নীতিগুলো মানতে হবে। ব্যবহারকারী নিজে পরিবর্তন না চাইলে এগুলো থেকে বিচ্যুতি করা যাবে না।

### A. Product goal

Browser Hunter হবে একটি বাস্তব, প্রতিদিন ব্যবহারযোগ্য, দ্রুত, হালকা, নির্ভরযোগ্য ও নিরাপদ Android browser—শুধু সুন্দর WebView wrapper বা demo নয়। সাধারণ ব্যবহারকারী যেন browsing, tabs, downloads, privacy, settings এবং website navigation নির্ভরযোগ্যভাবে করতে পারেন। Premium visual identity থাকবে, কিন্তু কার্যকারিতা, stability, performance ও security-র ওপরে নয়।

### B. স্থায়ী priority order

1. **Core browser usability first:** Home screen, address/search, website loading, navigation, tabs, Settings access এবং বাস্তব ব্যবহারযোগ্য control।
2. **Core browser features second:** Tabs create/switch/close/restore; History; Bookmarks; Downloads; Refresh/Stop; Find in page; Android Share Sheet; Desktop mode; per-site preferences; clear browsing data এবং Ghost/Private session-এর সঠিক lifecycle।
3. **Security and privacy third:** Arafat Shield, Safe Browsing, TLS/error handling, WebView permission minimization, mixed-content/file/content access policy, download validation, per-site state এবং private data cleanup।
4. **Premium appearance fourth:** Gallery wallpaper, blur, dark overlay, dynamic accent/palette, consistent glass surfaces, responsive Settings/Tabs UI এবং ARAFAT THE HUNTER identity।
5. **Performance and compatibility fifth (continuous gate):** 4 GB RAM target, low-end CPU/GPU, startup, scrolling, tab switching, bitmap/memory use, battery, slow network, lifecycle, small screens, font scaling ও supported Android versions।
6. **Advanced capabilities later:** উন্নত download queue/quality handling, media controls, background playback refinement এবং Chromium engine migration feasibility study। Core browser stable হওয়ার আগে engine migration শুরু করা যাবে না।

এই ক্রম মানে security বা performance শেষে পরীক্ষা হবে না; security, performance, accessibility ও regression প্রতিটি feature-এর design এবং implementation-এর সময় থেকেই বাধ্যতামূলক quality gate। এখানে “priority” বলতে কোন product feature আগে ship হবে তা বোঝায়।

### C. Android platform ও architecture decisions

- বর্তমান Native Kotlin + XML architecture এবং Android System WebView-ই থাকবে। এখনই Compose rewrite, নতুন project, Java rewrite বা custom Chromium engine migration নয়।
- Android System WebView নিজেই Chromium-based; WebView-এর supported API, lifecycle, renderer process, Safe Browsing, permission ও storage behavior Android-এর official documentation অনুযায়ী ব্যবহার করতে হবে।
- UI, navigation, tab state, downloads, Shield/security policy এবং preferences যতটা বাস্তবসম্মত সম্ভব engine-independent module boundary-তে রাখতে হবে, যাতে ভবিষ্যৎ engine evaluation-এ পুরো app rewrite না লাগে।
- Android Photo Picker / Storage Access Framework ব্যবহার করতে হবে; অপ্রয়োজনীয় broad storage permission নয়।
- Background কাজের জন্য Android-উপযোগী scheduler/API ব্যবহার; exact-time guarantee বা অপ্রয়োজনীয় persistent work দাবি করা যাবে না।
- 4 GB RAM-এর লক্ষ্য মাথায় রেখে wallpaper decode downsample, processed bitmap cache reuse, bounded memory, lifecycle cleanup এবং per-frame/per-card expensive blur নিষিদ্ধ।
- Wallpaper/blur/overlay কেবল app-owned chrome-এ; webpage DOM/content/background-এ কোনো app wallpaper injection নয়।
- Accessibility, touch target, contrast, font scaling, responsive short-screen behavior এবং Android system navigation/IME insets UI-র acceptance criteria-র অংশ।

### D. বাস্তব UI acceptance rule

কোনো UI milestone-কে সম্পন্ন বলা যাবে না যদি তা শুধু drawable, dialog tint, color, shadow বা cosmetic polish হয় অথচ ব্যবহারকারীর কাজের flow বাস্তবে উন্নত না করে। Cosmetic polish গ্রহণযোগ্য, কিন্তু সেটিকে cosmetic polish হিসেবেই report করতে হবে—major UI redesign বা functional progress বলে নয়।

বাস্তব UI change-এ যেখানে প্রযোজ্য:
- ব্যবহারকারী সরাসরি tap করে feature ব্যবহার করতে পারবেন;
- control-এর click route ও state বাস্তবে কাজ করবে;
- ছোট স্ক্রিনে content কেটে যাবে না; প্রয়োজন হলে panel scroll করবে;
- accessibility label/content description ও touch target ঠিক থাকবে;
- loading/empty/error state পরিষ্কার থাকবে;
- সংশ্লিষ্ট UI journey instrumentation/Robolectric test-এ যাচাই হবে;
- বিদ্যমান browser actions, callbacks, tab state ও settings behavior অক্ষত থাকবে।

### E. User-facing product acceptance criteria

- Home: স্পষ্ট address/search, কাজের quick-launch ও user-added shortcut-এর উপযুক্ত flow, useful browser actions।
- Navigation: ঠিক চারটি bottom control—Back, Forward, Home, Settings; Tabs bottom bar-এ নয়; dedicated Refresh bottom button নয়।
- Settings panel: পুরোনো Menu-এর সব দরকারি action বজায় রেখে Settings নামে সহজে পাওয়া যাবে; Tabs এবং Refresh/Stop সেখানে থাকবে; panel ছোট screen-এ scroll করবে।
- Browser Preferences: বিদ্যমান browser settings page আলাদা entry হিসেবে থাকবে।
- Arafat Shield: address/current site-এর কাছে independent per-site control; Settings panel-এ সরানো যাবে না; security logic visual rename-এর কারণে বদলানো যাবে না।
- Tabs: tab count, title/preview, create/switch/close/restore এবং Ghost Mode restrictions স্পষ্ট ও পরীক্ষিত।
- Downloads: progress, open/share/cancel এবং Android permission/storage policy সঠিক; কোনো site/DRM/ copyright restriction bypass-এর প্রতিশ্রুতি নয়।
- Private/Ghost mode: history, cookies, cache, downloads ও session cleanup-এর documented policy থাকবে; যা মুছে ফেলা হয় না তা গোপন করা যাবে না।
- Wallpaper: user-selected image restart-এর পরও থাকবে; blur 0–100%, dark overlay 0–80%, legacy preference migration ও reset সঠিক হবে।

### F. Developer workflow and evidence lock

প্রতিটি feature-এর আগে:
1. Live branch head, PR, commit ও Actions status যাচাই।
2. সংশ্লিষ্ট Android/Chromium official documentation-এ API, SDK compatibility, lifecycle, permission, performance ও deprecation যাচাই।
3. প্রয়োজনমতো বাস্তব open-source Android browser implementation inspect; version, license, architecture ও test coverage যাচাই।
4. বর্তমান Kotlin/XML implementation, resources, dependencies, callbacks এবং সব relevant tests inspect।
5. ছোট কিন্তু user-visible ও coherent feature batch নির্ধারণ; কোনো speculative rewrite নয়।

প্রতিটি feature-এর পরে:
1. Full diff audit; accidental deletion, stale ID, missing resource, XML/API mismatch, migration ও regression check।
2. Unit/Robolectric tests এবং relevant Android instrumentation/UI tests; tests বাদ/skip/দুর্বল করে green করা নিষিদ্ধ।
3. সংশ্লিষ্ট CI run-এর exact commit SHA, job steps, test outcome, APK ও reports artifacts যাচাই।
4. Failure হলে log থেকে exact root cause বের করে targeted correction; অনুমানভিত্তিক fix নয়।
5. Physical-device testing সত্যিই করা না হলে স্পষ্টভাবে “বাস্তব ফোনে পরীক্ষা হয়নি” বলতে হবে।
6. CI success-কে physical phone validation, complete security audit, all-device compatibility বা crash-free guarantee হিসেবে উপস্থাপন করা যাবে না।
7. প্রতিটি milestone-এর বাস্তব user-visible improvement, changed files, tests, CI status, artifact link ও remaining limitation PROJECT_MASTER.md-এ লিখতে হবে।

### G. Work selection rule — no test-only progress theatre

- পরবর্তী কাজের জন্য এমন feature বেছে নিতে হবে যা ব্যবহারকারীর দৈনন্দিন browsing flow-তে বাস্তব উন্নতি আনে।
- Test-only, documentation-only বা cosmetic-only commit-কে functional milestone হিসেবে গণ্য করা যাবে না। এগুলো প্রয়োজন হলে আলাদাভাবে সৎভাবে চিহ্নিত করতে হবে।
- একই সঙ্গে feature ও তার tests তৈরি করতে হবে; কিন্তু শুধু CI পাস করানোর জন্য feature-এর বাস্তব কাজ পিছিয়ে দেওয়া যাবে না।
- আগে থেকে কাজ করা feature পুনরায় বানানো নয়; বর্তমান implementation inspect করে gap পূরণ করতে হবে।
- Build দ্রুত দরকার হলেও unsupported API, অযাচাইকৃত code বা incomplete test নিয়ে release-ready বলা যাবে না।
- ব্যবহারকারীর কাছে অপ্রয়োজনীয় technical প্রশ্ন নয়; এই locked product direction অনুযায়ী engineering সিদ্ধান্ত নিজে নাও। কেবল অপরিহার্য product decision অনুপস্থিত হলে একটি স্পষ্ট প্রশ্ন করো।

### H. Agreed execution sequence

বর্তমান প্রজেক্ট থেকে পরবর্তী feature planning-এর default sequence:
1. Existing Home screen এবং main browser controls-কে বাস্তব ব্যবহারযোগ্য করা।
2. Settings panel-কে সম্পূর্ণ কার্যকর, responsive এবং পুরোনো actions-preserving করা।
3. Tabs, History, Bookmarks ও Downloads-এর end-to-end user journey যাচাই/ঘাটতি পূরণ।
4. Navigation, loading, refresh/stop, find-in-page, share এবং error/recovery flow।
5. Shield ও Ghost/Privacy behavior-এর per-site/session correctness।
6. Wallpaper/glass appearance polish এবং performance tuning।
7. 4 GB RAM target-এ physical-device validation ও release readiness।
8. তারপরই advanced features এবং Chromium migration feasibility decision।

এই sequence বর্তমান codebase inspection-এর পরে adjust করা যাবে, কিন্তু কোনো feature আগে থেকেই সম্পূর্ণ ও পরীক্ষিত থাকলে সেটি অকারণে আবার implement করা হবে না।

### I. Current checkpoint at the time this policy was recorded

- Repository: `arafatakun9-del/My-new-project-of-browser`
- Branch: `arafat/browser-hunter-v3`
- PR: #4
- Parent commit before this documentation-only policy update: `725b6cd0dbf9f2ceafcd68ae85e152c56a4da863`
- Build #78 / run `51057283266` was still in progress at the last status check; unit/Robolectric tests were running and Android 16 instrumentation/UI, APK assembly and artifact uploads had not yet completed.
- This commit records the approved product strategy only. It does not implement a new browser feature and does not change the app source code. The full CI workflow may queue because the PR validation concurrency policy preserves an active run.

## 21. Internet Center implementation batch (2026-12-23)

- Added **Internet Center** under Settings → Browser Preferences; it is not a home-screen tile or bottom-navigation item.
- Quick Test reports Android's active network type, validated/metered/VPN state, exposed DNS servers and local IP families, Android-exposed signal value when available, DNS lookup time, and one HTTPS reachability probe.
- Full Diagnostics checks additional HTTPS endpoints. Network probes run on a dedicated background executor, not the UI thread.
- The report explicitly labels unavailable values and does not invent download/upload throughput, packet loss, jitter, or ISP identity.
- The speed-test action opens Cloudflare's official `https://speed.cloudflare.com/` page. The implementation intentionally does not depend on undocumented Cloudflare endpoints or an unapproved shared LibreSpeed server.
- Added unit tests for honest metric reporting and Android 16 UI tests for Quick Test, Full Diagnostics, and Browser Preferences search-engine/JavaScript changes.
- This is a first functional Internet Center milestone, not a claim that every browser option or every network metric is complete. CI must validate the new code before calling this batch build-successful.
- Official references reviewed: Android `ConnectivityManager` / `NetworkCapabilities` / `LinkProperties` APIs, Android WebView security and app quality guidance, Cloudflare Speed Test documentation and the Cloudflare speedtest repository.
- Physical 4 GB device validation remains outstanding.