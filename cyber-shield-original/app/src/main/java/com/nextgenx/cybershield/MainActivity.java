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
    private static final int SAVE_PDF = 4105;
    private String pendingPdfPath;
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
        promptAdultFilterSetup();
    }
    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
    private GradientDrawable bg(int color,int radius) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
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
        b.setBackground(bg(BLUE,16)); b.setMinHeight(dp(48)); b.setPadding(dp(14),dp(10),dp(14),dp(10)); b.setOnClickListener(v->action.run()); return b;
    }
    private void addButton(String label,Runnable action) {
        Button b=button(label,action); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(9); root.addView(b,p);
    }
    private void section(String title) { gap(14); root.addView(text(title,12,0xFF6FA8FF,true)); gap(7); }
    private void card(String title,String desc) {
        LinearLayout c=new LinearLayout(this); c.setOrientation(1); c.setPadding(dp(15),dp(12),dp(15),dp(12)); c.setBackground(bg(PANEL,15));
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
        root.setPadding(dp(20),dp(26),dp(20),dp(28));
        root.setBackgroundColor(BG);
        page.addView(root,new ScrollView.LayoutParams(-1,-2));
        shell.addView(page,new LinearLayout.LayoutParams(-1,0,1f));

        root.addView(text("◈  CYBER-SHIELD",25,Color.WHITE,true));
        root.addView(text("One-tap phone safety and family content protection",14,MUTED,false));
        gap(24);
        LinearLayout hero=new LinearLayout(this);
        hero.setOrientation(1);
        hero.setPadding(dp(20),dp(22),dp(20),dp(22));
        hero.setBackground(bg(PANEL,20));
        hero.addView(text("🛡",40,Color.WHITE,true));
        hero.addView(text("Your phone. One simple safety check.",20,Color.WHITE,true));
        hero.addView(text("Checks installed apps and key Android security settings in one place. Only high-risk patterns are shown as findings.",13,MUTED,false));
        root.addView(hero);

        gap(18);
        Button scan=button("SCAN MY DEVICE",this::runScamDeviceScan);
        scan.setTextSize(18);
        scan.setTypeface(null,Typeface.BOLD);
        scan.setPadding(12,18,12,18);
        root.addView(scan,new LinearLayout.LayoutParams(-1,-2));

        gap(10);
        addButton("Set up adult-content blocking",this::toggleAdultFilter);
        root.addView(text("Uses Android Private DNS. No VPN key icon is shown. Setup takes a few simple steps.",11,MUTED,false));
        addButton("Choose a folder for extra APK checks",this::pickWatchFolder);
        String watched=getSharedPreferences("folder_watch",0).getString("tree_name",null);
        if(watched!=null) {
            root.addView(text("Folder monitoring: "+watched+" (Android may defer periodic checks)",11,MUTED,false));
            addButton("Turn off folder monitoring",this::stopFolderWatch);
        }

        section("LATEST DEVICE SCAN RESULT");
        status=text("Ready to scan",15,Color.WHITE,true);
        root.addView(status);
        summary=text("Ready. Tap the large button to check your phone.",13,MUTED,false);
        root.addView(summary);
        results=new LinearLayout(this);
        results.setOrientation(1);
        root.addView(results);
        results.addView(text("Your result will appear here after the scan.",12,MUTED,false));

        gap(8);
        addButton("Download PDF report",this::downloadReport);
        addButton("Share PDF report",this::shareReport);

        section("SCAN HISTORY");
        history=new LinearLayout(this);
        history.setOrientation(1);
        root.addView(history);
        showHistory();
        TextView clear=text("Clear scan history",12,0xFFFFC66D,true);
        clear.setPadding(4,12,4,12);
        clear.setOnClickListener(v->confirmClearHistory());
        root.addView(clear);

        gap(12);
        root.addView(text("Privacy: checks run on this phone. Android does not let ordinary apps inspect every private app file or protected system area. No scan can promise 100% malware detection.",11,MUTED,false));
        setContentView(shell);
    }

    private static final String FAMILY_DNS_HOST = "family-filter-dns.cleanbrowsing.org";

    private void toggleAdultFilter() {
        new android.app.AlertDialog.Builder(this)
            .setTitle("Set up adult-content blocking")
            .setMessage("CYBER-SHIELD uses Android Private DNS to block many known adult and explicit websites across Wi-Fi and mobile data.\\n\\n1. Copy this provider name:\\n" + FAMILY_DNS_HOST + "\\n\\n2. Open Private DNS settings.\\n3. Choose “Private DNS provider hostname”, paste the name and tap Save.\\n\\nThis method does not create the VPN key icon. Android 9 or newer is required. Some apps or encrypted DNS services may bypass DNS filtering.")
            .setNegativeButton("Later", null)
            .setNeutralButton("Copy name", (d,w) -> {
                android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                if(clipboard!=null) {
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Private DNS provider", FAMILY_DNS_HOST));
                    Toast.makeText(this,"DNS name copied. Paste it in Private DNS settings.",Toast.LENGTH_LONG).show();
                }
            })
            .setPositiveButton("Open settings", (d,w) -> openPrivateDnsSettings())
            .show();
    }

    private void openPrivateDnsSettings() {
        if(android.os.Build.VERSION.SDK_INT < 28) {
            new android.app.AlertDialog.Builder(this)
                .setTitle("Android version not supported")
                .setMessage("Automatic Private DNS is available on Android 9 and newer. This phone needs a different network-level setup.")
                .setPositiveButton("OK",null).show();
            return;
        }
        try {
            Intent i=new Intent("android.settings.PRIVATE_DNS_SETTINGS");
            if(i.resolveActivity(getPackageManager())!=null) startActivity(i);
            else startActivity(new Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS));
        } catch(Exception e) {
            try { startActivity(new Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)); }
            catch(Exception ignored) {
                Toast.makeText(this,"Open Android Settings → Network → Private DNS.",Toast.LENGTH_LONG).show();
            }
        }
    }

    private void promptAdultFilterSetup() {
        android.content.SharedPreferences p=getSharedPreferences("adult_filter",0);
        if(p.getBoolean("setup_prompted",false)) return;
        p.edit().putBoolean("setup_prompted",true).apply();
        new android.app.AlertDialog.Builder(this)
            .setTitle("Set up adult-content blocking?")
            .setMessage("Set Android Private DNS to block many known adult websites. This method does not show the VPN key icon. You will confirm the setting in Android.")
            .setNegativeButton("Not now",null)
            .setPositiveButton("Set up", (d,w)->toggleAdultFilter())
            .show();
    }

    private void runScamDeviceScan() {
        status.setText("Checking your phone…");
        summary.setText("Please wait while installed apps and Android security settings are reviewed.");
        results.removeAllViews();
        scanApps();
        android.app.KeyguardManager km=(android.app.KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        boolean lock=km!=null && km.isDeviceSecure();
        String patch=android.os.Build.VERSION.SECURITY_PATCH;
        results.addView(text("PHONE SECURITY",14,Color.WHITE,true));
        results.addView(text("Android "+android.os.Build.VERSION.RELEASE+" • security patch "+(patch==null||patch.isEmpty()?"not reported":patch),12,MUTED,false));
        results.addView(text("Screen lock: "+(lock?"enabled":"not detected"),12,lock?0xFF7DDBB0:0xFFFFC66D,false));
        if(!lock) results.addView(text("Action: set a PIN, password or strong screen lock in Android Settings.",12,0xFFFFC66D,false));
        results.addView(text("SCAN COVERAGE",14,Color.WHITE,true));
        results.addView(text("Installed packages visible to Android were checked. Android does not permit a normal app to inspect other apps’ private data, all protected system files, or every browser activity. Shared files are checked only in folders you explicitly select.",11,MUTED,false));
        results.addView(text("A high-risk pattern is not a confirmed malware verdict. No verified malware-signature database is connected in this build.",11,MUTED,false));
        latestReport += "\n\nDEVICE SECURITY\nAndroid: "+android.os.Build.VERSION.RELEASE+" / API "+android.os.Build.VERSION.SDK_INT+"\nSecurity patch: "+(patch==null?"Not reported":patch)+"\nSecure screen lock: "+(lock?"Enabled":"Not detected")+"\n\nSCAN COVERAGE\nInstalled packages visible to Android were checked. Private app data and protected system areas are restricted by Android. Shared files are checked only when a folder is selected. Results show only indicators detected by the checks performed; a clean result is not a guarantee that every possible threat is absent.";
        setStatus("Device scan complete",lock?"Installed apps and key device settings checked. Review any high-risk findings below.":"Scan complete. Review the screen-lock recommendation and any findings below.");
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

    private File createPdfReport() {
        if(latestReport==null || latestReport.trim().isEmpty() || latestReport.equals("CYBER-SHIELD security report")) {
            Toast.makeText(this,"Run a device scan before creating a report.",Toast.LENGTH_LONG).show();
            return null;
        }
        File reportDir=new File(getCacheDir(),"reports");
        if(!reportDir.exists() && !reportDir.mkdirs()) {
            Toast.makeText(this,"Could not create report folder.",Toast.LENGTH_LONG).show();
            return null;
        }
        File pdf=new File(reportDir,"cyber-shield-device-report.pdf");
        android.graphics.pdf.PdfDocument document=new android.graphics.pdf.PdfDocument();
        try {
            android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            paint.setColor(android.graphics.Color.rgb(20,35,60));
            android.graphics.pdf.PdfDocument.Page page=document.startPage(
                new android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,1).create());
            android.graphics.Canvas canvas=page.getCanvas();
            paint.setTextSize(20f);
            paint.setTypeface(android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD));
            canvas.drawText("CYBER-SHIELD",40,52,paint);
            paint.setTextSize(11f);
            paint.setTypeface(android.graphics.Typeface.create("sans-serif",0));
            canvas.drawText("DEVICE SAFETY REPORT",40,75,paint);
            paint.setTextSize(10f);
            int y=105;
            int pageNumber=1;
            for(String paragraph:latestReport.split("\\n")) {
                String remaining=paragraph;
                if(remaining.isEmpty()) { y+=10; continue; }
                while(!remaining.isEmpty()) {
                    int cut=Math.min(86,remaining.length());
                    if(cut<remaining.length()) {
                        int space=remaining.lastIndexOf(' ',cut);
                        if(space>20) cut=space;
                    }
                    canvas.drawText(remaining.substring(0,cut),40,y,paint);
                    remaining=remaining.substring(cut).trim();
                    y+=16;
                    if(y>800) {
                        document.finishPage(page);
                        page=document.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(
                            595,842,++pageNumber).create());
                        canvas=page.getCanvas();
                        y=50;
                    }
                }
            }
            document.finishPage(page);
            try(FileOutputStream out=new FileOutputStream(pdf)) { document.writeTo(out); }
            return pdf;
        } catch(Exception e) {
            Toast.makeText(this,"Could not create PDF report: "+e.getMessage(),Toast.LENGTH_LONG).show();
            return null;
        } finally { document.close(); }
    }

    private void downloadReport() {
        File pdf=createPdfReport();
        if(pdf==null) return;
        pendingPdfPath=pdf.getAbsolutePath();
        Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT);
        save.addCategory(Intent.CATEGORY_OPENABLE);
        save.setType("application/pdf");
        save.putExtra(Intent.EXTRA_TITLE,"CYBER-SHIELD-Device-Report.pdf");
        startActivityForResult(save,SAVE_PDF);
    }

    private void shareReport() {
        File pdf=createPdfReport();
        if(pdf==null) return;
        try {
            Uri uri=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".fileprovider",pdf);
            Intent send=new Intent(Intent.ACTION_SEND);
            send.setType("application/pdf");
            send.putExtra(Intent.EXTRA_SUBJECT,"CYBER-SHIELD device safety report");
            send.putExtra(Intent.EXTRA_TEXT,"Device safety report from CYBER-SHIELD. Includes the checks performed and their coverage.");
            send.putExtra(Intent.EXTRA_STREAM,uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send,"Share PDF report"));
        } catch(Exception e) {
            Toast.makeText(this,"Could not share PDF report: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }

    private void openAppSettings(String packageName) {
        try { startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName))); }
        catch(Exception e) { Toast.makeText(this,"Could not open app settings.",Toast.LENGTH_SHORT).show(); }
    }

    private void scanApps() {
        PackageManager pm=getPackageManager();
        List<PackageInfo> apps;
        if(android.os.Build.VERSION.SDK_INT>=33) apps=pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS));
        else apps=pm.getInstalledPackages(PackageManager.GET_PERMISSIONS);
        int checked=0,highRisk=0,unreadable=0,systemApps=0;
        StringBuilder findings=new StringBuilder();
        for(PackageInfo pi:apps) {
            if(pi.packageName.equals(getPackageName())) continue;
            checked++;
            try {
                if(pi.applicationInfo!=null && (pi.applicationInfo.flags&ApplicationInfo.FLAG_SYSTEM)!=0) systemApps++;
                boolean installUnknown=false,overlay=false,accessibility=false;
                if(pi.requestedPermissions!=null) for(String permission:pi.requestedPermissions) {
                    if("android.permission.REQUEST_INSTALL_PACKAGES".equals(permission)) installUnknown=true;
                    if("android.permission.SYSTEM_ALERT_WINDOW".equals(permission)) overlay=true;
                    if("android.permission.BIND_ACCESSIBILITY_SERVICE".equals(permission)) accessibility=true;
                }
                if(installUnknown && overlay && accessibility) {
                    highRisk++;
                    String appName=pi.applicationInfo==null?pi.packageName:pm.getApplicationLabel(pi.applicationInfo).toString();
                    LinearLayout item=new LinearLayout(this); item.setOrientation(1); item.setPadding(12,10,12,10); item.setBackground(bg(0xFF38252B,12));
                    item.addView(text("HIGH-RISK PERMISSION COMBINATION",13,0xFFFF8A8A,true));
                    item.addView(text(appName,14,Color.WHITE,true));
                    item.addView(text("Can request app installs, draw over other apps and request accessibility access. This can be legitimate, but deserves a manual check.",11,MUTED,false));
                    item.addView(button("Review app",()->openAppSettings(pi.packageName)));
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=8; results.addView(item,lp);
                    findings.append("\n- ").append(appName).append(" [").append(pi.packageName).append("]: install packages + overlay + accessibility permission combination.");
                }
            } catch(Exception ignored) { unreadable++; }
        }
        if(highRisk==0) results.addView(text("No high-risk permission combinations were identified in the visible installed-app list.",13,0xFF7DDBB0,false));
        results.addView(text("Apps checked: "+checked+" • system apps included: "+systemApps+" • apps needing manual review: "+highRisk+(unreadable>0?" • unreadable: "+unreadable:""),11,MUTED,false));
        latestReport="CYBER-SHIELD DEVICE SAFETY REPORT\nDate: "+new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(new java.util.Date())+"\nInstalled packages checked: "+checked+"\nSystem packages included: "+systemApps+"\nHigh-risk permission combinations: "+highRisk+"\nPackages not fully inspected: "+unreadable+"\nFINDINGS:"+ (findings.length()==0?"\nNone detected by this limited check.":findings.toString())+"\n\nA permission combination is a review signal, not proof of malware. This build has no verified malware signature/reputation database.";
        saveHistory("Device scan: "+checked+" apps checked, "+highRisk+" high-risk pattern(s)");
    }
    private void pickApk() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("application/vnd.android.package-archive"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,PICK_APK);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==SAVE_PDF && resultCode==RESULT_OK && data!=null && data.getData()!=null) {
            try(InputStream in=new FileInputStream(new File(pendingPdfPath));
                OutputStream out=getContentResolver().openOutputStream(data.getData())) {
                if(out==null) throw new IOException("Selected download location could not be opened");
                byte[] buffer=new byte[8192]; int n;
                while((n=in.read(buffer))>0) out.write(buffer,0,n);
                Toast.makeText(this,"PDF report saved successfully.",Toast.LENGTH_LONG).show();
            } catch(Exception e) {
                Toast.makeText(this,"Could not save PDF: "+e.getMessage(),Toast.LENGTH_LONG).show();
            }
            pendingPdfPath=null;
            return;
        }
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
        setStatus("Scanning APK…","Reading the selected APK file. No installed apps are being scanned.");
        results.removeAllViews();
        File temp=null;
        try {
            String displayName="selected.apk";
            try(android.database.Cursor cursor=getContentResolver().query(uri,null,null,null,null)) {
                if(cursor!=null && cursor.moveToFirst()) {
                    int ix=cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if(ix>=0 && cursor.getString(ix)!=null) displayName=cursor.getString(ix);
                }
            }
            if(!displayName.toLowerCase(Locale.US).endsWith(".apk"))
                throw new IOException("Please select an APK installer file (.apk) only.");
            temp=File.createTempFile("cyber-check-",".apk",getCacheDir());
            long copied=0;
            try(InputStream in=getContentResolver().openInputStream(uri); FileOutputStream out=new FileOutputStream(temp)) {
                if(in==null) throw new IOException("Selected APK could not be opened");
                byte[] buf=new byte[8192]; int n;
                while((n=in.read(buf))>0) {
                    copied+=n;
                    if(copied>250L*1024L*1024L) throw new IOException("APK exceeds the 250 MB inspection limit");
                    out.write(buf,0,n);
                }
            }
            String hash=sha256(temp);
            PackageManager pm=getPackageManager();
            int apkFlags=PackageManager.GET_PERMISSIONS;
            apkFlags |= android.os.Build.VERSION.SDK_INT>=28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
            PackageInfo info=pm.getPackageArchiveInfo(temp.getAbsolutePath(),apkFlags);
            int riskSignals=0;
            List<String> findings=new ArrayList<>();
            results.addView(text("FILE: "+displayName,15,Color.WHITE,true));
            results.addView(text("Size: "+copied+" bytes",12,MUTED,false));
            results.addView(text("SHA-256: "+hash,10,0xFF7DDBB0,false));
            if(info==null) {
                riskSignals++;
                findings.add("Android could not parse this file as a valid APK.");
                results.addView(text("HIGH RISK: Android could not read this as a valid APK.",14,0xFFFF8A8A,true));
            } else {
                results.addView(text("Package: "+info.packageName+"\nVersion: "+(info.versionName==null?"Unknown":info.versionName),13,Color.WHITE,false));
                List<String> found=new ArrayList<>();
                if(info.requestedPermissions!=null) for(String permission:info.requestedPermissions) {
                    if(sensitive.contains(permission)) found.add(permission.substring(permission.lastIndexOf('.')+1).replace('_',' ').toLowerCase(Locale.US));
                }
                if(!found.isEmpty()) {
                    riskSignals++;
                    findings.add("Sensitive permission requests: "+joinStrings(found,", "));
                    results.addView(text("REVIEW: Sensitive permission requests: "+joinStrings(found,", "),12,0xFFFFC66D,false));
                } else {
                    results.addView(text("No selected sensitive permissions detected.",12,0xFF7DDBB0,false));
                }
                boolean debug=info.applicationInfo!=null && (info.applicationInfo.flags&ApplicationInfo.FLAG_DEBUGGABLE)!=0;
                if(debug) { riskSignals++; findings.add("APK is marked debuggable."); }
                results.addView(text("Debuggable build: "+(debug?"Yes — review before installing":"No debug flag detected"),12,debug?0xFFFFC66D:0xFF7DDBB0,false));
                String cert=apkCertificateSha256(info);
                if(cert==null) { riskSignals++; findings.add("Signing certificate fingerprint unavailable."); }
                results.addView(text("Signing certificate SHA-256: "+(cert==null?"Not available":cert),10,MUTED,false));
                results.addView(text("A signer fingerprint identifies the signing certificate; it does not prove that the publisher is trustworthy.",11,MUTED,false));
            }
            boolean review=riskSignals>0;
            results.addView(text(review?"RESULT: REVIEW RECOMMENDED":"RESULT: No selected warning indicators found",15,review?0xFFFFC66D:0xFF7DDBB0,true));
            results.addView(text("Important: these are static checks only. No antivirus signature database or cloud reputation service is used. A clean result does not guarantee the APK is safe.",11,MUTED,false));
            latestReport="CYBER-SHIELD APK SAFETY REPORT\nDate: "+new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(new java.util.Date())+
                "\nFile: "+displayName+"\nSize: "+copied+" bytes\nSHA-256: "+hash+
                "\nPackage: "+(info==null?"Unrecognized APK":info.packageName)+
                "\nVersion: "+(info==null?"Unknown":info.versionName)+
                "\nRisk indicators: "+riskSignals+"\nResult: "+(review?"REVIEW RECOMMENDED":"No selected warning indicators found")+
                "\nFindings: "+(findings.isEmpty()?"None from the selected static checks":joinStrings(findings,"; "))+
                "\n\nLIMITATION: Static metadata and permission heuristics only. This is not a malware signature scan and cannot prove an APK safe.";
            setStatus("APK scan complete",review?"Some indicators need your review. Read the result below.":"No selected warning indicators were found. This is not a safety guarantee.");
            saveHistory("APK scan: "+displayName+" — "+(review?"review recommended":"no selected indicators"));
        } catch(Exception e) {
            String reason=e.getMessage()==null?"unknown APK error":e.getMessage();
            latestReport="CYBER-SHIELD APK SAFETY REPORT\nInspection failed: "+reason;
            setStatus("APK scan failed",reason);
            results.removeAllViews();
            results.addView(text("Could not scan APK: "+reason,13,0xFFFF8A8A,true));
            saveHistory("APK scan failed");
        } finally { if(temp!=null)temp.delete(); }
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
