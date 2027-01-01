package com.am.arafat.browserhunter;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.pressBack;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withHint;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static org.hamcrest.Matchers.containsString;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.webkit.WebView;
import android.os.SystemClock;

import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.ActivityTestRule;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class BrowserHunterDeviceTest {
    @Rule
    public ActivityTestRule<MainActivity> activityRule =
        new ActivityTestRule<>(MainActivity.class, false, false);

    private Context targetContext;
    private UiDevice device;

    @Before
    public void resetPreferencesThenLaunch() throws Exception {
        targetContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());

        // Recover the foreground before launching the app. Never grant permissions
        // automatically: dismiss unexpected runtime permission prompts by denying them.
        device.wakeUp();
        dismissBlockingSystemUi();

        targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE)
            .edit().clear().commit();

        activityRule.launchActivity(new Intent());
        awaitActivityWindowFocus();
        device.waitForIdle(10_000);
        dismissBlockingSystemUi();
    }

    @After
    public void dismissDialogsAndFinishActivity() throws Exception {
        if (device != null) {
            // Only press Back when a known app AlertDialog button is actually visible.
            // This avoids accidentally navigating away from the activity in a clean test.
            if (isAnyVisibleDialogButton("New tab", "Close tab", "Next", "Previous",
                    "Close", "Cancel", "Apply")) {
                device.pressBack();
                device.waitForIdle(10_000);
            }
            dismissBlockingSystemUi();
        }

        try {
            MainActivity activity = activityRule.getActivity();
            if (activity != null && !activity.isFinishing()) {
                InstrumentationRegistry.getInstrumentation().runOnMainSync(activity::finish);
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            }
        } catch (IllegalStateException ignored) {
            // The activity may not have launched if setup itself failed.
        }
    }

    private void awaitActivityWindowFocus() throws Exception {
        long deadline = SystemClock.elapsedRealtime() + 15_000;
        while (SystemClock.elapsedRealtime() < deadline) {
            final boolean[] focused = { false };
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                MainActivity activity = activityRule.getActivity();
                focused[0] = activity != null && activity.hasWindowFocus() && !activity.isFinishing();
            });
            if (focused[0]) return;
            device.waitForIdle(500);
            SystemClock.sleep(100);
        }
        throw new AssertionError("Browser Hunter activity did not acquire window focus after launch");
    }

    private boolean isAnyVisibleDialogButton(String... labels) {
        for (String label : labels) {
            UiObject2 object = device.findObject(By.text(label));
            if (object != null && object.isClickable()) return true;
        }
        return false;
    }

    private void dismissBlockingSystemUi() throws Exception {
        for (int attempt = 0; attempt < 3; attempt++) {
            UiObject2 anrTitle = device.findObject(By.textContains("isn't responding"));
            if (anrTitle != null) {
                UiObject2 waitButton = device.findObject(By.text("Wait"));
                if (waitButton != null) {
                    waitButton.click();
                } else {
                    device.pressBack();
                }
                device.waitForIdle(10_000);
                continue;
            }

            // Do not silently grant any permission. A permission sheet left over
            // from a prior emulator state is dismissed using its explicit deny action.
            UiObject2 denyButton = device.findObject(By.text("Don't allow"));
            if (denyButton != null) {
                denyButton.click();
                device.waitForIdle(10_000);
                continue;
            }
            break;
        }
    }

    private void awaitFocusedAppWindow() {
        long deadline = SystemClock.elapsedRealtime() + 10_000;
        while (SystemClock.elapsedRealtime() < deadline) {
            for (android.view.accessibility.AccessibilityWindowInfo window : InstrumentationRegistry.getInstrumentation().getUiAutomation().getWindows()) {
                if (!window.isFocused()) continue;
                android.view.accessibility.AccessibilityNodeInfo root = window.getRoot();
                if (root != null && targetContext.getPackageName().contentEquals(
                        String.valueOf(root.getPackageName()))) {
                    return;
                }
            }
            SystemClock.sleep(100);
        }
        throw new AssertionError("Browser Hunter app/dialog window did not receive focus");
    }

    private void clickMenuItem(String label) {
        // Wait for the replacement dialog/action window to become focused before
        // Espresso inspects it; dialog transitions can otherwise race on API 36.
        onData(org.hamcrest.Matchers.is((Object) label)).perform(click());
        device.waitForIdle(2_000);
        awaitFocusedAppWindow();
    }

    private void openMenuPageTwo() {
        onView(withId(R.id.menuButton)).perform(click());
        onView(withText("Next")).perform(click());
        awaitFocusedAppWindow();
    }

    private void openMenuPageThree() {
        openMenuPageTwo();
        onView(withText("Next")).perform(click());
        awaitFocusedAppWindow();
    }

    @Test
    public void realAndroidActivityAndPrimaryControlsRespond() {
        onView(withId(R.id.homeTitle)).check(matches(isDisplayed())).perform(click());
        onView(withId(R.id.addressBar)).check(matches(isDisplayed()));
        onView(withId(R.id.backButton)).perform(click());
        onView(withId(R.id.forwardButton)).perform(click());
        onView(withId(R.id.homeButton)).perform(click());

        // Tabs was intentionally moved from the bottom navigation into Settings.
        // Open it through the same menu route a user follows.
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Tabs");
        // AlertDialog.setNeutralButton() is the native positive/negative/neutral
        // button area, not an AdapterView row. button3 is the neutral button.
        onView(withId(android.R.id.button3)).inRoot(isDialog())
            .check(matches(isDisplayed())).perform(click());

        onView(withId(R.id.menuButton)).perform(click());
        onView(withText("Next")).check(matches(isDisplayed())).perform(click());
        onView(withText("Next")).check(matches(isDisplayed())).perform(click());
        onView(withText("Close")).check(matches(isDisplayed())).perform(click());

        onView(withId(R.id.shieldButton)).perform(click());
        onView(withText("Arafat Shield")).check(matches(isDisplayed()));
        onView(withText("PROTECTION STATUS")).check(matches(isDisplayed()));
        onView(withText("ADS BLOCKED")).check(matches(isDisplayed()));
        pressBack();
    }

    @Test
    public void menuPagesCanBeOpenedAndNavigatedOnAndroidRuntime() {
        onView(withId(R.id.menuButton)).perform(click());
        onView(withText(containsString("Page 1 of 3"))).check(matches(isDisplayed()));
        onView(withText("Next")).perform(click());
        onView(withText(containsString("Page 2 of 3"))).check(matches(isDisplayed()));
        onView(withText("Previous")).perform(click());
        onView(withText(containsString("Page 1 of 3"))).check(matches(isDisplayed()));
        onView(withText("Next")).perform(click());
        onView(withText("Next")).perform(click());
        onView(withText(containsString("Page 3 of 3"))).check(matches(isDisplayed()));
        onView(withText("Close")).perform(click());
    }

    @Test
    public void dataSaverCanBeTappedOnAndOffAndPersists() {
        openMenuPageTwo();
        clickMenuItem("Smart Data Saver");

        if (!targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE)
            .getBoolean("data_saver_enabled", false)) {
            throw new AssertionError("Data Saver did not turn on");
        }

        openMenuPageTwo();
        clickMenuItem("Smart Data Saver");

        if (targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE)
            .getBoolean("data_saver_enabled", true)) {
            throw new AssertionError("Data Saver did not turn off after the second tap");
        }
    }

    @Test
    public void websiteSecurityMonitorOpensAndCanBeClosed() {
        openMenuPageTwo();
        clickMenuItem("Website permissions & security");
        onView(withText("Website security & permissions")).check(matches(isDisplayed()));
        onView(withText("Close")).perform(click());
    }

    @Test
    public void backgroundAudioToggleCanBeTappedOnAndOff() {
        openMenuPageThree();
        clickMenuItem("Background audio");
        if (!targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE)
            .getBoolean("background_audio_enabled", false)) {
            throw new AssertionError("Background Audio did not turn on");
        }

        openMenuPageThree();
        clickMenuItem("Background audio");
        if (targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE)
            .getBoolean("background_audio_enabled", true)) {
            throw new AssertionError("Background Audio did not turn off after the second tap");
        }
    }

    @Test
    public void pipActionWithoutFullscreenVideoFailsSafely() {
        openMenuPageThree();
        clickMenuItem("Floating window (PiP)");
        onView(withId(R.id.menuButton)).check(matches(isDisplayed()));
    }

    @Test
    public void backgroundUpdatesCanBeEnabledAndDisabledWithoutDuplicateWork() throws Exception {
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Browser Preferences");

        android.content.SharedPreferences prefs =
            targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE);
        if (prefs.getBoolean("shield_background_updates_enabled", false)) {
            throw new AssertionError("Background updates must default to Off");
        }
        onData(org.hamcrest.Matchers.is((Object) "Background updates: Off")).perform(click());
        if (!prefs.getBoolean("shield_background_updates_enabled", false)) {
            throw new AssertionError("Background updates did not become enabled");
        }

        // Re-applying the startup scheduling path must preserve one unique periodic job.
        BackgroundUpdateScheduler.INSTANCE.schedule(targetContext);
        java.util.List<androidx.work.WorkInfo> scheduled =
            androidx.work.WorkManager.getInstance(targetContext)
                .getWorkInfosForUniqueWork(BackgroundUpdateScheduler.UNIQUE_WORK_NAME)
                .get(10, java.util.concurrent.TimeUnit.SECONDS);
        if (scheduled.size() != 1) {
            throw new AssertionError("Expected exactly one unique periodic Shield update, got " + scheduled.size());
        }
        androidx.work.WorkInfo scheduledWork = scheduled.get(0);
        if (scheduledWork.getState() != androidx.work.WorkInfo.State.ENQUEUED) {
            throw new AssertionError("Periodic Shield update should be enqueued");
        }
        if (scheduledWork.getConstraints().getRequiredNetworkType() != androidx.work.NetworkType.CONNECTED) {
            throw new AssertionError("Shield updates must wait for a connected network");
        }
        androidx.work.WorkInfo.PeriodicityInfo periodicity = scheduledWork.getPeriodicityInfo();
        long dailyMillis = java.util.concurrent.TimeUnit.HOURS.toMillis(24);
        if (periodicity == null || periodicity.getRepeatIntervalMillis() != dailyMillis) {
            throw new AssertionError("Shield refresh must use a 24-hour periodic interval");
        }
        if (scheduledWork.getInitialDelayMillis() != dailyMillis) {
            throw new AssertionError("First background refresh must be delayed by 24 hours");
        }
        if (!scheduledWork.getTags().contains(BackgroundUpdateScheduler.WORK_TAG)) {
            throw new AssertionError("Scheduled Shield work must carry its stable diagnostic tag");
        }
        if (!scheduledWork.getWorkerClassName().equals(ShieldFeedUpdateWorker.class.getName())) {
            throw new AssertionError("Unique work must target ShieldFeedUpdateWorker");
        }

        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Browser Preferences");
        onData(org.hamcrest.Matchers.is((Object) "Background updates: On")).perform(click());
        if (prefs.getBoolean("shield_background_updates_enabled", true)) {
            throw new AssertionError("Background updates did not become disabled");
        }

        java.util.List<androidx.work.WorkInfo> cancelled =
            androidx.work.WorkManager.getInstance(targetContext)
                .getWorkInfosForUniqueWork(BackgroundUpdateScheduler.UNIQUE_WORK_NAME)
                .get(10, java.util.concurrent.TimeUnit.SECONDS);
        if (cancelled.isEmpty() || cancelled.get(0).getState() != androidx.work.WorkInfo.State.CANCELLED) {
            throw new AssertionError("Disabling background updates must cancel the unique periodic work");
        }
    }


    @Test
    public void tabsCanBeCreatedSwitchedAndClosedWithinBoundedSession() throws Exception {
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Tabs");
        onView(withText("Tabs (1/4)")).check(matches(isDisplayed()));
        onView(withId(android.R.id.button3)).inRoot(isDialog()).perform(click());

        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Tabs");
        onView(withText("Tabs (2/4)")).check(matches(isDisplayed()));

        // Use a real device tap on the rendered tab row. AdapterView onData()
        // was intermittently unable to resolve this dialog-owned ListView on API 36.
        clickVisibleTextWithUiAutomator("Tab 1: Homepage");

        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Tabs");
        onView(withText("Tabs (2/4)")).check(matches(isDisplayed()));
        onView(withId(android.R.id.button2)).inRoot(isDialog()).perform(click());

        onView(withId(R.id.menuButton)).perform(click());
        // Dialog creation is asynchronous on API 36; wait for the actual menu
        // window instead of asserting against the previous dialog's hierarchy.
        if (!device.wait(Until.hasObject(By.textContains("Page 1 of 3")), 5_000)) {
            throw new AssertionError("Settings menu did not reopen after closing the tab dialog");
        }
        awaitFocusedAppWindow();
        clickMenuItem("Tabs");
        onView(withText("Tabs (1/4)")).check(matches(isDisplayed()));
        // The Tabs dialog intentionally has "New tab" and "Close tab" actions,
        // but no generic Close button. Dismiss it without mutating the session.
        pressBack();

        String persisted = targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE)
            .getString("open_tabs", "[]");
        if (new org.json.JSONArray(persisted).length() != 1) {
            throw new AssertionError("Closing a tab must persist the remaining tab session");
        }
    }

    @Test
    public void everyAppendedTabGetsAnIndependentBoundedNavigationSlot() throws Exception {
        MainActivity activity = activityRule.getActivity();
        java.lang.reflect.Method appendTab =
            MainActivity.class.getDeclaredMethod("appendTab", String.class);
        appendTab.setAccessible(true);

        final Object[] results = new Object[4];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                results[0] = appendTab.invoke(activity, "https://one.example/");
                results[1] = appendTab.invoke(activity, "https://two.example/");
                results[2] = appendTab.invoke(activity, "https://three.example/");
                results[3] = appendTab.invoke(activity, "https://overflow.example/");
            } catch (Exception error) {
                throw new AssertionError("Tab append operation failed", error);
            }
        });

        if (!Boolean.TRUE.equals(results[0]) || !Boolean.TRUE.equals(results[1])
                || !Boolean.TRUE.equals(results[2]) || !Boolean.FALSE.equals(results[3])) {
            throw new AssertionError("Tab creation must stop at the four-tab limit");
        }

        android.content.SharedPreferences prefs =
            targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE);
        org.json.JSONArray openTabs = new org.json.JSONArray(prefs.getString("open_tabs", "[]"));
        org.json.JSONObject navigation = new org.json.JSONObject(
            prefs.getString("tab_navigation_v1", "{}")
        );
        org.json.JSONArray navigationTabs = navigation.getJSONArray("tabs");
        if (openTabs.length() != 4 || navigationTabs.length() != 4) {
            throw new AssertionError("Every open tab must have a matching navigation-history slot");
        }
        for (int index = 1; index < navigationTabs.length(); index++) {
            org.json.JSONObject tab = navigationTabs.getJSONObject(index);
            if (tab.getJSONArray("urls").length() != 0 || tab.optInt("index", -2) != -1) {
                throw new AssertionError("A newly appended tab must start with an independent empty history");
            }
        }
        if (prefs.getInt("active_tab", -1) != 3) {
            throw new AssertionError("The most recently appended tab must become active");
        }
    }

    @Test
    public void untrustedWebViewUsesStrictSecurityDefaultsOnAndroidRuntime() throws Exception {
        MainActivity activity = activityRule.getActivity();
        final WebView[] browser = new WebView[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                java.lang.reflect.Method ensureBrowser =
                    MainActivity.class.getDeclaredMethod("ensureBrowser");
                ensureBrowser.setAccessible(true);
                browser[0] = (WebView) ensureBrowser.invoke(activity);
            } catch (Exception error) {
                throw new AssertionError("Browser WebView should initialize", error);
            }
        });

        org.junit.Assert.assertNotNull("Browser WebView should be initialized", browser[0]);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            android.webkit.WebSettings settings = browser[0].getSettings();
            org.junit.Assert.assertFalse("Untrusted pages must not access local files",
                settings.getAllowFileAccess());
            org.junit.Assert.assertFalse("Untrusted pages must not access content providers",
                settings.getAllowContentAccess());
            org.junit.Assert.assertFalse("File URLs must not access other file URLs",
                settings.getAllowFileAccessFromFileURLs());
            org.junit.Assert.assertFalse("File URLs must not access arbitrary origins",
                settings.getAllowUniversalAccessFromFileURLs());
            org.junit.Assert.assertEquals("Mixed content must be blocked",
                android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW,
                settings.getMixedContentMode());
            org.junit.Assert.assertFalse("Pages must not open windows automatically",
                settings.getJavaScriptCanOpenWindowsAutomatically());
            org.junit.Assert.assertFalse("Untrusted pages must not create uncontrolled windows",
                settings.supportMultipleWindows());
            org.junit.Assert.assertTrue("Media playback must require a user gesture",
                settings.getMediaPlaybackRequiresUserGesture());
            if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
                try {
                    org.junit.Assert.assertTrue("Safe Browsing should be enabled when supported",
                        WebSettingsCompat.getSafeBrowsingEnabled(settings));
                } catch (RuntimeException error) {
                    throw new AssertionError("Safe Browsing state should be readable", error);
                }
            }
        });
    }

    @Test
    public void premiumGlassyHomeSurfacesAreAppliedOnAndroidRuntime() {
        MainActivity activity = activityRule.getActivity();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            assertGlassSurface(activity, R.id.homeTopBar, "top bar");
            assertGlassSurface(activity, R.id.addressBar, "address bar");
            assertGlassSurface(activity, R.id.heroGlassCard, "hero card");
            assertGlassSurface(activity, R.id.shortcutGoogle, "quick launch tile");
            assertGlassSurface(activity, R.id.bottomNavigation, "bottom navigation");
            assertGlassSurface(activity, R.id.shieldButton, "Shield capsule");
        });
    }

    private void tapRemoveSavedItemWithUiAutomator() {
        if (!device.wait(Until.hasObject(By.text("Remove")), 5_000)) {
            throw new AssertionError("Accessible Remove action did not appear in saved-item row");
        }
        UiObject2 remove = device.findObject(By.text("Remove"));
        if (remove == null || !remove.isClickable()) {
            throw new AssertionError("Saved-item Remove action is not clickable");
        }
        remove.click();
        device.waitForIdle(1_000);
    }

    private void clickVisibleTextWithUiAutomator(String label) {
        if (!device.wait(Until.hasObject(By.text(label)), 5_000)) {
            throw new AssertionError("Expected visible row before tap: " + label);
        }
        UiObject2 row = device.findObject(By.text(label));
        if (row == null || row.getVisibleBounds().isEmpty()) {
            throw new AssertionError("Expected row is not visible: " + label);
        }
        row.click();
        device.waitForIdle(1_000);
        awaitFocusedAppWindow();
    }

    private void confirmDeleteWithUiAutomator() {
        // The confirmation is a second AlertDialog layered above the saved-items
        // dialog. Espresso's default root matcher can select the underlying dialog,
        // so locate the actual visible button through UiAutomator's active window.
        if (!device.wait(Until.hasObject(By.text("Delete")), 5_000)) {
            throw new AssertionError("Delete confirmation button did not appear after tapping Remove");
        }
        UiObject2 delete = device.findObject(By.text("Delete"));
        if (delete == null || !delete.isClickable()) {
            throw new AssertionError("Delete confirmation button is not clickable");
        }
        delete.click();
    }

    private void assertGlassSurface(MainActivity activity, int viewId, String label) {
        android.view.View view = activity.findViewById(viewId);
        if (view == null || !(view.getBackground() instanceof GradientDrawable)) {
            throw new AssertionError("Premium glass shape background missing from " + label);
        }
    }

    @Test
    public void internetCenterIsReachableFromBrowserPreferencesAndRunsQuickTest() {
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Browser Preferences");
        onView(withText("Internet Center")).check(matches(isDisplayed())).perform(click());
        onView(withText("Internet Center")).check(matches(isDisplayed()));
        onView(withText("Quick Test")).check(matches(isDisplayed())).perform(click());
        if (!device.wait(Until.hasObject(By.textContains("QUICK TEST")), 25_000)) {
            throw new AssertionError("Quick Test did not render a completed diagnostic report");
        }
        onView(withText(containsString("Not measured here: download/upload speed")))
            .check(matches(isDisplayed()));
    }

    @Test
    public void internetCenterFullDiagnosticsRunsAndExposesOfficialSpeedTest() {
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Browser Preferences");
        onView(withText("Internet Center")).check(matches(isDisplayed())).perform(click());
        onView(withText("Full Diagnostics")).check(matches(isDisplayed())).perform(click());
        if (!device.wait(Until.hasObject(By.textContains("FULL DIAGNOSTICS")), 35_000)) {
            throw new AssertionError("Full Diagnostics did not render a completed report");
        }
        onView(withText(containsString("Not measured here: download/upload speed")))
            .check(matches(isDisplayed()));
        onView(withText("Open official Cloudflare Speed Test")).check(matches(isDisplayed()));
    }

    @Test
    public void browserPreferencesSearchEngineAndJavaScriptOptionsChangeAndPersist() {
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Browser Preferences");
        onData(org.hamcrest.Matchers.is((Object) "Search engine: Google")).perform(click());
        onView(withText("Bing")).check(matches(isDisplayed())).perform(click());
        if (!"Bing".equals(targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE)
                .getString("search_engine", "Google"))) {
            throw new AssertionError("Search engine selection was not persisted");
        }
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Browser Preferences");
        onData(org.hamcrest.Matchers.is((Object) "JavaScript: On")).perform(click());
        if (targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE)
                .getBoolean("javascript_enabled", true)) {
            throw new AssertionError("JavaScript toggle did not turn off");
        }
    }

    @Test
    public void bookmarksCanBeSearchedAndDeletedFromTheRealDialog() throws Exception {
        android.content.SharedPreferences prefs =
            targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE);
        java.util.LinkedHashSet<String> seed = new java.util.LinkedHashSet<>();
        seed.add("https://example.com/news");
        seed.add("https://other.example/");
        prefs.edit().putStringSet("bookmarks", seed).commit();

        InstrumentationRegistry.getInstrumentation().runOnMainSync(
            () -> activityRule.getActivity().recreate()
        );
        awaitActivityWindowFocus();
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Bookmarks");

        onView(withHint("Search Bookmarks")).perform(typeText("example.com"), closeSoftKeyboard());
        // The ListView belongs to the AlertDialog's decor window, not the Activity
        // content view. Inspect it through Espresso's dialog root and adapter instead.
        onView(withId(android.R.id.list)).inRoot(isDialog())
            .check(matches(isDisplayed()));
        // The filtered row is visible in this small ListView. The explicit Remove
        // action is exercised with a real device tap for reliable accessibility.
        onView(withText("https://example.com/news")).inRoot(isDialog())
            .check(matches(isDisplayed()));
        tapRemoveSavedItemWithUiAutomator();
        onView(withText("https://other.example/")).inRoot(isDialog())
            .check(doesNotExist());
        confirmDeleteWithUiAutomator();
        if (prefs.getStringSet("bookmarks", java.util.Collections.emptySet())
                .contains("https://example.com/news")) {
            throw new AssertionError("Deleting a bookmark must persist the removal");
        }
    }

    @Test
    public void historyCanBeSearchedAndDeletedFromTheRealDialog() throws Exception {
        android.content.SharedPreferences prefs =
            targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE);
        org.json.JSONArray history = new org.json.JSONArray();
        history.put("https://example.com/article");
        history.put("https://other.example/");
        prefs.edit().putString("history_ordered", history.toString()).commit();

        InstrumentationRegistry.getInstrumentation().runOnMainSync(
            () -> activityRule.getActivity().recreate()
        );
        awaitActivityWindowFocus();
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("History");

        onView(withHint("Search History")).perform(typeText("example.com"), closeSoftKeyboard());
        // The ListView belongs to the AlertDialog's decor window, not the Activity
        // content view. Inspect it through Espresso's dialog root and adapter instead.
        onView(withId(android.R.id.list)).inRoot(isDialog())
            .check(matches(isDisplayed()));
        // The filtered row is already visible in this small ListView. Match its
        // rendered TextView directly instead of asking Espresso to load adapter data.
        onView(withText("https://example.com/article")).inRoot(isDialog())
            .check(matches(isDisplayed()));
        tapRemoveSavedItemWithUiAutomator();
        onView(withText("https://other.example/")).inRoot(isDialog())
            .check(doesNotExist());
        confirmDeleteWithUiAutomator();
        org.json.JSONArray remaining = new org.json.JSONArray(
            prefs.getString("history_ordered", "[]")
        );
        for (int index = 0; index < remaining.length(); index++) {
            if ("https://example.com/article".equals(remaining.optString(index))) {
                throw new AssertionError("Deleting a history entry must persist the removal");
            }
        }
    }

    @Test
    public void tabsKeepIndependentWebViewHistoryAcrossSwitchAndActivityRecreation() throws Exception {
        invokeActivityMethod("loadAddress", new Class<?>[]{String.class}, "https://example.com/");
        waitForBrowserHost("example.com");
        invokeActivityMethod("loadAddress", new Class<?>[]{String.class}, "https://example.org/");
        waitForBrowserHost("example.org");

        // Opening a new tab must suspend the first tab and create a clean WebView history.
        invokeActivityMethod("appendTab", new Class<?>[]{String.class}, "");
        invokeActivityMethod("loadAddress", new Class<?>[]{String.class}, "https://example.net/");
        waitForBrowserHost("example.net");
        assertHistoryDoesNotContain("example.com", "example.org",
            "A new tab must not inherit another tab's WebView history");

        // Recreate the Activity to exercise Android's saved-state path for both active and suspended tabs.
        InstrumentationRegistry.getInstrumentation().runOnMainSync(
            () -> activityRule.getActivity().recreate()
        );
        awaitActivityWindowFocus();
        invokeActivityMethod("switchToTab", new Class<?>[]{int.class}, 0);
        waitForBrowserHost("example.org");
        boolean nativeStateSupported = WebViewFeature.isFeatureSupported(WebViewFeature.SAVE_STATE);
        if (nativeStateSupported && !browserCanGoBackOnMainThread()) {
            throw new AssertionError("A restored tab should retain its own native WebView Back history");
        }

        invokeActivityMethod("navigateTabHistory", new Class<?>[]{int.class}, -1);
        waitForBrowserHost("example.com");
        invokeActivityMethod("switchToTab", new Class<?>[]{int.class}, 1);
        waitForBrowserHost("example.net");
        assertHistoryDoesNotContain("example.com", "example.org",
            "Switching tabs must never leak another tab's navigation history");
    }

    private Object invokeActivityMethod(String name, Class<?>[] parameterTypes, Object... args) throws Exception {
        MainActivity activity = activityRule.getActivity();
        java.lang.reflect.Method method = MainActivity.class.getDeclaredMethod(name, parameterTypes);
        method.setAccessible(true);
        final Object[] result = new Object[1];
        final Throwable[] failure = new Throwable[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try { result[0] = method.invoke(activity, args); }
            catch (Throwable error) { failure[0] = error; }
        });
        if (failure[0] != null) throw new AssertionError("Activity method failed: " + name, failure[0]);
        return result[0];
    }

    private WebView activeBrowserOnMainThread() throws Exception {
        java.lang.reflect.Field field = MainActivity.class.getDeclaredField("browser");
        field.setAccessible(true);
        return (WebView) field.get(activityRule.getActivity());
    }

    private java.util.List<String> browserHistoryUrlsOnMainThread() throws Exception {
        final java.util.List<String>[] result = new java.util.List[] { java.util.Collections.emptyList() };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                WebView view = activeBrowserOnMainThread();
                if (view == null) throw new AssertionError("There is no active WebView");
                android.webkit.WebBackForwardList history = view.copyBackForwardList();
                java.util.ArrayList<String> urls = new java.util.ArrayList<>();
                for (int index = 0; index < history.getSize(); index++) {
                    String url = history.getItemAtIndex(index).getUrl();
                    if (url != null) urls.add(url);
                }
                result[0] = urls;
            } catch (Exception error) {
                throw new AssertionError("Could not inspect WebView history on the UI thread", error);
            }
        });
        return result[0];
    }

    private boolean browserCanGoBackOnMainThread() throws Exception {
        final boolean[] result = { false };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                WebView view = activeBrowserOnMainThread();
                result[0] = view != null && view.canGoBack();
            } catch (Exception error) {
                throw new AssertionError("Could not inspect WebView Back state on the UI thread", error);
            }
        });
        return result[0];
    }

    private void assertHistoryDoesNotContain(String firstHost, String secondHost, String message)
            throws Exception {
        for (String url : browserHistoryUrlsOnMainThread()) {
            if (url.contains(firstHost) || url.contains(secondHost)) {
                throw new AssertionError(message + "; leaked URL: " + url);
            }
        }
    }

    private void waitForBrowserHost(String expectedHost) throws Exception {
        long deadline = SystemClock.elapsedRealtime() + 45_000;
        while (SystemClock.elapsedRealtime() < deadline) {
            final boolean[] loaded = { false };
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                try {
                    WebView view = activeBrowserOnMainThread();
                    loaded[0] = view != null && view.getUrl() != null && view.getProgress() == 100 &&
                            view.getTitle() != null && view.getTitle().contains("Example Domain") &&
                            expectedHost.equals(android.net.Uri.parse(view.getUrl()).getHost());
                } catch (Exception error) {
                    throw new AssertionError("Could not inspect the active browser WebView", error);
                }
            });
            if (loaded[0]) return;
            SystemClock.sleep(200);
        }
        throw new AssertionError("Browser did not finish loading expected host: " + expectedHost);
    }

    @Test
    public void downloadsMenuOpensUsefulEmptyState() {
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("Downloads");
        onView(withText("No downloads started from Browser Hunter yet."))
            .check(matches(isDisplayed()));
        onView(withText("Close")).perform(click());
    }

    @Test
    public void historyDeleteConfirmationCanBeCancelledWithoutRemovingEntry() throws Exception {
        android.content.SharedPreferences prefs =
            targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE);
        org.json.JSONArray history = new org.json.JSONArray();
        history.put("https://example.com/keep-me");
        prefs.edit().putString("history_ordered", history.toString()).commit();

        InstrumentationRegistry.getInstrumentation().runOnMainSync(
            () -> activityRule.getActivity().recreate()
        );
        awaitActivityWindowFocus();
        onView(withId(R.id.menuButton)).perform(click());
        clickMenuItem("History");
        onView(withText("https://example.com/keep-me")).inRoot(isDialog())
            .check(matches(isDisplayed()));
        tapRemoveSavedItemWithUiAutomator();

        if (!device.wait(Until.hasObject(By.textContains("Delete this item?")), 5_000)) {
            throw new AssertionError("Inline history delete confirmation did not appear");
        }
        if (!device.wait(Until.hasObject(By.text("Cancel")), 5_000)) {
            throw new AssertionError("Inline history delete Cancel action did not appear");
        }
        UiObject2 cancel = device.findObject(By.text("Cancel"));
        if (cancel == null || !cancel.isClickable()) {
            throw new AssertionError("History delete Cancel button is not clickable");
        }
        cancel.click();

        org.json.JSONArray remaining = new org.json.JSONArray(
            prefs.getString("history_ordered", "[]")
        );
        boolean retained = false;
        for (int index = 0; index < remaining.length(); index++) {
            if ("https://example.com/keep-me".equals(remaining.optString(index))) retained = true;
        }
        if (!retained) {
            throw new AssertionError("Cancelling deletion must preserve the history entry");
        }
    }


    @Test
    public void liveGoogleBingAndDuckDuckGoSearchPagesLoadAndBrowserCanNavigateAfterward() throws Exception {
        String[][] engines = {
            {"Google", "google.com"},
            {"Bing", "bing.com"},
            {"DuckDuckGo", "duckduckgo.com"}
        };
        android.content.SharedPreferences prefs =
            targetContext.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE);

        for (String[] engine : engines) {
            prefs.edit().putString("search_engine", engine[0]).commit();
            invokeActivityMethod("loadAddress", new Class<?>[]{String.class}, "Example Domain example.com");

            long deadline = SystemClock.elapsedRealtime() + 60_000;
            boolean loaded = false;
            String finalUrl = "";
            while (SystemClock.elapsedRealtime() < deadline) {
                final String[] snapshot = { "", "" };
                final int[] progress = { 0 };
                InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                    try {
                        WebView view = activeBrowserOnMainThread();
                        snapshot[0] = view.getUrl() == null ? "" : view.getUrl();
                        snapshot[1] = view.getTitle() == null ? "" : view.getTitle();
                        progress[0] = view.getProgress();
                    } catch (Exception error) {
                        throw new AssertionError("Could not inspect live search WebView", error);
                    }
                });
                finalUrl = snapshot[0];
                String host = android.net.Uri.parse(finalUrl).getHost();
                if (host != null && host.toLowerCase(java.util.Locale.ROOT).endsWith(engine[1])
                        && progress[0] == 100 && !snapshot[1].isBlank()) {
                    loaded = true;
                    break;
                }
                SystemClock.sleep(250);
            }
            if (!loaded) {
                throw new AssertionError(engine[0] + " live search page did not finish loading; final URL: " + finalUrl);
            }

            java.util.concurrent.atomic.AtomicReference<String> bodyJson =
                new java.util.concurrent.atomic.AtomicReference<>("");
            java.util.concurrent.CountDownLatch bodyReady = new java.util.concurrent.CountDownLatch(1);
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                try {
                    WebView view = activeBrowserOnMainThread();
                    view.evaluateJavascript(
                        "(function(){return document.body ? document.body.innerText : '';})()",
                        value -> {
                            bodyJson.set(value == null ? "" : value);
                            bodyReady.countDown();
                        }
                    );
                } catch (Exception error) {
                    throw new AssertionError("Could not read live search page text", error);
                }
            });
            if (!bodyReady.await(10, java.util.concurrent.TimeUnit.SECONDS)) {
                throw new AssertionError(engine[0] + " search page did not return document text");
            }
            String bodyText = "";
            try {
                Object decoded = new org.json.JSONTokener(bodyJson.get()).nextValue();
                bodyText = decoded == null ? "" : decoded.toString();
            } catch (Exception ignored) { }
            if (bodyText.trim().length() < 20) {
                throw new AssertionError(engine[0] + " search page returned no meaningful page text");
            }

            // Verify that the same live WebView can navigate to a real destination
            // after the external search page has loaded.
            invokeActivityMethod("loadAddress", new Class<?>[]{String.class}, "https://example.com/");
            waitForBrowserHost("example.com");
        }
    }

    @Test
    public void realAndroidDownloadManagerDownloadsAndVerifiesAnImageFile() throws Exception {
        final String downloadUrl = "https://www.w3.org/Icons/w3c_home.png";
        Object result = invokeActivityMethod(
            "enqueueBrowserDownload",
            new Class<?>[]{String.class, String.class, String.class, String.class, String.class},
            downloadUrl,
            "BrowserHunter-Android16-CI",
            "attachment; filename=browser-hunter-ci-test.png",
            "image/png",
            "https://www.w3.org/"
        );
        long downloadId = ((Number) result).longValue();
        if (downloadId < 0L) throw new AssertionError("Android DownloadManager rejected the image request");

        android.app.DownloadManager manager =
            (android.app.DownloadManager) targetContext.getSystemService(Context.DOWNLOAD_SERVICE);
        boolean completed = false;
        int finalStatus = -1;
        int failureReason = 0;
        long downloadedBytes = 0L;
        long deadline = SystemClock.elapsedRealtime() + 90_000;
        try {
            while (SystemClock.elapsedRealtime() < deadline) {
                try (android.database.Cursor cursor =
                         manager.query(new android.app.DownloadManager.Query().setFilterById(downloadId))) {
                    if (cursor != null && cursor.moveToFirst()) {
                        finalStatus = cursor.getInt(
                            cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_STATUS));
                        downloadedBytes = cursor.getLong(
                            cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                        if (finalStatus == android.app.DownloadManager.STATUS_SUCCESSFUL) {
                            completed = true;
                            break;
                        }
                        if (finalStatus == android.app.DownloadManager.STATUS_FAILED) {
                            failureReason = cursor.getInt(
                                cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_REASON));
                            break;
                        }
                    }
                }
                SystemClock.sleep(500);
            }

            if (!completed) {
                throw new AssertionError(
                    "Android DownloadManager did not complete the image; status=" + finalStatus
                        + ", reason=" + failureReason + ", bytes=" + downloadedBytes);
            }

            android.net.Uri downloadedUri = manager.getUriForDownloadedFile(downloadId);
            if (downloadedUri == null) throw new AssertionError("Completed download has no content URI");
            byte[] header = new byte[8];
            int read;
            try (java.io.InputStream input = targetContext.getContentResolver().openInputStream(downloadedUri)) {
                if (input == null) throw new AssertionError("Downloaded image cannot be opened");
                read = input.read(header);
            }
            byte[] pngSignature = new byte[] {
                (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
            };
            if (read != pngSignature.length || !java.util.Arrays.equals(header, pngSignature)) {
                throw new AssertionError("Downloaded file is not a valid PNG image");
            }
        } finally {
            manager.remove(downloadId);
        }
    }

}
