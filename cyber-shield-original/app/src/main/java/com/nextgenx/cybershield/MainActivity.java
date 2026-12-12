package com.nextgenx.cybershield;

import android.app.Activity;
import android.os.Bundle;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout root, results;
    private TextView status, summary;
    private int scanned = 0, flagged = 0;
    private final Set<String> sensitive = new HashSet<>(Arrays.asList(
        "android.permission.READ_SMS", "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS", "android.permission.READ_CONTACTS",
        "android.permission.READ_CALL_LOG", "android.permission.RECORD_AUDIO",
        "android.permission.ACCESS_FINE_LOCATION", "android.permission.CAMERA"
    ));

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(8, 16, 31));
        getWindow().setNavigationBarColor(Color.rgb(8, 16, 31));
        buildHome();
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(color); if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }
    private void buildHome() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(1);
        root.setPadding(22, 24, 22, 30); root.setBackgroundColor(Color.rgb(8,16,31));
        scroll.addView(root); setContentView(scroll);
        TextView brand = text("◈  CYBER-SHIELD", 24, Color.WHITE, true);
        root.addView(brand);
        TextView sub = text("Simple security. Clear control.", 13, 0xFF9FB0C8, false);
        root.addView(sub); gap(22);
        LinearLayout hero = new LinearLayout(this); hero.setOrientation(1);
        hero.setPadding(20,20,20,20); hero.setBackground(bg(0xFF14243B,22));
        TextView shield = text("🛡", 38, Color.WHITE, true); hero.addView(shield);
        hero.addView(text("Your device security",20,Color.WHITE,true));
        status = text("Ready to check installed apps",14,0xFFB7C7DC,false); hero.addView(status);
        summary = text("No scan has been run yet.",13,0xFF8FA6C2,false); hero.addView(summary);
        root.addView(hero); gap(16);
        Button scan = button("SCAN INSTALLED APPS");
        scan.setOnClickListener(v -> scanApps()); root.addView(scan);
        gap(12);
        root.addView(text("SECURITY TOOLS",12,0xFF6FA8FF,true)); gap(8);
        toolCard("App permission check","Review sensitive permissions requested by launchable apps.");
        toolCard("Safe browsing tips","Avoid unknown links, APK files and urgent payment requests.");
        toolCard("QR safety","Check the destination before opening a QR-code link.");
        toolCard("Wi-Fi safety","Prefer WPA2/WPA3 networks and avoid sensitive activity on open Wi-Fi.");
        gap(14);
        root.addView(text("SCAN RESULTS",12,0xFF6FA8FF,true));
        results = new LinearLayout(this); results.setOrientation(1); root.addView(results);
        gap(16);
        TextView plan = text("FULL PROTECTION  •  ₹10 / month",18,Color.WHITE,true);
        root.addView(plan);
        root.addView(text("Subscription activation will be added after Play Billing and server-side verification are configured. No payment is taken in this build.",12,0xFF9FB0C8,false));
        gap(12);
        root.addView(text("This first build checks visible installed apps for selected sensitive permissions. It is not a real-time antivirus and cannot guarantee detection of all malware.",11,0xFF73869F,false));
    }
    private void gap(int h) { View v = new View(this); root.addView(v,new LinearLayout.LayoutParams(1,h)); }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.WHITE);
        b.setTextSize(14); b.setAllCaps(false); b.setBackground(bg(0xFF1769E0,16));
        return b;
    }
    private void toolCard(String title, String desc) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(1); c.setPadding(16,14,16,14);
        c.setBackground(bg(0xFF122137,16));
        TextView h=text(title,16,Color.WHITE,true); c.addView(h);
        TextView p=text(desc,12,0xFF9FB0C8,false); c.addView(p);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=9; root.addView(c,lp);
    }
    private void scanApps() {
        results.removeAllViews(); scanned=0; flagged=0;
        status.setText("Scanning app permissions…");
        PackageManager pm=getPackageManager();
        Intent launcher=new Intent(Intent.ACTION_MAIN,null); launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps=pm.queryIntentActivities(launcher,0);
        Set<String> seen=new HashSet<>();
        for (ResolveInfo ri:apps) {
            String pkg=ri.activityInfo.packageName;
            if (!seen.add(pkg) || pkg.equals(getPackageName())) continue;
            scanned++;
            try {
                PackageInfo pi=pm.getPackageInfo(pkg,PackageManager.GET_PERMISSIONS);
                List<String> found=new ArrayList<>();
                if (pi.requestedPermissions!=null) for(String p:pi.requestedPermissions) if(sensitive.contains(p)) found.add(p.substring(p.lastIndexOf('.')+1).replace('_',' ').toLowerCase(Locale.US));
                if (!found.isEmpty()) {
                    flagged++;
                    TextView row=text("⚠  "+ri.loadLabel(pm)+"\n    Sensitive permissions: "+String.join(", ",found),13,0xFFFFC66D,false);
                    row.setPadding(12,10,12,10); row.setBackground(bg(0xFF2A2630,12));
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=7; results.addView(row,lp);
                }
            } catch(Exception ignored) {}
        }
        status.setText("Scan complete");
        summary.setText(scanned+" launchable apps checked • "+flagged+" request selected sensitive permissions");
        if(flagged==0) results.addView(text("No selected sensitive permissions found in visible apps.",13,0xFF7DDBB0,false));
        else results.addView(text("A permission is not proof of malware. Review whether each app genuinely needs it.",12,0xFF9FB0C8,false));
    }
}
