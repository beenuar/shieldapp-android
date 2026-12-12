package com.nextgenx.cybershield;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Records newly installed packages for the next user-visible Scam History review.
 * Android sends this after installation; this receiver cannot prevent installation
 * or inspect another app's private data.
 */
public class InstalledAppReceiver extends BroadcastReceiver {
    private static final Set<String> REVIEW_PERMISSIONS = new HashSet<>(Arrays.asList(
        "android.permission.READ_SMS", "android.permission.RECEIVE_SMS", "android.permission.SEND_SMS",
        "android.permission.READ_CONTACTS", "android.permission.READ_CALL_LOG",
        "android.permission.RECORD_AUDIO", "android.permission.CAMERA",
        "android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.REQUEST_INSTALL_PACKAGES", "android.permission.SYSTEM_ALERT_WINDOW"
    ));

    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_PACKAGE_ADDED.equals(intent.getAction())) return;
        if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return;
        String packageName = intent.getData() == null ? null : intent.getData().getSchemeSpecificPart();
        if (packageName == null || packageName.equals(context.getPackageName())) return;

        String appLabel = packageName;
        String note = "New app installed; permission review pending.";
        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo info;
            if (Build.VERSION.SDK_INT >= 33) {
                info = pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS));
            } else {
                info = pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS);
            }
            if (info.applicationInfo != null) {
                CharSequence label = pm.getApplicationLabel(info.applicationInfo);
                if (label != null) appLabel = label.toString();
            }
            Set<String> found = new HashSet<>();
            if (info.requestedPermissions != null) {
                for (String permission : info.requestedPermissions) {
                    if (REVIEW_PERMISSIONS.contains(permission)) found.add(permission.substring(permission.lastIndexOf('.') + 1));
                }
            }
            note = found.isEmpty()
                ? "New app installed: " + appLabel + " — no selected high-sensitivity permission request found."
                : "New app installed: " + appLabel + " — review requested permissions: " + found;
        } catch (Exception ignored) {
            note = "New app installed: " + appLabel + " — Android did not expose its permission details.";
        }

        long now = System.currentTimeMillis();
        String line = now + "|" + note;
        android.content.SharedPreferences prefs = context.getSharedPreferences("scan_history", Context.MODE_PRIVATE);
        String old = prefs.getString("items", "");
        String[] lines = (line + "\n" + old).split("\n");
        StringBuilder saved = new StringBuilder();
        for (int i = 0; i < Math.min(8, lines.length); i++) {
            if (!lines[i].trim().isEmpty()) saved.append(lines[i]).append("\n");
        }
        prefs.edit().putString("items", saved.toString()).apply();
    }
}
