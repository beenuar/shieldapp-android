package com.nextgenx.cybershield;

import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.content.pm.*;
import android.net.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.View;
import android.view.Gravity;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Pattern;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

public class MainActivity extends Activity {
    private LinearLayout root, results, history;
    private ScrollView page;
    private TextView status, summary;
    private String latestReport = "CYBER-SHIELD security report";
    private static final int PICK_APK = 4102;
    private static final int PICK_FILE = 4103;
    private static final int PICK_FOLDER = 4104;
    private final int BG=0xFF08101F, PANEL=0xFF14243B, BLUE=0xFF1769E0, MUTED=0xFF9FB0C8;
    private final Set<String> sensitive = new HashSet<>(Arrays.asList(
        "android.permission.READ_SMS","android.permission.RECEIVE_SMS","android.permission.SEND_SMS","android.permission.RECEIVE_MMS",
        "android.permission.READ_CONTACTS","android.permission.WRITE_CONTACTS","android.permission.GET_ACCOUNTS",
        "android.permission.READ_CALL_LOG","android.permission.WRITE_CALL_LOG","android.permission.PROCESS_OUTGOING_CALLS",
        "android.permission.READ_CALENDAR","android.permission.WRITE_CALENDAR",
        "android.permission.RECORD_AUDIO","android.permission.ACCESS_FINE_LOCATION","android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION","android.permission.CAMERA","android.permission.READ_PHONE_STATE",
        "android.permission.READ_PHONE_NUMBERS","android.permission.CALL_PHONE","android.permission.BODY_SENSORS",
        "android.permission.READ_EXTERNAL_STORAGE","android.permission.MANAGE_EXTERNAL_STORAGE",
        "android.permission.READ_MEDIA_IMAGES","android.permission.READ_MEDIA_VIDEO","android.permission.READ_MEDIA_AUDIO",
        "android.permission.SYSTEM_ALERT_WINDOW","android.permission.WRITE_SETTINGS","android.permission.REQUEST_INSTALL_PACKAGES"
    ));

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7201);
        }
        buildHome();
    }
    private GradientDrawable bg(int color,int radius) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d; }
    private String joinStrings(Iterable<String> values,String delimiter) {
        StringBuilder out=new StringBuilder();
        for(String value:values) {
            if(out.length()>0)out.append(delimiter);
            out.append(value);
        }
        return out.toString();
    }
    private TextView text(String s,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(null,Typeface.BOLD); t.setPadding(0,2,0,2); return t;
    }
    private void gap(int h) { View v=new View(this); root.addView(v,new LinearLayout.LayoutParams(1,h)); }
    private Button button(String s,Runnable action) {
        Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(14); b.setAllCaps(false);
        b.setBackground(bg(BLUE,16)); b.setOnClickListener(v->action.run()); return b;
    }
    private void addButton(String label,Runnable action) {
        Button b=button(label,action); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=9; root.addView(b,p);
    }
    private void section(String title) { gap(14); root.addView(text(title,12,0xFF6FA8FF,true)); gap(7); }
    private void card(String title,String desc) {
        LinearLayout c=new LinearLayout(this); c.setOrientation(1); c.setPadding(15,12,15,12); c.setBackground(bg(PANEL,15));
        c.addView(text(title,15,Color.WHITE,true)); c.addView(text(desc,12,MUTED,false));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=8; root.addView(c,lp);
    }
    private void buildHome() {
        LinearLayout shell=new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(BG);
        page=new ScrollView(this);
        root=new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(20,22,20,24);
        root.setBackgroundColor(BG);
        page.addView(root,new ScrollView.LayoutParams(-1,-2));
        shell.addView(page,new LinearLayout.LayoutParams(-1,0,1f));

        root.addView(text("◈  CYBER-SHIELD",25,Color.WHITE,true));
        root.addView(text("One scan. A clearer view of your device.",13,MUTED,false));
        gap(18);
        LinearLayout hero=new LinearLayout(this);
        hero.setOrientation(1); hero.setPadding(18,18,18,18); hero.setBackground(bg(PANEL,20));
        hero.addView(text("🛡",38,Color.WHITE,true));
        hero.addView(text("SCAM MY DEVICE",21,Color.WHITE,true));
        status=text("Protection check is ready",14,0xFFB7C7DC,false); hero.addView(status);
        summary=text("Tap the single button below to check visible installed apps, device security and network status.",12,MUTED,false); hero.addView(summary);
        root.addView(hero);

        section("WHAT THE DEVICE SCAN CHECKS");
        card("Installed apps","Reviews Android-visible apps for selected sensitive permission requests. A permission request is a review signal, not proof of a scam.");
        card("Device security","Checks Android version, security patch date and whether a secure screen lock is enabled.");
        card("Network status","Checks whether Wi-Fi, mobile data or VPN transport is active. It does not certify router safety.");
        card("Files and APKs","Android requires the owner to select files or folders for access. This build does not silently read every private file or inspect other apps' private storage.");
        TextView chooseApk=text("Tap here to choose and inspect an APK file",12,0xFF6FA8FF,true);
        chooseApk.setPadding(4,4,4,10);
        chooseApk.setOnClickListener(v->pickApk());
        root.addView(chooseApk);
        TextView chooseFile=text("Choose any downloaded file for a safety check",12,0xFF6FA8FF,true);
        chooseFile.setPadding(4,4,4,10);
        chooseFile.setOnClickListener(v->pickAnyFile());
        root.addView(chooseFile);
        TextView watchFolder=text("Select a Downloads folder for periodic background checks",12,0xFF6FA8FF,true);
        watchFolder.setPadding(4,4,4,10);
        watchFolder.setOnClickListener(v->pickWatchFolder());
        root.addView(watchFolder);
        String watched=getSharedPreferences("folder_watch",0).getString("tree_name",null);
        if(watched!=null) {
            root.addView(text("Background folder watch: "+watched+" (checks approximately every 15 minutes; Android may defer)",11,MUTED,false));
            TextView stopWatch=text("Turn off folder monitoring",11,0xFFFFC66D,true);
            stopWatch.setPadding(4,4,4,10);
            stopWatch.setOnClickListener(v->stopFolderWatch());
            root.addView(stopWatch);
        }
        TextView share=text("Share latest security report",12,0xFF6FA8FF,true);
        share.setPadding(4,4,4,10);
        share.setOnClickListener(v->shareReport());
        root.addView(share);

        section("LATEST SCAN REPORT");
        results=new LinearLayout(this); results.setOrientation(1); root.addView(results);
        results.addView(text("No device scan has been run yet.",12,MUTED,false));
        section("SCAM HISTORY");
        history=new LinearLayout(this); history.setOrientation(1); root.addView(history); showHistory();
        gap(12);
        section("ADULT CONTENT PROTECTION");
        TextView filterInfo=text("Optional system DNS filter. When enabled, Android asks for VPN permission and DNS requests are sent to CleanBrowsing Family Filter, which blocks many adult and malicious domains. This is not perfect: browser Secure DNS/DoH, another VPN, direct-IP access or unsupported DNS traffic can bypass it. DNS lookups are processed by the filtering provider.",12,MUTED,false);
        root.addView(filterInfo);
        TextView filterToggle=text(getSharedPreferences("adult_filter",0).getBoolean("enabled",false)?"●  TURN OFF ADULT CONTENT FILTER":"○  ENABLE ADULT CONTENT FILTER",13,0xFF7DDBB0,true);
        filterToggle.setPadding(4,12,4,12);
        filterToggle.setOnClickListener(v->toggleAdultFilter());
        root.addView(filterToggle);
        root.addView(text("Local checks • No payment • No silent file upload",11,0xFF71849E,false));

        Button scan=button("SCAM MY DEVICE",this::runScamDeviceScan);
        scan.setTextSize(18); scan.setTypeface(null,Typeface.BOLD); scan.setPadding(12,15,12,15);
        LinearLayout.LayoutParams scanLp=new LinearLayout.LayoutParams(-1,-2);
        scanLp.setMargins(18,10,18,18); shell.addView(scan,scanLp);
        setContentView(shell);
    }

    private void toggleAdultFilter() {
        android.content.SharedPreferences prefs=getSharedPreferences("adult_filter",0);
        boolean enabled=prefs.getBoolean("enabled",false);
        if(enabled) {
            Intent stop=new Intent(this,AdultFilterVpnService.class);
            stop.setAction(AdultFilterVpnService.ACTION_STOP);
            if(android.os.Build.VERSION.SDK_INT>=26) startForegroundService(stop); else startService(stop);
            prefs.edit().putBoolean("enabled",false).apply();
            Toast.makeText(this,"Adult-content DNS filter turned off.",Toast.LENGTH_SHORT).show();
            buildHome();
            return;
        }
        Intent consent=android.net.VpnService.prepare(this);
        if(consent!=null) startActivityForResult(consent,7202);
        else startAdultFilterService();
    }

    private void startAdultFilterService() {
        try {
            Intent start=new Intent(this,AdultFilterVpnService.class);
            start.setAction(AdultFilterVpnService.ACTION_START);
            if(android.os.Build.VERSION.SDK_INT>=26) startForegroundService(start); else startService(start);
            getSharedPreferences("adult_filter",0).edit().putBoolean("enabled",true).apply();
            Toast.makeText(this,"Adult-content DNS filter enabled.",Toast.LENGTH_LONG).show();
            buildHome();
        } catch(Exception e) {
            Toast.makeText(this,"Could not start content filter: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }

    private void runScamDeviceScan() {
        if(status!=null) status.setText("Scanning device-visible security signals…");
        if(results!=null) results.removeAllViews();
        scanApps();
        final String appReport=latestReport;
        results.addView(text("DEVICE SECURITY",13,0xFF6FA8FF,true));
        android.app.KeyguardManager km=(android.app.KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        boolean lock=km!=null && km.isDeviceSecure();
        String patch=android.os.Build.VERSION.SECURITY_PATCH;
        results.addView(text("Android "+android.os.Build.VERSION.RELEASE+" • API "+android.os.Build.VERSION.SDK_INT,12,Color.WHITE,false));
        results.addView(text("Security patch: "+(patch==null||patch.isEmpty()?"Not reported":patch),12,MUTED,false));
        results.addView(text("Secure screen lock: "+(lock?"Enabled":"Not detected"),12,lock?0xFF7DDBB0:0xFFFFC66D,false));

        results.addView(text("NETWORK STATUS",13,0xFF6FA8FF,true));
        ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        Network active=cm==null?null:cm.getActiveNetwork();
        NetworkCapabilities caps=active==null?null:cm.getNetworkCapabilities(active);
        boolean wifi=caps!=null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        boolean cell=caps!=null && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        boolean vpn=caps!=null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
        results.addView(text("Connection: "+(caps==null?"Offline":wifi?"Wi-Fi":cell?"Mobile data":vpn?"VPN":"Other"),12,Color.WHITE,false));
        results.addView(text("VPN transport: "+(vpn?"Detected":"Not detected"),12,MUTED,false));

        latestReport=appReport+"\n\nDEVICE SECURITY\nAndroid: "+android.os.Build.VERSION.RELEASE+" / API "+android.os.Build.VERSION.SDK_INT+
            "\nSecurity patch: "+patch+"\nSecure screen lock: "+lock+
            "\n\nNETWORK STATUS\nConnection: "+(caps==null?"Offline":wifi?"Wi-Fi":cell?"Mobile data":vpn?"VPN":"Other")+
            "\nVPN transport: "+vpn+
            "\n\nSCOPE: Android-visible installed apps, selected permission indicators, device posture and connection type only. This is not a complete malware scan or a guarantee of safety.";
        setStatus("Device scan complete","App permissions, device security and network status were checked. Review findings below.");
        results.addView(text("SCOPE LIMIT",11,MUTED,false));
        results.addView(text("Android limits package visibility and access to private app data. This scan cannot guarantee detection of every scam, malware file or website.",11,MUTED,false));
        saveHistory("SCAM MY DEVICE: app, device and network checks completed");
    }
    private void setStatus(String s,String detail) { status.setText(s); summary.setText(detail); }
    private void saveHistory(String s) {
        android.content.SharedPreferences p=getSharedPreferences("scan_history",0);
        String old=p.getString("items","");
        String now=System.currentTimeMillis()+"|"+s;
        String[] lines=(now+"\n"+old).split("\n");
        StringBuilder b=new StringBuilder(); for(int i=0;i<Math.min(100,lines.length);i++) if(!lines[i].trim().isEmpty()) b.append(lines[i]).append("\n");
        p.edit().putString("items",b.toString()).apply(); showHistory();
        if(page!=null && results!=null) results.post(() -> page.smoothScrollTo(0,results.getTop()));
    }
    private void showHistory() {
        if(history==null)return; history.removeAllViews();
        String[] items=getSharedPreferences("scan_history",0).getString("items","").split("\n");
        boolean any=false;
        for(String item:items) { if(item.trim().isEmpty())continue; any=true; String[] parts=item.split("\\|",2);
            String label=parts.length>1?parts[1]:"Security check";
            String when="";
            if(parts.length>0) try {
                long stamp=Long.parseLong(parts[0]);
                when=new java.text.SimpleDateFormat("dd MMM, HH:mm",Locale.getDefault()).format(new java.util.Date(stamp))+"  •  ";
            } catch(Exception ignored) {}
            history.addView(text("• "+when+label,12,MUTED,false));
        }
        if(!any)history.addView(text("No scans yet.",12,MUTED,false));
    }

    private void confirmClearHistory() {
        new android.app.AlertDialog.Builder(this)
            .setTitle("Clear scan history?")
            .setMessage("This removes the locally stored list of recent checks. It does not affect your device or scan reports.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Clear", (dialog, which) -> {
                getSharedPreferences("scan_history",0).edit().remove("items").apply();
                showHistory();
                Toast.makeText(this,"Scan history cleared.",Toast.LENGTH_SHORT).show();
            }).show();
    }

    private void checkDeviceSecurity() {
        results.removeAllViews();
        android.app.KeyguardManager km=(android.app.KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        boolean lock=km!=null && km.isDeviceSecure();
        String patch=android.os.Build.VERSION.SECURITY_PATCH;
        results.addView(text("Android version: "+android.os.Build.VERSION.RELEASE+" (API "+android.os.Build.VERSION.SDK_INT+")",13,Color.WHITE,false));
        results.addView(text("Security patch: "+(patch==null||patch.isEmpty()?"Not reported":patch),13,Color.WHITE,false));
        results.addView(text("Secure screen lock: "+(lock?"Enabled":"Not detected"),13,lock?0xFF7DDBB0:0xFFFFC66D,false));
        if(!lock) results.addView(text("Recommendation: enable a PIN, password or strong pattern in Android Settings.",12,0xFFFFC66D,false));
        if(patch!=null && !patch.isEmpty()) {
            try {
                java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US);
                java.util.Date d=f.parse(patch);
                long days=(System.currentTimeMillis()-d.getTime())/86400000L;
                results.addView(text("Patch age: approximately "+Math.max(0,days)+" days",12,days>180?0xFFFFC66D:MUTED,false));
                if(days>180) results.addView(text("Your device may need a system update. Check Android Settings → System update.",12,0xFFFFC66D,false));
            } catch(Exception ignored) {}
        }
        results.addView(text("Basic device posture only. This does not verify boot integrity, root status, firmware authenticity or all device vulnerabilities.",11,MUTED,false));
        setStatus("Device security check complete",lock?"Secure screen lock is enabled":"Secure screen lock was not detected");
        latestReport="CYBER-SHIELD DEVICE CHECK\nAndroid: "+android.os.Build.VERSION.RELEASE+" / API "+android.os.Build.VERSION.SDK_INT+"\nSecurity patch: "+patch+"\nSecure screen lock: "+lock;
        saveHistory("Device posture check");
    }



    private void openSecuritySettings() {
        try { startActivity(new Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)); }
        catch(Exception e) { Toast.makeText(this,"Open Android Settings → Security manually.",Toast.LENGTH_LONG).show(); }
    }
    private void showPrivacyPolicy() {
        new android.app.AlertDialog.Builder(this)
            .setTitle("Privacy & data")
            .setMessage("CYBER-SHIELD processes the checks in this build on your device. It does not upload scan results, APK files, QR contents, links, contacts, messages or location to a server. No account or payment is used. Camera access is used only when you choose QR scanning. You can stop a scan by leaving the screen.\n\nImportant: the app does not contain a verified malware signature engine and does not guarantee malware detection. The optional adult-content VPN sends DNS lookups to CleanBrowsing Family Filter (185.228.168.168 / 185.228.169.168); the provider processes those domain lookups to apply filtering. Browser encrypted DNS/DoH, other VPNs and direct-IP access may bypass DNS filtering. Disable the filter at any time in the app.\n\nFor questions, use the contact details on the official app listing once published.")
            .setPositiveButton("OK",null).show();
    }

    private void shareReport() {
        Intent send=new Intent(Intent.ACTION_SEND); send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT,"CYBER-SHIELD security report");
        send.putExtra(Intent.EXTRA_TEXT,latestReport+"\n\nLocal checks only; this is not a guarantee that the device or file is malware-free.");
        startActivity(Intent.createChooser(send,"Share security report"));
    }
    private void openAppSettings(String packageName) {
        try { startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName))); }
        catch(Exception e) { Toast.makeText(this,"Could not open app settings.",Toast.LENGTH_SHORT).show(); }
    }

    private void scanApps() {
        status.setText("Scanning installed apps…"); results.removeAllViews();
        PackageManager pm=getPackageManager();
        List<PackageInfo> apps;
        if(android.os.Build.VERSION.SDK_INT>=33) {
            apps=pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS));
        } else {
            apps=pm.getInstalledPackages(PackageManager.GET_PERMISSIONS);
        }
        StringBuilder findings=new StringBuilder();
        int checked=0, flagged=0, unreadable=0, systemApps=0;
        for(PackageInfo pi:apps) {
            if(pi.packageName.equals(getPackageName())) continue;
            checked++;
            try {
                if(pi.applicationInfo!=null && (pi.applicationInfo.flags&ApplicationInfo.FLAG_SYSTEM)!=0) systemApps++;
                List<String> found=new ArrayList<>();
                List<String> granted=new ArrayList<>();
                if(pi.requestedPermissions!=null) for(int ix=0;ix<pi.requestedPermissions.length;ix++) {
                    String permission=pi.requestedPermissions[ix];
                    if(sensitive.contains(permission)) {
                        String label=permission.substring(permission.lastIndexOf('.')+1).replace('_',' ').toLowerCase(Locale.US);
                        found.add(label);
                        if(pi.requestedPermissionsFlags!=null && ix<pi.requestedPermissionsFlags.length &&
                           (pi.requestedPermissionsFlags[ix]&PackageInfo.REQUESTED_PERMISSION_GRANTED)!=0) granted.add(label);
                    }
                }
                if(!found.isEmpty()) {
                    flagged++;
                    String appName=pi.applicationInfo==null?pi.packageName:pm.getApplicationLabel(pi.applicationInfo).toString();
                    LinearLayout item=new LinearLayout(this); item.setOrientation(1); item.setPadding(11,9,11,9); item.setBackground(bg(0xFF2A2630,12));
                    item.addView(text("⚠ "+appName,13,0xFFFFC66D,true));
                    item.addView(text("Sensitive requested: "+joinStrings(found,", "),11,MUTED,false));
                    item.addView(text("Currently granted: "+(granted.isEmpty()?"None reported":joinStrings(granted,", ")),11,granted.isEmpty()?0xFF7DDBB0:0xFFFFC66D,false));
                    item.addView(button("Review app permissions",()->openAppSettings(pi.packageName)));
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=7; results.addView(item,lp);
                    findings.append("\n- ").append(appName).append(" [").append(pi.packageName).append("]\n  Requested: ").append(joinStrings(found,", ")).append("\n  Granted: ").append(granted.isEmpty()?"None reported":joinStrings(granted,", "));
                }
            } catch(Exception ignored) { unreadable++; }
        }
        if(flagged==0)results.addView(text("No selected sensitive permission requests found.",12,0xFF7DDBB0,false));
        if(unreadable>0)results.addView(text("Could not inspect "+unreadable+" app(s).",11,0xFFFFC66D,false));
        results.addView(text("Reviewed all packages Android made visible to this security app. System apps included: "+systemApps+". A permission request is not proof of malware.",11,MUTED,false));
        setStatus("App permission scan complete",checked+" installed packages checked • "+flagged+" need permission review");
        latestReport="CYBER-SHIELD APP PERMISSION REPORT\nInstalled packages checked: "+checked+"\nSystem packages included: "+systemApps+"\nApps with selected sensitive permission requests: "+flagged+"\nApps not inspected: "+unreadable+
            "\nFINDINGS:"+findings+"\n\nPackage visibility depends on Android and declared QUERY_ALL_PACKAGES permission. A permission request is not proof of malware.";
        saveHistory("Installed app permission scan: "+checked+" packages, "+flagged+" flagged for review");
    }
    private void pickApk() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("application/vnd.android.package-archive"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,PICK_APK);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==7202) {
            if(resultCode==RESULT_OK) startAdultFilterService();
            else Toast.makeText(this,"Adult-content filter permission was not granted.",Toast.LENGTH_LONG).show();
            return;
        }
        if(requestCode==PICK_APK && resultCode==RESULT_OK && data!=null && data.getData()!=null) inspectApk(data.getData());
        if(requestCode==PICK_FILE && resultCode==RESULT_OK && data!=null && data.getData()!=null) inspectAnyFile(data.getData());
        if(requestCode==PICK_FOLDER && resultCode==RESULT_OK && data!=null && data.getData()!=null) saveWatchFolder(data);
        if(requestCode==IntentIntegrator.REQUEST_CODE) {
            IntentResult result=IntentIntegrator.parseActivityResult(requestCode,resultCode,data);
            if(result!=null && result.getContents()!=null) {
                String contents=result.getContents(); showUrlResult(contents,"QR destination");
            }
        }
    }
    private void stopFolderWatch() {
        String saved=getSharedPreferences("folder_watch",0).getString("tree_uri",null);
        androidx.work.WorkManager.getInstance(this).cancelUniqueWork("cyber_shield_folder_watch");
        if(saved!=null) {
            try { getContentResolver().releasePersistableUriPermission(Uri.parse(saved),Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch(Exception ignored) {}
        }
        getSharedPreferences("folder_watch",0).edit().clear().apply();
        Toast.makeText(this,"Background folder monitoring stopped.",Toast.LENGTH_SHORT).show();
        buildHome();
    }

    private void pickWatchFolder() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i,PICK_FOLDER);
    }

    private void saveWatchFolder(Intent data) {
        Uri uri=data.getData();
        try {
            int flags=data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            getContentResolver().takePersistableUriPermission(uri,flags);
            String name=uri.getLastPathSegment()==null?"Selected folder":uri.getLastPathSegment();
            getSharedPreferences("folder_watch",0).edit()
                .putString("tree_uri",uri.toString()).putString("tree_name",name).apply();
            androidx.work.PeriodicWorkRequest periodic=
                new androidx.work.PeriodicWorkRequest.Builder(DownloadFolderWatchWorker.class,15,java.util.concurrent.TimeUnit.MINUTES).build();
            androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "cyber_shield_folder_watch",androidx.work.ExistingPeriodicWorkPolicy.UPDATE,periodic);
            androidx.work.OneTimeWorkRequest immediate=
                new androidx.work.OneTimeWorkRequest.Builder(DownloadFolderWatchWorker.class).build();
            androidx.work.WorkManager.getInstance(this).enqueue(immediate);
            Toast.makeText(this,"Folder saved. Background checks will run periodically when Android allows.",Toast.LENGTH_LONG).show();
            buildHome();
        } catch(Exception e) {
            Toast.makeText(this,"Could not save folder permission: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }

    private void pickAnyFile() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("*/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,PICK_FILE);
    }

    private void inspectAnyFile(Uri uri) {
        results.removeAllViews();
        File temp=null;
        try {
            String displayName="Selected file";
            try(android.database.Cursor cursor=getContentResolver().query(uri,null,null,null,null)) {
                if(cursor!=null && cursor.moveToFirst()) {
                    int ix=cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if(ix>=0) displayName=cursor.getString(ix);
                }
            }
            temp=File.createTempFile("cyber-file-",".scan",getCacheDir());
            long copied=0;
            try(InputStream in=getContentResolver().openInputStream(uri); FileOutputStream out=new FileOutputStream(temp)) {
                if(in==null) throw new IOException("File could not be opened");
                byte[] buffer=new byte[8192]; int n;
                while((n=in.read(buffer))>0) {
                    copied+=n;
                    if(copied>250L*1024L*1024L) throw new IOException("File exceeds the 250 MB inspection limit");
                    out.write(buffer,0,n);
                }
            }
            String hash=sha256(temp);
            String lower=displayName.toLowerCase(Locale.US);
            boolean doubleExtension=FileSafetyAnalyzer.hasDisguisedExecutableExtension(lower);
            boolean executable=FileSafetyAnalyzer.looksExecutableByName(lower);
            byte[] head=new byte[8]; int read=0;
            try(InputStream in=new FileInputStream(temp)){read=in.read(head);}
            String signature=FileSafetyAnalyzer.classifyHeader(head,read);
            results.addView(text("FILE: "+displayName,14,Color.WHITE,true));
            results.addView(text("Size: "+copied+" bytes",12,MUTED,false));
            results.addView(text("SHA-256: "+hash,11,0xFF7DDBB0,false));
            results.addView(text("Detected header: "+signature,12,MUTED,false));
            if(doubleExtension) results.addView(text("HIGH RISK PATTERN: double extension disguises an executable-type file.",13,0xFFFF8A8A,true));
            else if(executable) results.addView(text("CAUTION: executable or script-like file. Only open it if you trust its source.",13,0xFFFFC66D,true));
            else results.addView(text("No obvious executable filename extension detected. This does not establish that the file is safe.",12,MUTED,false));
            results.addView(text("This check uses filename patterns, file header and hash only. It does not run a malware signature engine or inspect every file format.",11,MUTED,false));
            latestReport="CYBER-SHIELD FILE CHECK REPORT\nName: "+displayName+"\nSize: "+copied+" bytes\nSHA-256: "+hash+"\nHeader: "+signature+"\nDouble extension pattern: "+doubleExtension+"\nExecutable-like filename: "+executable+"\nHeuristic only; not a malware verdict.";
            setStatus("File check complete","Selected file was hashed and checked for basic suspicious patterns.");
            saveHistory("File check: "+displayName+(doubleExtension?" — suspicious double extension":executable?" — executable-type file":""));
        } catch(Exception e) {
            String reason=e.getMessage()==null?"unknown file error":e.getMessage();
            latestReport="CYBER-SHIELD FILE CHECK REPORT\nInspection failed: "+reason;
            setStatus("File check failed",reason);
            results.addView(text("Could not inspect file: "+reason,12,0xFFFFC66D,false));
            saveHistory("File inspection failed");
        } finally { if(temp!=null)temp.delete(); }
    }

    private void inspectApk(Uri uri) {
        status.setText("Inspecting selected APK…");
        results.removeAllViews();
        File temp=null;
        try {
            temp=File.createTempFile("cyber-check-",".apk",getCacheDir());
            long copied=0;
            try (InputStream in=getContentResolver().openInputStream(uri);
                 FileOutputStream out=new FileOutputStream(temp)) {
                if (in == null) throw new IOException("Selected file could not be opened");
                byte[] buf=new byte[8192]; int n;
                while((n=in.read(buf))>0) {
                    copied+=n;
                    if(copied>250L*1024L*1024L) throw new IOException("APK exceeds the 250 MB inspection limit");
                    out.write(buf,0,n);
                }
            }
            String hash=sha256(temp); PackageManager pm=getPackageManager();
            int apkFlags=PackageManager.GET_PERMISSIONS;
            apkFlags |= android.os.Build.VERSION.SDK_INT>=28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
            PackageInfo info=pm.getPackageArchiveInfo(temp.getAbsolutePath(),apkFlags);
            results.removeAllViews();
            String certificateHash=null;
            results.addView(text("SHA-256: "+hash,11,0xFF7DDBB0,false));
            if(info==null) results.addView(text("Android could not read this file as a valid APK. Treat it as untrusted.",13,0xFFFFC66D,false));
            else {
                results.addView(text("Package: "+info.packageName+"\nVersion: "+(info.versionName==null?"Unknown":info.versionName),13,Color.WHITE,false));
                List<String> found=new ArrayList<>();
                if(info.requestedPermissions!=null)for(String p:info.requestedPermissions)if(sensitive.contains(p))found.add(p.substring(p.lastIndexOf('.')+1));
                results.addView(text("Selected sensitive permissions: "+(found.isEmpty()?"None detected":joinStrings(found,", ")),12,found.isEmpty()?0xFF7DDBB0:0xFFFFC66D,false));
                int appFlags=info.applicationInfo==null?0:info.applicationInfo.flags;
                boolean debug=(appFlags&ApplicationInfo.FLAG_DEBUGGABLE)!=0;
                results.addView(text("Debuggable build: "+(debug?"Yes — review before installing":"No debug flag detected"),12,debug?0xFFFFC66D:0xFF7DDBB0,false));
                results.addView(text("Requested permission count: "+(info.requestedPermissions==null?0:info.requestedPermissions.length),12,MUTED,false));
                certificateHash=apkCertificateSha256(info);
                results.addView(text("Signing certificate SHA-256: "+(certificateHash==null?"Not available":certificateHash),10,MUTED,false));
                results.addView(text("A certificate fingerprint identifies the signer but does not establish that the signer is trusted.",11,MUTED,false));
                results.addView(text("Metadata, permissions and signer fingerprint only: this is not a malware signature scan and cannot prove the APK is safe.",11,MUTED,false));
            }
            setStatus("APK file check complete","File: "+temp.length()/1024+" KB • SHA-256 calculated");
            latestReport="CYBER-SHIELD APK FILE REPORT\nPackage: "+(info==null?"Unrecognized APK":info.packageName)+"\nFile size: "+temp.length()+" bytes\nSHA-256: "+hash+"\nSigning certificate SHA-256: "+(certificateHash==null?"Not available":certificateHash)+"\nStatic metadata only, not malware detection.";
            saveHistory("APK file metadata checked");
        } catch(Exception e) {
            String reason=e.getMessage()==null?"unknown file error":e.getMessage();
            setStatus("Could not inspect APK","File may be unreadable or unsupported: "+reason);
            results.removeAllViews();
            results.addView(text("APK inspection failed: "+reason,12,0xFFFFC66D,false));
            latestReport="CYBER-SHIELD APK FILE REPORT\nInspection failed: "+reason;
            saveHistory("APK inspection failed");
        }
        finally { if(temp!=null)temp.delete(); }
    }
    private String apkCertificateSha256(PackageInfo info) {
        try {
            android.content.pm.Signature[] signatures=null;
            if(android.os.Build.VERSION.SDK_INT>=28 && info.signingInfo!=null) {
                signatures=info.signingInfo.getApkContentsSigners();
            } else if(info.signatures!=null) {
                signatures=info.signatures;
            }
            if(signatures==null || signatures.length==0)return null;
            MessageDigest md=MessageDigest.getInstance("SHA-256");
            byte[] digest=md.digest(signatures[0].toByteArray());
            StringBuilder value=new StringBuilder();
            for(byte b:digest)value.append(String.format(Locale.US,"%02X",b));
            return value.toString();
        } catch(Exception ignored) { return null; }
    }

    private String sha256(File f)throws Exception {
        MessageDigest md=MessageDigest.getInstance("SHA-256"); InputStream in=new FileInputStream(f); byte[] b=new byte[8192]; int n;
        while((n=in.read(b))>0)md.update(b,0,n); in.close(); StringBuilder s=new StringBuilder();
        for(byte x:md.digest())s.append(String.format(Locale.US,"%02x",x)); return s.toString();
    }
    private void showUrlDialog() {
        EditText input=new EditText(this); input.setSingleLine(true); input.setHint("https://example.com");
        new android.app.AlertDialog.Builder(this).setTitle("Check website link").setMessage("Paste a URL. CYBER-SHIELD checks common warning signs locally; it does not query a live threat-intelligence service.")
            .setView(input).setNegativeButton("Cancel",null).setPositiveButton("Check",(d,w)->showUrlResult(input.getText().toString(),"Website link")).show();
    }
    private void showUrlResult(String raw,String source) {
        String u=raw==null?"":raw.trim(); results.removeAllViews();
        List<String> warnings=UrlSafetyAnalyzer.analyze(u);
        results.addView(text(source+": "+u,12,Color.WHITE,true));
        if(warnings.isEmpty())results.addView(text("No basic warning pattern detected. This does NOT mean the website is safe.",13,0xFFFFC66D,false));
        else for(String w:warnings)results.addView(text("⚠ "+w,12,0xFFFFC66D,false));
        results.addView(text("Never enter passwords, OTPs or payment details on a link received unexpectedly. This check is offline and cannot confirm site reputation.",11,MUTED,false));
        setStatus("Link check finished",warnings.size()+" warning pattern(s) found • no live reputation lookup");
        latestReport="CYBER-SHIELD LINK CHECK\n"+source+": "+u+"\nWarnings: "+(warnings.isEmpty()?"No basic warning pattern detected":joinStrings(warnings,"; "))+"\nOffline heuristic only; no reputation lookup.";
        saveHistory(source+" checked: "+warnings.size()+" warning(s)");
    }
    private void scanQr() {
        try { IntentIntegrator integrator=new IntentIntegrator(this); integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE); integrator.setPrompt("Place the QR code inside the frame"); integrator.setBeepEnabled(false); integrator.setOrientationLocked(false); integrator.initiateScan(); }
        catch(Exception e) { setStatus("QR scanner unavailable","Install or update a compatible QR scanner component."); }
    }
    private void checkNetwork() {
        results.removeAllViews(); ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        Network n=cm.getActiveNetwork(); NetworkCapabilities c=n==null?null:cm.getNetworkCapabilities(n);
        if(c==null) {
            results.addView(text("No active network connection detected.",13,0xFFFFC66D,false));
            setStatus("Network check complete","Device appears offline.");
            latestReport="CYBER-SHIELD NETWORK CHECK\nConnection: Offline\nNo active network was reported by Android.";
            saveHistory("Network check: offline");
            return;
        }
        boolean wifi=c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        boolean cell=c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        boolean vpn=c.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
        results.addView(text("Connection: "+(wifi?"Wi-Fi":cell?"Mobile data":vpn?"VPN":"Other network"),14,Color.WHITE,true));
        results.addView(text("VPN transport: "+(vpn?"Detected":"Not detected"),12,vpn?0xFF7DDBB0:0xFFFFC66D,false));
        results.addView(text("Internet capability: "+c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),12,MUTED,false));
        results.addView(text("Android does not expose Wi-Fi password/encryption details to ordinary apps on many versions. This check cannot certify the router or network as safe.",11,MUTED,false));
        setStatus("Network check complete",wifi?"Wi-Fi connection detected":cell?"Mobile data connection detected":"Network connection detected");
        latestReport="CYBER-SHIELD NETWORK CHECK\nConnection: "+(wifi?"Wi-Fi":cell?"Mobile data":vpn?"VPN":"Other network")
            +"\nVPN transport detected: "+vpn+"\nInternet capability: "+c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            +"\nThis is a basic Android connection check, not a router or network security audit.";
        saveHistory("Network check: "+(wifi?"Wi-Fi":cell?"mobile data":"other")+(vpn?", VPN detected":""));
    }
}
