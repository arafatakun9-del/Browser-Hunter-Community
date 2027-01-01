package com.am.arafat.browserhunter;

import static org.junit.Assert.*;

import android.app.AlertDialog;
import android.content.res.Configuration;
import android.os.Looper;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.work.testing.WorkManagerTestInitHelper;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class AppFunctionalityTest {

    @Before
    public void initializeWorkManagerForRobolectric() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            ApplicationProvider.getApplicationContext()
        );
    }

    private void clickButtonAndProcess(AlertDialog dialog, int button) {
        dialog.getButton(button).performClick();
        // Android AlertController dispatches button callbacks and dismissal through
        // the main Handler. Robolectric 4.14.1 defaults to PAUSED Looper mode.
        Shadows.shadowOf(Looper.getMainLooper()).idleIfPaused();
    }

    private void clickMenuItemAndProcess(AlertDialog dialog, int index) {
        Shadows.shadowOf(dialog).clickOnItem(index);
        // Menu actions are posted after AlertDialog dismissal; advance Robolectric's
        // paused main looper so assertions observe the newly opened feature dialog.
        Shadows.shadowOf(Looper.getMainLooper()).idleIfPaused();
    }

    private AlertDialog latestDialog() {
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("Expected the feature to open a dialog", dialog);
        assertTrue("Expected dialog to be showing", dialog.isShowing());
        return dialog;
    }

    private String dialogText(AlertDialog dialog, int viewId) {
        TextView view = dialog.findViewById(viewId);
        return view == null || view.getText() == null ? "" : view.getText().toString();
    }

    private String dialogTitle(AlertDialog dialog) {
        CharSequence title = Shadows.shadowOf(dialog).getTitle();
        return title == null ? "" : title.toString();
    }

    @Test
    public void activityLaunchesAndPrimaryControlsRespondToClicks() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                assertNotNull(activity.findViewById(R.id.addressBar));
                assertNotNull(activity.findViewById(R.id.homeContent));
                assertNotNull(activity.findViewById(R.id.portraitLogo));

                int[] clickableIds = {
                    R.id.homeTitle, R.id.backButton, R.id.forwardButton,
                    R.id.homeButton, R.id.menuButton
                };
                for (int id : clickableIds) {
                    View control = activity.findViewById(id);
                    assertNotNull("Missing control id " + id, control);
                    control.performClick();
                }

                View shield = activity.findViewById(R.id.shieldButton);
                assertNotNull(shield);
                shield.performClick();
                assertTrue(dialogText(latestDialog(), android.R.id.message).contains("Protection:"));
                latestDialog().dismiss();
            });
        }
    }

    @Test
    public void premiumHomeBrandingAndQuickLaunchArePresent() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals("ARAFAT THE HUNTER",
                    ((android.widget.TextView) activity.findViewById(R.id.hunterBrandTitle)).getText().toString());
                assertTrue(activity.findViewById(R.id.hunterTagline).isShown());
                android.widget.GridLayout shortcuts = activity.findViewById(R.id.quickDialGrid);
                assertNotNull(shortcuts);
                assertEquals("The home screen must keep four quick-launch slots", 4, shortcuts.getChildCount());
                assertTrue(activity.findViewById(R.id.shortcutGoogle).hasOnClickListeners());
                assertTrue(activity.findViewById(R.id.shortcutYouTube).hasOnClickListeners());
                assertTrue(activity.findViewById(R.id.shortcutFacebook).hasOnClickListeners());
                assertTrue(activity.findViewById(R.id.shortcutAdd).hasOnClickListeners());
                assertTrue(activity.findViewById(R.id.shieldButton).getContentDescription().toString()
                    .contains("Shield"));
                assertTrue(activity.findViewById(R.id.menuButton).getContentDescription().toString()
                    .contains("Settings"));
            });
        }
    }

    @Test
    public void menuPagesOpenAndNavigate() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.menuButton).performClick();

                AlertDialog page1 = latestDialog();
                assertTrue(dialogTitle(page1).contains("Page 1 of 3"));
                assertEquals("Next", page1.getButton(AlertDialog.BUTTON_POSITIVE).getText().toString());
                clickButtonAndProcess(page1, AlertDialog.BUTTON_POSITIVE);
                assertFalse("The first page must close after Next", page1.isShowing());

                AlertDialog page2 = latestDialog();
                assertNotSame("Next must replace the previous dialog", page1, page2);
                assertTrue(dialogTitle(page2).contains("Page 2 of 3"));
                assertEquals("Previous", page2.getButton(AlertDialog.BUTTON_NEGATIVE).getText().toString());

                clickButtonAndProcess(page2, AlertDialog.BUTTON_NEGATIVE);
                assertFalse("The second page must close after Previous", page2.isShowing());

                AlertDialog returnedPage1 = latestDialog();
                assertNotSame("Previous must create the first page again", page2, returnedPage1);
                assertTrue(dialogTitle(returnedPage1).contains("Page 1 of 3"));

                clickButtonAndProcess(returnedPage1, AlertDialog.BUTTON_POSITIVE);
                AlertDialog returnedPage2 = latestDialog();
                assertTrue(dialogTitle(returnedPage2).contains("Page 2 of 3"));
                clickButtonAndProcess(returnedPage2, AlertDialog.BUTTON_POSITIVE);
                assertFalse("The second page must close after Next", returnedPage2.isShowing());

                AlertDialog page3 = latestDialog();
                assertNotSame("Next must replace the previous dialog", returnedPage2, page3);
                assertTrue(dialogTitle(page3).contains("Page 3 of 3"));
                assertEquals("Close", page3.getButton(AlertDialog.BUTTON_POSITIVE).getText().toString());
                clickButtonAndProcess(page3, AlertDialog.BUTTON_POSITIVE);
                assertFalse("Close must dismiss the final menu page", page3.isShowing());
            });
        }
    }

    @Test
    public void settingsMenuItemOpensRealSettingsDialog() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.menuButton).performClick();

                AlertDialog menu = latestDialog();
                ListView items = menu.getListView();
                assertNotNull(items);
                assertEquals("Main menu should contain eleven entries", 11, items.getAdapter().getCount());
                assertEquals("Tabs must be available inside Settings", "Tabs", items.getAdapter().getItem(0).toString());
                assertEquals("Refresh / Stop must be available inside Settings", "Refresh / Stop", items.getAdapter().getItem(1).toString());
                clickMenuItemAndProcess(menu, 10);

                AlertDialog settings = latestDialog();
                assertNotSame("Settings selection must replace the menu", menu, settings);
                assertEquals("Settings", dialogTitle(settings));
                assertEquals("Settings should expose all five implemented options, including Internet Center",
                    5, settings.getListView().getAdapter().getCount());
                assertEquals("Background updates should be visible and opt-in",
                    "Background updates: Off", settings.getListView().getAdapter().getItem(3).toString());
                assertEquals("Internet Center should remain accessible from Settings",
                    "Internet Center", settings.getListView().getAdapter().getItem(4).toString());
                settings.dismiss();
            });
        }
    }

    @Test
    public void settingsMenuUsesGlassDialogBackdrop() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.menuButton).performClick();
                AlertDialog menu = latestDialog();
                assertNotNull("Settings panel dialog should be displayed", menu.getWindow());
                assertEquals("Settings panel should use the configured glass backdrop dim",
                    0.68f, menu.getWindow().getAttributes().dimAmount, 0.01f);
                assertTrue("Settings panel should dim the content behind it",
                    (menu.getWindow().getAttributes().flags &
                        android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND) != 0);
                menu.dismiss();

                try {
                    java.lang.reflect.Method action =
                        MainActivity.class.getDeclaredMethod("runMenuAction", String.class);
                    action.setAccessible(true);
                    action.invoke(activity, "Tabs");
                } catch (Exception error) {
                    throw new AssertionError("Tabs dialog should open from Settings", error);
                }
                AlertDialog tabs = latestDialog();
                assertNotNull("Tabs dialog should be displayed", tabs.getWindow());
                assertEquals("Tabs should share the glass dialog dim treatment",
                    0.68f, tabs.getWindow().getAttributes().dimAmount, 0.01f);
                tabs.dismiss();
            });
        }
    }

    @Test
    public void secondaryMenuFeaturesAreReachableWithoutCrashing() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.menuButton).performClick();

                AlertDialog page1 = latestDialog();
                clickButtonAndProcess(page1, AlertDialog.BUTTON_POSITIVE);
                assertFalse("The first page must close after Next", page1.isShowing());

                AlertDialog page2 = latestDialog();
                assertNotSame("Second page must be a newly displayed dialog", page1, page2);
                assertEquals("Second menu page should contain twelve entries",
                    12, page2.getListView().getAdapter().getCount());
                clickButtonAndProcess(page2, AlertDialog.BUTTON_POSITIVE);
                assertFalse("The second page must close after Next", page2.isShowing());

                AlertDialog page3 = latestDialog();
                assertNotSame("Third page must be a newly displayed dialog", page2, page3);
                assertEquals("Third menu page should contain seven entries",
                    7, page3.getListView().getAdapter().getCount());
                assertEquals("Background audio toggle should be the last page-three item",
                    "Background audio", page3.getListView().getAdapter().getItem(6).toString());
                Shadows.shadowOf(page3).clickOnItem(1);
                Shadows.shadowOf(Looper.getMainLooper()).idleIfPaused();
                assertFalse("Selecting a menu action should close its menu dialog", page3.isShowing());
            });
        }
    }
    @Test
    public void backgroundAudioIsOptInAndPersistsPreference() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                assertFalse(activity.getSharedPreferences("browser_hunter_data", 0)
                    .getBoolean("background_audio_enabled", false));
                java.lang.reflect.Method action;
                try {
                    action = MainActivity.class.getDeclaredMethod("runMenuAction", String.class);
                    action.setAccessible(true);
                    action.invoke(activity, "Background audio");
                } catch (Exception error) {
                    throw new AssertionError("Background audio action should be callable", error);
                }
                assertTrue(activity.getSharedPreferences("browser_hunter_data", 0)
                    .getBoolean("background_audio_enabled", false));
                try {
                    action.invoke(activity, "Background audio");
                } catch (Exception error) {
                    throw new AssertionError("Background audio action should be callable when disabling", error);
                }
                assertFalse(activity.getSharedPreferences("browser_hunter_data", 0)
                    .getBoolean("background_audio_enabled", true));
            });
        }
    }

    @Test
    public void pictureInPictureUiVisibilityTracksMode() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(R.id.root);
                assertNotNull(root);
                activity.onPictureInPictureModeChanged(true, new Configuration());
                assertEquals("Browser controls must be hidden in PiP", View.GONE, root.getVisibility());
                activity.onPictureInPictureModeChanged(false, new Configuration());
                assertEquals("Browser controls must return after PiP", View.VISIBLE, root.getVisibility());
            });
        }
    }

    @Test
    public void floatingWindowActionRequiresAnActiveFullscreenVideo() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                try {
                    java.lang.reflect.Method action =
                        MainActivity.class.getDeclaredMethod("runMenuAction", String.class);
                    action.setAccessible(true);
                    action.invoke(activity, "Floating window (PiP)");
                } catch (Exception error) {
                    throw new AssertionError("PiP menu action should fail safely without active video", error);
                }
                assertFalse("PiP must not be entered without an active fullscreen video",
                    activity.isInPictureInPictureMode());
            });
        }
    }

    @Test
    public void dataSaverTogglePersistsAndCanBeDisabled() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                android.content.SharedPreferences prefs =
                    activity.getSharedPreferences("browser_hunter_data", 0);
                assertFalse(prefs.getBoolean("data_saver_enabled", false));
                try {
                    java.lang.reflect.Method action =
                        MainActivity.class.getDeclaredMethod("runMenuAction", String.class);
                    action.setAccessible(true);
                    action.invoke(activity, "Smart Data Saver");
                    assertTrue(prefs.getBoolean("data_saver_enabled", false));
                    action.invoke(activity, "Smart Data Saver");
                    assertFalse(prefs.getBoolean("data_saver_enabled", true));
                } catch (Exception error) {
                    throw new AssertionError("Data Saver toggle should work in both directions", error);
                }
            });
        }
    }

    @Test
    public void websiteSecurityMonitorIsReachableFromTheSecondMenuPage() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.menuButton).performClick();
                AlertDialog first = latestDialog();
                clickButtonAndProcess(first, AlertDialog.BUTTON_POSITIVE);
                AlertDialog second = latestDialog();
                assertEquals("Website security monitor should be the fifth item on page two",
                    "Website permissions & security", second.getListView().getAdapter().getItem(4).toString());
                clickMenuItemAndProcess(second, 4);
                AlertDialog monitor = latestDialog();
                assertEquals("Website security & permissions", dialogTitle(monitor));
                assertTrue(dialogText(monitor, android.R.id.message).contains("No active website"));
            });
        }
    }



    @Test
    public void offlineArchivesDisableScriptsAndRestoreNormalWebSettings() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                try {
                    java.io.File directory = activity.getExternalFilesDir("saved-pages");
                    if (directory == null) directory = activity.getFilesDir();
                    assertTrue("Saved-pages directory should be creatable",
                        directory.exists() || directory.mkdirs());
                    java.io.File archive = new java.io.File(directory, "security-regression.mhtml");
                    try (java.io.FileOutputStream output = new java.io.FileOutputStream(archive)) {
                        output.write("From: <Saved by Browser Hunter>\\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    }

                    activity.getSharedPreferences("browser_hunter_data", 0).edit()
                        .putStringSet("saved_pages", java.util.Collections.singleton(archive.getAbsolutePath()))
                        .commit();

                    java.lang.reflect.Method show = MainActivity.class.getDeclaredMethod("showOfflinePages");
                    show.setAccessible(true);
                    show.invoke(activity);
                    AlertDialog savedPages = latestDialog();
                    Shadows.shadowOf(savedPages).clickOnItem(0);

                    java.lang.reflect.Field browserField = MainActivity.class.getDeclaredField("browser");
                    browserField.setAccessible(true);
                    android.webkit.WebView webView = (android.webkit.WebView) browserField.get(activity);
                    assertNotNull("Opening a saved archive should create the browser view", webView);
                    assertFalse("Untrusted archived HTML must not execute JavaScript",
                        webView.getSettings().getJavaScriptEnabled());
                    assertTrue("The app-owned archive needs scoped file access to render",
                        webView.getSettings().getAllowFileAccess());

                    java.lang.reflect.Method load = MainActivity.class.getDeclaredMethod("loadAddress", String.class);
                    load.setAccessible(true);
                    load.invoke(activity, "https://example.com");
                    assertFalse("Normal web browsing must disable local file access",
                        webView.getSettings().getAllowFileAccess());
                    assertTrue("Normal web browsing should restore the user's JavaScript setting",
                        webView.getSettings().getJavaScriptEnabled());
                } catch (Exception error) {
                    throw new AssertionError("Offline archive security policy should be enforced", error);
                }
            });
        }
    }

}
