package com.nextgenx.cybershield;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.HandlerThread;
import android.content.pm.ServiceInfo;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * User-visible background protection. Android does not expose every app screen,
 * file, QR scan, image view or permission event; this service monitors only
 * package permission metadata and network state exposed by Android.
 */
public final class LiveProtectionService extends Service {
    private static final String CHANNEL = "live_protection";
    private static final int NOTIFICATION_ID = 9100;
    private static final long CHECK_INTERVAL_MS = 90_000L;
    private HandlerThread workerThread;
    private Handler handler;
    private final Set<String> sensitive = new HashSet<>(Arrays.asList(
        "android.permission.READ_SMS", "android.permission.RECEIVE_SMS", "android.permission.SEND_SMS",
        "android.permission.READ_CONTACTS", "android.permission.WRITE_CONTACTS", "android.permission.GET_ACCOUNTS",
        "android.permission.READ_CALL_LOG", "android.permission.WRITE_CALL_LOG",
        "android.permission.RECORD_AUDIO", "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION", "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.CAMERA", "android.permission.READ_PHONE_STATE",
        "android.permission.READ_PHONE_NUMBERS", "android.permission.CALL_PHONE",
        "android.permission.BODY_SENSORS", "android.permission.MANAGE_EXTERNAL_STORAGE",
        "android.permission.READ_MEDIA_IMAGES", "android.permission.READ_MEDIA_VIDEO",
        "android.permission.SYSTEM_ALERT_WINDOW", "android.permission.REQUEST_INSTALL_PACKAGES"
    ));

    private final Runnable monitor = new Runnable() {
        @Override public void run() {
            try {
                checkPermissionChanges();
                checkNetworkState();
            } catch (Exception ignored) {
                // Keep the foreground monitor alive; Android may hide package metadata.
            }
            if (getSharedPreferences("live_protection", MODE_PRIVATE).getBoolean("enabled", true)) {
                handler.postDelayed(this, CHECK_INTERVAL_MS);
            } else {
                stopSelf();
            }
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        workerThread = new HandlerThread("CyberShieldMonitor");
        workerThread.start();
        handler = new Handler(workerThread.getLooper());
        createChannel();
        Notification notification = buildOngoingNotification("Watching Android-visible security signals");
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
        handler.post(monitor);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override public void onDestroy() {
        if (handler != null) handler.removeCallbacks(monitor);
        if (workerThread != null) workerThread.quitSafely();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Live protection", NotificationManager.IMPORTANCE_LOW));
        }
    }

    private Notification buildOngoingNotification(String message) {
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        android.app.PendingIntent pending = android.app.PendingIntent.getActivity(
            this, 9100, open, android.app.PendingIntent.FLAG_UPDATE_CURRENT |
                (Build.VERSION.SDK_INT >= 23 ? android.app.PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return builder.setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("CYBER-SHIELD • Live protection ON")
            .setContentText(message).setContentIntent(pending).setOngoing(true).build();
    }

    private Set<String> permissionSnapshot() {
        Set<String> snapshot = new HashSet<>();
        PackageManager pm = getPackageManager();
        List<PackageInfo> packages;
        if (Build.VERSION.SDK_INT >= 33) {
            packages = pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS));
        } else {
            packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS);
        }
        for (PackageInfo info : packages) {
            if (info.requestedPermissions == null) continue;
            for (int i = 0; i < info.requestedPermissions.length; i++) {
                String permission = info.requestedPermissions[i];
                if (!sensitive.contains(permission)) continue;
                boolean granted = info.requestedPermissionsFlags != null &&
                    i < info.requestedPermissionsFlags.length &&
                    (info.requestedPermissionsFlags[i] & PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0;
                snapshot.add(info.packageName + "|" + permission + "|" + (granted ? "1" : "0"));
            }
        }
        return snapshot;
    }

    private void checkPermissionChanges() {
        android.content.SharedPreferences prefs = getSharedPreferences("live_protection", MODE_PRIVATE);
        Set<String> current = permissionSnapshot();
        Set<String> previous = prefs.getStringSet("permission_snapshot", null);
        if (previous == null) {
            prefs.edit().putStringSet("permission_snapshot", current).apply();
            return;
        }
        java.util.ArrayList<String> changes = new java.util.ArrayList<>();
        for (String item : current) {
            if (previous.contains(item)) continue;
            String[] parts = item.split("\\|", 3);
            if (parts.length == 3 && "1".equals(parts[2])) {
                changes.add(parts[0] + " received " + parts[1].substring(parts[1].lastIndexOf('.') + 1));
            }
        }
        prefs.edit().putStringSet("permission_snapshot", current).apply();
        if (!changes.isEmpty()) {
            String detail = "Live permission monitor: " + changes;
            appendHistory(detail);
            postAlert("Sensitive permission change", changes.size() + " newly granted permission(s) need review.", detail, 9202);
        }
    }

    private void checkNetworkState() {
        ConnectivityManager cm = (ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        if (cm == null) return;
        Network network = cm.getActiveNetwork();
        NetworkCapabilities caps = network == null ? null : cm.getNetworkCapabilities(network);
        boolean captive = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);
        boolean wifi = caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        String state = caps == null ? "offline" : captive ? "captive-wifi" :
            wifi ? "wifi" : caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "mobile" :
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ? "vpn" : "other";
        android.content.SharedPreferences prefs = getSharedPreferences("live_protection", MODE_PRIVATE);
        String old = prefs.getString("network_state", "");
        if (!state.equals(old)) {
            prefs.edit().putString("network_state", state).putLong("network_state_changed", System.currentTimeMillis()).apply();
            if ("captive-wifi".equals(state)) {
                String detail = "Wi-Fi sign-in portal detected. Avoid entering banking passwords or OTPs on an unexpected captive portal.";
                appendHistory(detail);
                postAlert("Wi-Fi safety warning", "A captive Wi-Fi sign-in page was detected. Check the network before entering details.", detail, 9203);
            } else if (!old.isEmpty()) {
                appendHistory("Network changed: " + old + " → " + state);
            }
        }
    }

    private void appendHistory(String message) {
        android.content.SharedPreferences prefs = getSharedPreferences("scan_history", MODE_PRIVATE);
        String old = prefs.getString("items", "");
        String entry = System.currentTimeMillis() + "|" + message;
        String[] rows = (entry + "\n" + old).split("\n");
        StringBuilder saved = new StringBuilder();
        for (int i = 0; i < Math.min(100, rows.length); i++) {
            if (!rows[i].trim().isEmpty()) saved.append(rows[i]).append("\n");
        }
        prefs.edit().putString("items", saved.toString()).apply();
    }

    private void postAlert(String title, String summary, String detail, int id) {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        android.app.PendingIntent pending = android.app.PendingIntent.getActivity(
            this, id, open, android.app.PendingIntent.FLAG_UPDATE_CURRENT |
                (Build.VERSION.SDK_INT >= 23 ? android.app.PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        nm.notify(id, builder.setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("CYBER-SHIELD • " + title).setContentText(summary)
            .setStyle(new Notification.BigTextStyle().bigText(detail))
            .setContentIntent(pending).setAutoCancel(true).build());
    }
}
