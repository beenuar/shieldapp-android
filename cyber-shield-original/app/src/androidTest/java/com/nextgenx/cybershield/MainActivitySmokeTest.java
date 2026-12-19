package com.nextgenx.cybershield;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MainActivitySmokeTest {
    private static boolean containsTextPart(View view, String expectedPart) {
        if (view instanceof TextView && ((TextView) view).getText().toString().contains(expectedPart)) return true;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (containsTextPart(group.getChildAt(i), expectedPart)) return true;
            }
        }
        return false;
    }

    private static Button findButton(View view, String label) {
        if (view instanceof Button && label.contentEquals(((Button) view).getText())) return (Button) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                Button found = findButton(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test public void homeScreenShowsPhaseOneToolsAndMainScan() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                View decor = activity.getWindow().getDecorView();
                assertTrue(containsTextPart(decor, "CYBER-SHIELD"));
                assertNotNull(findButton(decor, "SCAN MY DEVICE"));
                assertNotNull(findButton(decor, "▦  Scan a QR code"));
                assertNotNull(findButton(decor, "⬇  Check an APK file"));
                assertNotNull(findButton(decor, "↗  Check a website link"));
                assertNotNull(findButton(decor, "🔔  New app install alerts"));
                assertNotNull(findButton(decor, "＋  Turn on permission change alerts"));
                assertNotNull(findButton(decor, "Set up adult-content blocking"));
                assertNotNull(findButton(decor, "Choose a folder for extra APK checks"));
                assertEquals(0xFFFFFBF0, activity.getWindow().getStatusBarColor());
            });
        }
    }

    @Test public void mainScanShowsInstalledAppAndDeviceSecuritySections() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                Button scan = findButton(activity.getWindow().getDecorView(), "SCAN MY DEVICE");
                assertNotNull(scan);
                scan.performClick();
                View decor = activity.getWindow().getDecorView();
                assertTrue(containsTextPart(decor, "Device scan complete"));
                assertTrue(containsTextPart(decor, "INSTALLED APP REVIEW"));
                assertTrue(containsTextPart(decor, "Installed apps checked:"));
                assertTrue(containsTextPart(decor, "PHONE SECURITY"));
            });
        }
    }

    @Test public void qrAndPermissionToolsAreVisibleWithoutLeavingSimpleHome() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                View decor = activity.getWindow().getDecorView();
                assertNotNull(findButton(decor, "▦  Scan a QR code"));
                assertNotNull(findButton(decor, "＋  Turn on permission change alerts"));
                assertTrue(containsTextPart(decor, "QUICK PROTECTION TOOLS"));
            });
        }
    }
}
