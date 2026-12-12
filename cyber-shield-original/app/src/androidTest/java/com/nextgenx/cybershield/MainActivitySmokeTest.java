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
    private static boolean containsText(View view, String expected) {
        if (view instanceof TextView && expected.contentEquals(((TextView) view).getText())) {
            return true;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (containsText(group.getChildAt(i), expected)) return true;
            }
        }
        return false;
    }

    private static boolean containsTextPart(View view, String expectedPart) {
        if (view instanceof TextView && ((TextView) view).getText().toString().contains(expectedPart)) {
            return true;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (containsTextPart(group.getChildAt(i), expectedPart)) return true;
            }
        }
        return false;
    }

    private static Button findButton(View view, String label) {
        if (view instanceof Button && label.contentEquals(((Button) view).getText())) {
            return (Button) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                Button found = findButton(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test public void homeScreenShowsAllPrimaryTools() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                View decor = activity.getWindow().getDecorView();
                assertTrue(containsTextPart(decor, "CYBER-SHIELD"));
                assertNotNull(findButton(decor, "SCAN INSTALLED APPS"));
                assertNotNull(findButton(decor, "SCAN AN APK FILE"));
                assertNotNull(findButton(decor, "CHECK WI-FI / NETWORK"));
                assertNotNull(findButton(decor, "CHECK DEVICE SECURITY"));
                assertNotNull(findButton(decor, "CHECK A WEBSITE LINK"));
                assertNotNull(findButton(decor, "SCAN QR CODE"));
                assertNotNull(findButton(decor, "CLEAR SCAN HISTORY"));
            });
        }
    }

    @Test public void deviceCheckKeepsItsFindingsVisibleAfterHistoryRefresh() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                Button check = findButton(activity.getWindow().getDecorView(), "CHECK DEVICE SECURITY");
                assertNotNull(check);
                check.performClick();
                assertTrue(containsText(activity.getWindow().getDecorView(), "Device security check complete"));
                assertTrue(containsText(activity.getWindow().getDecorView(), "Android version: "
                        + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")"));
            });
        }
    }

    @Test public void installedAppAuditRunsWithoutCrashing() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                Button scan = findButton(activity.getWindow().getDecorView(), "SCAN INSTALLED APPS");
                assertNotNull(scan);
                scan.performClick();
                assertTrue(containsText(activity.getWindow().getDecorView(), "App permission scan complete"));
                assertTrue(containsText(activity.getWindow().getDecorView(),
                        "A permission request is not proof of malware. Check whether the app's purpose justifies it."));
            });
        }
    }
}
