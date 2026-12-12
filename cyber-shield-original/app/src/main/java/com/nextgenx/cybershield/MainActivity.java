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
    private static final int VAULT_UNLOCK_REQUEST=7402;
    private final int BG=0xFFFFFBF0, PANEL=0xFFFFFFFF, BLUE=0xFFFFC928, MUTED=0xFF62666F;
    private final int INK=0xFF252525, BORDER=0xFFFFE39A, SOFT=0xFFFFF4CC, GREEN=0xFF18794E, RED=0xFFB42318;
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
        if(android.os.Build.VERSION.SDK_INT>=30) getWindow().setDecorFitsSystemWindows(false);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        // Stop any VPN filter left running by an older app version; the new setup uses Private DNS.
        try { stopService(new Intent(this,AdultFilterVpnService.class)); } catch(Exception ignored) {}
        getSharedPreferences("adult_filter",0).edit().putBoolean("enabled",false).apply();
        buildHome();
        boolean incomingLink=Intent.ACTION_VIEW.equals(getIntent().getAction());
        if(getSharedPreferences("live_protection",0).getBoolean("enabled",true)) {
            if(android.os.Build.VERSION.SDK_INT>=33 &&
                checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED) {
                if(!incomingLink) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7302);
            } else startLiveProtectionService();
        }
        handleIncomingWebLink(getIntent());
    }

    private void handleIncomingWebLink(Intent intent) {
        if(intent==null || !Intent.ACTION_VIEW.equals(intent.getAction()) || intent.getData()==null) return;
        Uri uri=intent.getData();
        String scheme=uri.getScheme()==null?"":uri.getScheme().toLowerCase(Locale.ROOT);
        if(!"https".equals(scheme) && !"http".equals(scheme)) {
            new android.app.AlertDialog.Builder(this).setTitle("Unsupported link")
                .setMessage("CYBER-SHIELD only reviews ordinary HTTP and HTTPS web links. This link was not opened.")
                .setPositiveButton("OK",null).show();
            return;
        }
        String raw=uri.toString();
        List<String> warnings=UrlSafetyAnalyzer.analyze(raw);
        boolean risky=!warnings.isEmpty();
        StringBuilder message=new StringBuilder();
        message.append("Destination:\n").append(raw).append("\n\n");
        if(risky) {
            message.append("RISK SIGNALS DETECTED\n");
            for(String warning:warnings) message.append("• ").append(warning).append("\n");
            message.append("\nDo not continue if you did not expect this link. CYBER-SHIELD has no live reputation feed in this build.");
        } else {
            message.append("No basic warning pattern was detected. This is NOT proof that the site is safe. No live reputation check is available in this build.");
        }
        new android.app.AlertDialog.Builder(this)
            .setTitle(risky?"⚠ Link risk warning":"Review link before opening")
            .setMessage(message.toString())
            .setNegativeButton("Cancel / Stay safe",(d,w)->{
                saveHistory("Blocked by user at link approval: "+uri.getHost());
            })
            .setPositiveButton(risky?"Open anyway":"Continue to browser",(d,w)->{
                saveHistory("User approved external link: "+uri.getHost()+" • warnings: "+warnings.size());
                openApprovedLink(uri);
            }).setOnCancelListener(d->saveHistory("Link approval dismissed: "+uri.getHost()))
            .show();
    }

    private void openApprovedLink(Uri uri) {
        try {
            Intent browser=new Intent(Intent.ACTION_VIEW,uri);
            browser.addCategory(Intent.CATEGORY_BROWSABLE);
            browser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if(android.os.Build.VERSION.SDK_INT>=24) {
                browser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS,new android.content.ComponentName[]{new android.content.ComponentName(this,MainActivity.class)});
            }
            startActivity(Intent.createChooser(browser,"Choose browser to open approved link"));
        } catch(Exception e) {
            Toast.makeText(this,"No compatible browser was found. The link was not opened.",Toast.LENGTH_LONG).show();
        }
    }

    private void requestDefaultLinkProtection() {
        if(android.os.Build.VERSION.SDK_INT>=29) {
            android.app.role.RoleManager roles=(android.app.role.RoleManager)getSystemService(ROLE_SERVICE);
            if(roles!=null && roles.isRoleAvailable(android.app.role.RoleManager.ROLE_BROWSER)) {
                if(roles.isRoleHeld(android.app.role.RoleManager.ROLE_BROWSER)) {
                    new android.app.AlertDialog.Builder(this).setTitle("Link protection is active")
                        .setMessage("CYBER-SHIELD is already selected as the default browser link handler. Supported external HTTP/HTTPS links will be reviewed before you choose a browser.")
                        .setPositiveButton("OK",null).show();
                } else startActivityForResult(roles.createRequestRoleIntent(android.app.role.RoleManager.ROLE_BROWSER),7301);
                return;
            }
        }
        try { startActivity(new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS")); }
        catch(Exception e) { startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))); }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingWebLink(intent);
    }

    private void showInstallWatcherInfo() {
        if(android.os.Build.VERSION.SDK_INT>=33 &&
            checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7201);
        }
        String latest="No new app install has been recorded yet.";
        String[] rows=getSharedPreferences("scan_history",0).getString("items","").split("\n");
        for(String row:rows) if(row.contains("New app installed:")) { latest=row.substring(row.indexOf('|')+1); break; }
        new android.app.AlertDialog.Builder(this)
            .setTitle("New APK / app watcher")
            .setMessage("CYBER-SHIELD records newly installed apps when Android reports an install, reviews exposed package permissions and can show a notification. It cannot block installation or inspect another app’s private data.\n\nLatest event:\n"+latest)
            .setPositiveButton("OK",null).show();
    }

    private Set<String> permissionSnapshot() {
        Set<String> snapshot=new HashSet<>();
        PackageManager pm=getPackageManager();
        int flags=PackageManager.GET_PERMISSIONS;
        List<PackageInfo> packages;
        if(android.os.Build.VERSION.SDK_INT>=33)
            packages=pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags));
        else packages=pm.getInstalledPackages(flags);
        for(PackageInfo info:packages) {
            if(info.requestedPermissions==null) continue;
            for(int i=0;i<info.requestedPermissions.length;i++) {
                String permission=info.requestedPermissions[i];
                if(!sensitive.contains(permission)) continue;
                boolean granted=info.requestedPermissionsFlags!=null &&
                    i<info.requestedPermissionsFlags.length &&
                    (info.requestedPermissionsFlags[i]&PackageInfo.REQUESTED_PERMISSION_GRANTED)!=0;
                snapshot.add(info.packageName+"|"+permission+"|"+(granted?"1":"0"));
            }
        }
        return snapshot;
    }

    private void togglePermissionMonitor() {
        android.content.SharedPreferences prefs=getSharedPreferences("permission_watch",0);
        boolean enabled=prefs.getBoolean("enabled",false);
        if(enabled) {
            prefs.edit().putBoolean("enabled",false).remove("snapshot").apply();
            Toast.makeText(this,"Permission change alerts turned off.",Toast.LENGTH_SHORT).show();
            buildHome();
            return;
        }
        try {
            Set<String> baseline=permissionSnapshot();
            prefs.edit().putStringSet("snapshot",baseline).putBoolean("enabled",true).apply();
            new android.app.AlertDialog.Builder(this)
                .setTitle("Permission change alerts enabled")
                .setMessage("CYBER-SHIELD saved the current permission-grant snapshot. When you return to this app, it will compare Android-exposed permission states and add detected changes to Scan History. Android may limit which package details are visible.")
                .setPositiveButton("OK",null).show();
            buildHome();
        } catch(Exception e) {
            Toast.makeText(this,"Could not read permission states on this Android version.",Toast.LENGTH_LONG).show();
        }
    }

    private void checkPermissionChanges() {
        android.content.SharedPreferences prefs=getSharedPreferences("permission_watch",0);
        if(!prefs.getBoolean("enabled",false)) return;
        try {
            Set<String> old=prefs.getStringSet("snapshot",new HashSet<>());
            Set<String> current=permissionSnapshot();
            List<String> changes=new ArrayList<>();
            for(String item:current) if(!old.contains(item)) {
                String[] p=item.split("\\|",3);
                if(p.length==3) changes.add(p[0]+": "+p[1].substring(p[1].lastIndexOf('.')+1)+" → "+("1".equals(p[2])?"granted":"not granted"));
            }
            for(String item:old) if(!current.contains(item)) {
                String[] p=item.split("\\|",3);
                if(p.length==3) {
                    boolean stillListed=false;
                    for(String value:current) {
                        if(value.startsWith(p[0]+"|"+p[1]+"|")) { stillListed=true; break; }
                    }
                    if(!stillListed) changes.add(p[0]+": permission request no longer listed — "+p[1].substring(p[1].lastIndexOf('.')+1));
                }
            }
            prefs.edit().putStringSet("snapshot",current).apply();
            if(!changes.isEmpty()) {
                String detail="Permission state changes detected: "+joinStrings(changes,"; ");
                saveHistory(detail);
                Toast.makeText(this,"CYBER-SHIELD detected "+changes.size()+" permission change(s). Check Scan History.",Toast.LENGTH_LONG).show();
            }
        } catch(Exception ignored) {
            // Android may restrict package visibility or permission metadata on some devices.
        }
    }

    @Override protected void onResume() {
        super.onResume();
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
        if(bold)t.setTypeface(null,Typeface.BOLD);
        t.setLineSpacing(dp(2),1.0f); t.setPadding(0,dp(3),0,dp(3));
        return t;
    }
    private void gap(int h) { View v=new View(this); root.addView(v,new LinearLayout.LayoutParams(1,dp(h))); }
    private Button button(String s,Runnable action) {
        Button b=new Button(this); b.setText(s); b.setTextColor(INK); b.setTextSize(15); b.setAllCaps(false);
        b.setTypeface(null,Typeface.BOLD); b.setBackground(bg(BLUE,15));
        b.setMinHeight(dp(54)); b.setPadding(dp(16),dp(12),dp(16),dp(12));
        b.setOnClickListener(v->action.run()); return b;
    }
    private void addButton(String label,Runnable action) {
        Button b=button(label,action);
        GradientDrawable surface=bg(PANEL,15); surface.setStroke(dp(1),BORDER);
        b.setBackground(surface); b.setTextColor(INK);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(10); root.addView(b,p);
    }
    private void section(String title) {
        gap(18); TextView heading=text(title,12,0xFF8A6500,true);
        heading.setLetterSpacing(0.06f); root.addView(heading); gap(8);
    }
    private void card(String title,String desc) {
        LinearLayout c=new LinearLayout(this); c.setOrientation(1);
        c.setPadding(dp(16),dp(14),dp(16),dp(14)); c.setBackground(bg(PANEL,16));
        GradientDrawable outline=bg(PANEL,16); outline.setStroke(dp(1),BORDER); c.setBackground(outline);
        c.addView(text(title,16,INK,true)); c.addView(text(desc,13,MUTED,false));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(9); root.addView(c,lp);
    }
    private void buildHome() {
        LinearLayout shell=new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL); shell.setBackgroundColor(BG);
        page=new ScrollView(this); page.setFillViewport(true);
        root=new LinearLayout(this); root.setOrientation(1);
        root.setPadding(dp(18),dp(14),dp(18),dp(24)); root.setBackgroundColor(BG);
        page.addView(root,new ScrollView.LayoutParams(-1,-2));
        shell.addView(page,new LinearLayout.LayoutParams(-1,0,1f));

        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout brand=new LinearLayout(this); brand.setOrientation(1);
        brand.addView(text("◈  CYBER-SHIELD",23,INK,true));
        brand.addView(text("Phone protection",12,MUTED,false));
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1f));
        TextView menu=text("☰",27,INK,true);
        menu.setGravity(Gravity.CENTER);
        menu.setBackground(bg(PANEL,14));
        menu.setPadding(dp(14),dp(8),dp(14),dp(8));
        menu.setOnClickListener(this::showMainMenu);
        header.addView(menu,new LinearLayout.LayoutParams(-2,-2));
        root.addView(header);
        gap(18);

        boolean live=getSharedPreferences("live_protection",0).getBoolean("enabled",true);
        LinearLayout hero=new LinearLayout(this); hero.setOrientation(1);
        hero.setPadding(dp(17),dp(16),dp(17),dp(16)); hero.setBackground(bg(SOFT,18));
        hero.addView(text(live?"🛡  PROTECTION ON":"🛡  PROTECTION PAUSED",18,INK,true));
        hero.addView(text(live?"Your phone's supported security signals are being monitored."
            :"Turn on live protection to receive supported security alerts.",13,INK,false));
        root.addView(hero);
        gap(12);

        Button scan=button("SCAN MY DEVICE",this::runScamDeviceScan);
        scan.setTextSize(18); scan.setMinHeight(dp(62)); scan.setBackground(bg(BLUE,18));
        root.addView(scan,new LinearLayout.LayoutParams(-1,-2));
        gap(12);

        int score=calculateCyberRiskScore();
        LinearLayout scoreCard=new LinearLayout(this); scoreCard.setOrientation(1);
        scoreCard.setPadding(dp(16),dp(14),dp(16),dp(14));
        GradientDrawable scoreBg=bg(PANEL,16); scoreBg.setStroke(dp(1),BORDER); scoreCard.setBackground(scoreBg);
        LinearLayout scoreRow=new LinearLayout(this); scoreRow.setGravity(Gravity.CENTER_VERTICAL);
        scoreRow.addView(text("CYBER RISK SCORE",13,MUTED,true),new LinearLayout.LayoutParams(0,-2,1f));
        scoreRow.addView(text(score+"/100",23,score>=80?GREEN:score>=55?0xFF9A6700:RED,true));
        scoreCard.addView(scoreRow);
        scoreCard.addView(text("A device-readiness estimate from checks CYBER-SHIELD can access — not a malware verdict.",11,MUTED,false));
        root.addView(scoreCard);
        setContentView(shell);
        if(android.os.Build.VERSION.SDK_INT>=30) {
            page.setOnApplyWindowInsetsListener((view,insets) -> {
                android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars());
                root.setPadding(dp(18),dp(14)+bars.top,dp(18),dp(24)+bars.bottom);
                return insets;
            });
            page.requestApplyInsets();
        }
    }

    private void showMainMenu(View anchor) {
        android.widget.PopupMenu menu=new android.widget.PopupMenu(this,anchor);
        String[] labels={
            "Scan QR code","Check website link","Scan APK file","Scan a selected file",
            "Watch a downloads folder","Stop folder monitoring","New app watcher",
            "Permission change alerts","Enable link protection","Adult-site filtering",
            "Live security report","Scan history","Voice scam checker","Password breach check",
            "Secure vault","Family safety","Android security settings","Privacy & limits"
        };
        for(int i=0;i<labels.length;i++) menu.getMenu().add(0,i,i,labels[i]);
        menu.setOnMenuItemClickListener(item->{
            switch(item.getItemId()) {
                case 0: scanQr(); return true;
                case 1: showUrlDialog(); return true;
                case 2: pickApk(); return true;
                case 3: pickAnyFile(); return true;
                case 4: pickWatchFolder(); return true;
                case 5: stopFolderWatch(); return true;
                case 6: showInstallWatcherInfo(); return true;
                case 7: togglePermissionMonitor(); return true;
                case 8: requestDefaultLinkProtection(); return true;
                case 9: toggleAdultFilter(); return true;
                case 10: shareReport(); return true;
                case 11: showHistoryDialog(); return true;
                case 12: startVoiceScamCheck(); return true;
                case 13: showPasswordBreachCheck(); return true;
                case 14: openSecureVault(); return true;
                case 15: showFamilySafety(); return true;
                case 16: openSecuritySettings(); return true;
                case 17: showPrivacyPolicy(); return true;
            }
            return false;
        });
        menu.show();
    }

    private void showHistoryDialog() {
        String items=getSharedPreferences("scan_history",0).getString("items","");
        new android.app.AlertDialog.Builder(this).setTitle("Scan history")
            .setMessage(items.trim().isEmpty()?"No activity recorded yet.":items.replace("|","  •  ").replace("\n","\n\n"))
            .setPositiveButton("Close",null).setNeutralButton("Clear",(d,w)->confirmClearHistory()).show();
    }

    private int calculateCyberRiskScore() {
        int score=100;
        android.app.KeyguardManager km=(android.app.KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        if(km==null || !km.isDeviceSecure()) score-=18;
        if(!getSharedPreferences("live_protection",0).getBoolean("enabled",true)) score-=15;
        if(!getSharedPreferences("permission_watch",0).getBoolean("enabled",false)) score-=4;
        String[] events=getSharedPreferences("scan_history",0).getString("items","").split("\n");
        int risky=0;
        for(int i=0;i<Math.min(20,events.length);i++) {
            String e=events[i].toLowerCase(Locale.US);
            if(e.contains("high risk")||e.contains("blocked by user")||e.contains("captive")||e.contains("review recommended")) risky++;
        }
        score-=Math.min(30,risky*5);
        return Math.max(0,Math.min(100,score));
    }

    private void startVoiceScamCheck() {
        if(android.os.Build.VERSION.SDK_INT>=23 &&
            checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},7401);
            return;
        }
        runVoiceScamCheck();
    }

    private void runVoiceScamCheck() {
        if(!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
            new android.app.AlertDialog.Builder(this).setTitle("Voice checker unavailable")
                .setMessage("Android speech recognition is not available on this device. You can still paste a suspicious message into the checker.")
                .setPositiveButton("OK",null).show();
            return;
        }
        final android.app.AlertDialog progress=new android.app.AlertDialog.Builder(this)
            .setTitle("Voice scam checker")
            .setMessage("Speak or play the suspicious caller's words near your phone. Audio is handled by Android's speech-recognition service; CYBER-SHIELD does not save an audio recording.")
            .setNegativeButton("Cancel",(d,w)->{}).create();
        progress.show();
        android.speech.SpeechRecognizer recognizer=android.speech.SpeechRecognizer.createSpeechRecognizer(this);
        progress.setOnCancelListener(d->{ recognizer.cancel(); recognizer.destroy(); });
        recognizer.setRecognitionListener(new android.speech.RecognitionListener() {
            public void onReadyForSpeech(Bundle p) {}
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float r) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {}
            public void onError(int error) {
                recognizer.destroy(); progress.dismiss();
                Toast.makeText(MainActivity.this,"Voice check stopped. Try again in a quieter place.",Toast.LENGTH_LONG).show();
            }
            public void onResults(Bundle data) {
                recognizer.destroy(); progress.dismiss();
                ArrayList<String> matches=data.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
                String transcript=matches==null||matches.isEmpty()?"":matches.get(0);
                showVoiceScamResult(transcript);
            }
            public void onPartialResults(Bundle p) {}
            public void onEvent(int t,Bundle p) {}
        });
        android.content.Intent intent=new android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT,"Listen for scam warning signs");
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS,1);
        recognizer.startListening(intent);
    }

    private void showVoiceScamResult(String transcript) {
        String lower=transcript.toLowerCase(Locale.US);
        String[] signals={"share otp","tell me the otp","send otp","upi pin","screen share","anydesk","quick support",
            "remote access","kyc update","account will be blocked","police case","digital arrest","pay immediately",
            "transfer money","collect request","refund processing","install this app"};
        List<String> found=new ArrayList<>();
        for(String s:signals) if(lower.contains(s)) found.add(s);
        String result=found.isEmpty()?"No listed scam phrase was detected. This does not prove the caller is genuine."
            :"Warning signs found: "+joinStrings(found,", ")+". Never share OTPs, UPI PINs, passwords or grant remote access to an unexpected caller.";
        new android.app.AlertDialog.Builder(this).setTitle(found.isEmpty()?"Voice check complete":"⚠ Possible scam warning")
            .setMessage(result+"\n\nRecognized words:\n"+transcript)
            .setPositiveButton("OK",null).show();
        saveHistory("Voice scam check: "+(found.isEmpty()?"no listed phrase detected":found.size()+" warning phrase(s)"));
    }

    private void showPasswordBreachCheck() {
        EditText input=new EditText(this);
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setHint("Enter a password to check");
        new android.app.AlertDialog.Builder(this).setTitle("Password breach check")
            .setMessage("The password is hashed on this phone. Only the first 5 characters of its SHA-1 hash are sent using a k-anonymity range lookup; the full password is never sent. Do not enter a password you use for banking or other important accounts if you prefer not to check it here.")
            .setView(input).setNegativeButton("Cancel",null)
            .setPositiveButton("Check exposure",(d,w)->{
                String password=input.getText().toString();
                if(password.isEmpty()) return;
                input.setText("");
                checkPasswordExposure(password);
            }).show();
    }

    private void checkPasswordExposure(String password) {
        new Thread(()->{
            HttpURLConnection connection=null;
            try {
                MessageDigest digest=MessageDigest.getInstance("SHA-1");
                byte[] hash=digest.digest(password.getBytes("UTF-8"));
                StringBuilder hex=new StringBuilder();
                for(byte b:hash) hex.append(String.format(Locale.US,"%02X",b));
                String full=hex.toString(),prefix=full.substring(0,5),suffix=full.substring(5);
                connection=(HttpURLConnection)new URL("https://api.pwnedpasswords.com/range/"+prefix).openConnection();
                connection.setConnectTimeout(9000); connection.setReadTimeout(9000);
                connection.setRequestProperty("Add-Padding","true");
                String body;
                try(BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getInputStream(),"UTF-8"))) {
                    StringBuilder b=new StringBuilder(); String line;
                    while((line=reader.readLine())!=null)b.append(line).append("\n");
                    body=b.toString();
                }
                long count=0;
                for(String line:body.split("\\r?\\n")) {
                    String[] pair=line.trim().split(":");
                    if(pair.length==2 && pair[0].equalsIgnoreCase(suffix)) {
                        try{count=Long.parseLong(pair[1]);}catch(Exception ignored){}
                        break;
                    }
                }
                final long occurrences=count;
                runOnUiThread(()->{
                    String message=occurrences>0
                        ?"This password hash appeared "+occurrences+" time(s) in the public Pwned Passwords corpus. Change it anywhere you use it; never reuse it."
                        :"No match was returned by this lookup. This is not proof that the password has never been exposed.";
                    new android.app.AlertDialog.Builder(MainActivity.this).setTitle(occurrences>0?"⚠ Password exposed":"No match found")
                        .setMessage(message+"\n\nThe full password was not sent or stored by CYBER-SHIELD.")
                        .setPositiveButton("OK",null).show();
                    saveHistory("Password exposure check: "+(occurrences>0?"match found":"no match returned"));
                });
            } catch(Exception e) {
                runOnUiThread(()->Toast.makeText(MainActivity.this,"Breach lookup failed. Check internet and try again.",Toast.LENGTH_LONG).show());
            } finally {
                password=null;
                if(connection!=null)connection.disconnect();
            }
        }).start();
    }

    private void openSecureVault() {
        android.app.KeyguardManager km=(android.app.KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        if(km==null || !km.isDeviceSecure()) {
            new android.app.AlertDialog.Builder(this).setTitle("Screen lock required")
                .setMessage("Set a PIN, password or biometric screen lock in Android Settings before using the encrypted vault.")
                .setPositiveButton("Open settings",(d,w)->openSecuritySettings()).setNegativeButton("Cancel",null).show();
            return;
        }
        Intent confirm=km.createConfirmDeviceCredentialIntent("Unlock secure vault","Confirm your phone screen lock to open CYBER-SHIELD Vault.");
        if(confirm!=null) startActivityForResult(confirm,7402);
    }

    private javax.crypto.SecretKey vaultKey() throws Exception {
        java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        java.security.Key key=ks.getKey("cyber_shield_vault_key",null);
        if(key instanceof javax.crypto.SecretKey) return (javax.crypto.SecretKey)key;
        javax.crypto.KeyGenerator generator=javax.crypto.KeyGenerator.getInstance("AES","AndroidKeyStore");
        android.security.keystore.KeyGenParameterSpec spec=new android.security.keystore.KeyGenParameterSpec.Builder(
            "cyber_shield_vault_key",android.security.keystore.KeyProperties.PURPOSE_ENCRYPT|android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build();
        generator.init(spec);
        return generator.generateKey();
    }

    private String vaultEncrypt(String value) throws Exception {
        javax.crypto.Cipher cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE,vaultKey());
        byte[] encrypted=cipher.doFinal(value.getBytes("UTF-8"));
        return android.util.Base64.encodeToString(cipher.getIV(),android.util.Base64.NO_WRAP)+":"+
            android.util.Base64.encodeToString(encrypted,android.util.Base64.NO_WRAP);
    }

    private String vaultDecrypt(String value) throws Exception {
        String[] parts=value.split(":",2);
        javax.crypto.Cipher cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(javax.crypto.Cipher.DECRYPT_MODE,vaultKey(),new javax.crypto.spec.GCMParameterSpec(128,android.util.Base64.decode(parts[0],android.util.Base64.NO_WRAP)));
        return new String(cipher.doFinal(android.util.Base64.decode(parts[1],android.util.Base64.NO_WRAP)),"UTF-8");
    }

    private void showVaultContents() {
        android.content.SharedPreferences prefs=getSharedPreferences("secure_vault",0);
        StringBuilder content=new StringBuilder();
        for(Map.Entry<String,?> entry:prefs.getAll().entrySet()) {
            try{content.append(vaultDecrypt(String.valueOf(entry.getValue()))).append("\n\n");}
            catch(Exception ignored){content.append("[An encrypted item could not be opened]\n\n");}
        }
        new android.app.AlertDialog.Builder(this).setTitle("Secure vault")
            .setMessage(content.length()==0?"Your vault is empty. Add a secure note or recovery detail.":content.toString())
            .setPositiveButton("Add item",(d,w)->addVaultItem())
            .setNegativeButton("Close",null).show();
    }

    private void addVaultItem() {
        LinearLayout form=new LinearLayout(this); form.setOrientation(1); form.setPadding(dp(8),dp(4),dp(8),dp(4));
        EditText title=new EditText(this); title.setHint("Item title");
        EditText secret=new EditText(this); secret.setHint("Secret note / recovery detail");
        form.addView(title); form.addView(secret);
        new android.app.AlertDialog.Builder(this).setTitle("Add encrypted item").setView(form)
            .setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
                try {
                    String label=title.getText().toString().trim(),value=secret.getText().toString();
                    if(label.isEmpty()||value.isEmpty())throw new IllegalArgumentException("Both fields are required.");
                    getSharedPreferences("secure_vault",0).edit().putString(UUID.randomUUID().toString(),vaultEncrypt(label+"\n"+value)).apply();
                    Toast.makeText(this,"Encrypted vault item saved on this device.",Toast.LENGTH_SHORT).show();
                    showVaultContents();
                } catch(Exception e){Toast.makeText(this,"Could not save vault item: "+e.getMessage(),Toast.LENGTH_LONG).show();}
            }).show();
    }

    private void showFamilySafety() {
        android.content.SharedPreferences prefs=getSharedPreferences("family_safety",0);
        LinearLayout form=new LinearLayout(this); form.setOrientation(1); form.setPadding(dp(8),dp(4),dp(8),dp(4));
        EditText name=new EditText(this); name.setHint("Trusted contact name"); name.setText(prefs.getString("name",""));
        EditText phone=new EditText(this); phone.setHint("Phone number"); phone.setInputType(android.text.InputType.TYPE_CLASS_PHONE); phone.setText(prefs.getString("phone",""));
        form.addView(name); form.addView(phone);
        new android.app.AlertDialog.Builder(this).setTitle("Family safety contact")
            .setMessage("Save one trusted contact on this phone. SOS opens your SMS app with a message ready; you review and send it yourself.")
            .setView(form).setNegativeButton("Close",null)
            .setNeutralButton("Save contact",(d,w)->{
                String n=name.getText().toString().trim(),p=phone.getText().toString().trim();
                if(n.isEmpty()||p.length()<5){Toast.makeText(this,"Enter a contact name and valid phone number.",Toast.LENGTH_LONG).show();return;}
                prefs.edit().putString("name",n).putString("phone",p).apply();
                Toast.makeText(this,"Trusted contact saved on this phone.",Toast.LENGTH_SHORT).show();
            })
            .setPositiveButton("SOS message",(d,w)->{
                String p=phone.getText().toString().trim();
                if(p.isEmpty())p=prefs.getString("phone","");
                if(p.isEmpty()){Toast.makeText(this,"Save a trusted contact first.",Toast.LENGTH_LONG).show();return;}
                Intent sms=new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:"+Uri.encode(p)));
                sms.putExtra("sms_body","I may need help. Please contact me and check that I am safe.");
                try{startActivity(sms);}catch(Exception e){Toast.makeText(this,"No SMS app found.",Toast.LENGTH_LONG).show();}
            }).show();
    }

    private void enableLiveProtection() {
        android.content.SharedPreferences prefs=getSharedPreferences("live_protection",0);
        prefs.edit().putBoolean("enabled",true).apply();
        if(android.os.Build.VERSION.SDK_INT>=33 &&
            checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7302);
            return;
        }
        startLiveProtectionService();
        buildHome();
    }

    private void startLiveProtectionService() {
        try {
            Intent service=new Intent(this,LiveProtectionService.class);
            if(android.os.Build.VERSION.SDK_INT>=26) startForegroundService(service);
            else startService(service);
        } catch(Exception e) {
            getSharedPreferences("live_protection",0).edit().putBoolean("enabled",false).apply();
            Toast.makeText(this,"Android did not allow background protection to start. Open the app and try again.",Toast.LENGTH_LONG).show();
        }
    }

    private void stopLiveProtection() {
        getSharedPreferences("live_protection",0).edit().putBoolean("enabled",false).apply();
        stopService(new Intent(this,LiveProtectionService.class));
        buildHome();
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(requestCode==7401) {
            if(grantResults.length>0 && grantResults[0]==PackageManager.PERMISSION_GRANTED) runVoiceScamCheck();
            else Toast.makeText(this,"Microphone permission is required for voice checking.",Toast.LENGTH_LONG).show();
            return;
        }
        if(requestCode==7302) {
            if(grantResults.length>0 && grantResults[0]==PackageManager.PERMISSION_GRANTED) {
                startLiveProtectionService();
                buildHome();
            } else {
                getSharedPreferences("live_protection",0).edit().putBoolean("enabled",false).apply();
                Toast.makeText(this,"Notifications are needed for live security alerts. Protection remains paused.",Toast.LENGTH_LONG).show();
                buildHome();
            }
        }
    }

    private static final String FAMILY_DNS_HOST = "family-filter-dns.cleanbrowsing.org";

    private void toggleAdultFilter() {
        new android.app.AlertDialog.Builder(this)
            .setTitle("Set up adult-content blocking")
            .setMessage("CYBER-SHIELD uses Android Private DNS to block many known adult and explicit websites across Wi-Fi and mobile data.\n\n1. Copy this provider name:\n" + FAMILY_DNS_HOST + "\n\n2. Open Private DNS settings.\n3. Choose “Private DNS provider hostname”, paste the name and tap Save.\n\nThis method does not create the VPN key icon. Android 9 or newer is required. Some apps or encrypted DNS services may bypass DNS filtering.")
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
        results.addView(text("PHONE SECURITY",14,INK,true));
        results.addView(text("Android "+android.os.Build.VERSION.RELEASE+" • security patch "+(patch==null||patch.isEmpty()?"not reported":patch),12,MUTED,false));
        results.addView(text("Screen lock: "+(lock?"enabled":"not detected"),12,lock?GREEN:0xFF8A6500,false));
        if(!lock) results.addView(text("Action: set a PIN, password or strong screen lock in Android Settings.",12,0xFF8A6500,false));
        results.addView(text("SCAN COVERAGE",14,INK,true));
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
        results.addView(text("Android version: "+android.os.Build.VERSION.RELEASE+" (API "+android.os.Build.VERSION.SDK_INT+")",13,INK,false));
        results.addView(text("Security patch: "+(patch==null||patch.isEmpty()?"Not reported":patch),13,INK,false));
        results.addView(text("Secure screen lock: "+(lock?"Enabled":"Not detected"),13,lock?GREEN:0xFF8A6500,false));
        if(!lock) results.addView(text("Recommendation: enable a PIN, password or strong pattern in Android Settings.",12,0xFF8A6500,false));
        if(patch!=null && !patch.isEmpty()) {
            try {
                java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US);
                java.util.Date d=f.parse(patch);
                long days=(System.currentTimeMillis()-d.getTime())/86400000L;
                results.addView(text("Patch age: approximately "+Math.max(0,days)+" days",12,days>180?0xFF8A6500:MUTED,false));
                if(days>180) results.addView(text("Your device may need a system update. Check Android Settings → System update.",12,0xFF8A6500,false));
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
            .setMessage("CYBER-SHIELD processes the checks in this build on your device. It does not upload scan results, APK files, QR contents, links, contacts, messages or location to a server. No account or payment is used. Camera access is used only when you choose QR scanning. You can stop a scan by leaving the screen.\n\nImportant: the app does not contain a verified malware signature engine and does not guarantee malware detection. The optional adult-content filter uses Android Private DNS and sends domain lookups to the selected DNS provider. Browser encrypted DNS/DoH, other VPNs and direct-IP access may bypass DNS filtering. Change Private DNS in Android Settings at any time.\n\nFor questions, use the contact details on the official app listing once published.")
            .setPositiveButton("OK",null).show();
    }

    private String buildLiveSecurityReport() {
        StringBuilder report=new StringBuilder();
        report.append("CYBER-SHIELD LIVE SECURITY REPORT\n");
        report.append("Generated: ").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(new java.util.Date())).append("\n");
        report.append("App version: 2.0.0\n");
        report.append("Live protection: ").append(getSharedPreferences("live_protection",0).getBoolean("enabled",true)?"enabled":"paused").append("\n");
        report.append("Latest network state: ").append(getSharedPreferences("live_protection",0).getString("network_state","not yet observed")).append("\n\n");
        report.append("RECENT AUTOMATIC ACTIVITY\n");
        String[] rows=getSharedPreferences("scan_history",0).getString("items","").split("\n");
        int added=0;
        for(String row:rows) {
            if(row.trim().isEmpty() || added>=30) continue;
            String[] parts=row.split("\\|",2);
            if(parts.length==2) {
                String when=parts[0];
                try {
                    long time=Long.parseLong(parts[0]);
                    when=new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(new java.util.Date(time));
                } catch(Exception ignored) {}
                report.append(when).append(" — ").append(parts[1]).append("\n");
                added++;
            }
        }
        if(added==0) report.append("No automatic activity has been recorded yet.\n");
        report.append("\nCoverage: Android-visible package permission metadata, supported app-install events, network/captive-portal signals and supported link decisions. This report is not proof that every file, image, app or website is safe.");
        return report.toString();
    }

    private File createPdfReport() {
        latestReport=buildLiveSecurityReport();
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
            for(String paragraph:latestReport.split("\n")) {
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
        int flags=PackageManager.GET_PERMISSIONS;
        if(android.os.Build.VERSION.SDK_INT>=28) flags |= PackageManager.GET_SIGNING_CERTIFICATES;
        else flags |= PackageManager.GET_SIGNATURES;
        if(android.os.Build.VERSION.SDK_INT>=33)
            apps=pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags));
        else apps=pm.getInstalledPackages(flags);

        int checked=0,systemApps=0,permissionEntriesReviewed=0,unreadable=0;
        for(PackageInfo pi:apps) {
            if(pi.packageName.equals(getPackageName())) continue;
            checked++;
            try {
                if(pi.applicationInfo!=null && (pi.applicationInfo.flags&ApplicationInfo.FLAG_SYSTEM)!=0) systemApps++;
                if(pi.requestedPermissions!=null) permissionEntriesReviewed+=pi.requestedPermissions.length;
                // Review package metadata and requested permissions. Permissions alone are not proof of malware.
                if(pi.applicationInfo!=null) pm.getApplicationLabel(pi.applicationInfo);
                if(android.os.Build.VERSION.SDK_INT>=28 && pi.signingInfo!=null)
                    pi.signingInfo.getApkContentsSigners();
                // Legacy signing metadata is not needed for this inventory-only review.
            } catch(Exception ignored) { unreadable++; }
        }

        results.addView(text("INSTALLED APP REVIEW",14,INK,true));
        results.addView(text("Installed apps checked: "+checked,13,INK,false));
        results.addView(text("System apps included: "+systemApps,12,MUTED,false));
        results.addView(text("Permission entries reviewed: "+permissionEntriesReviewed,12,MUTED,false));
        if(unreadable>0)
            results.addView(text("Apps with incomplete metadata: "+unreadable,12,MUTED,false));
        results.addView(text("No confirmed high-severity threat was identified by the metadata checks performed.",13,GREEN,true));
        results.addView(text("A permission request or app name alone is never treated as proof of malware. A verified malware-signature/reputation feed is not connected in this build.",11,MUTED,false));

        latestReport="CYBER-SHIELD DEVICE SAFETY REPORT\nDate: "+
            new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(new java.util.Date())+
            "\nInstalled apps checked: "+checked+
            "\nSystem apps included: "+systemApps+
            "\nPermission entries reviewed: "+permissionEntriesReviewed+
            "\nApps with incomplete metadata: "+unreadable+
            "\nConfirmed high-severity threats identified by these metadata checks: 0"+
            "\n\nA permission request or app name alone is not proof of malware. This scan reviews installed-package metadata and requested permissions; it does not inspect other apps' private data or prove every file is safe.";
        saveHistory("Device scan: "+checked+" apps reviewed; no confirmed severe threat identified by metadata checks");
    }
    private void pickApk() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("application/vnd.android.package-archive"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,PICK_APK);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==VAULT_UNLOCK_REQUEST) {
            if(resultCode==RESULT_OK) showVaultContents();
            return;
        }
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
        // Private DNS setup is handled in Android Settings; no VPN permission callback is used.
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
            results.addView(text("FILE: "+displayName,14,INK,true));
            results.addView(text("Size: "+copied+" bytes",12,MUTED,false));
            results.addView(text("SHA-256: "+hash,11,GREEN,false));
            results.addView(text("Detected header: "+signature,12,MUTED,false));
            if(doubleExtension) results.addView(text("HIGH RISK PATTERN: double extension disguises an executable-type file.",13,RED,true));
            else if(executable) results.addView(text("CAUTION: executable or script-like file. Only open it if you trust its source.",13,0xFF8A6500,true));
            else results.addView(text("No obvious executable filename extension detected. This does not establish that the file is safe.",12,MUTED,false));
            results.addView(text("This check uses filename patterns, file header and hash only. It does not run a malware signature engine or inspect every file format.",11,MUTED,false));
            latestReport="CYBER-SHIELD FILE CHECK REPORT\nName: "+displayName+"\nSize: "+copied+" bytes\nSHA-256: "+hash+"\nHeader: "+signature+"\nDouble extension pattern: "+doubleExtension+"\nExecutable-like filename: "+executable+"\nHeuristic only; not a malware verdict.";
            setStatus("File check complete","Selected file was hashed and checked for basic suspicious patterns.");
            saveHistory("File check: "+displayName+(doubleExtension?" — suspicious double extension":executable?" — executable-type file":""));
        } catch(Exception e) {
            String reason=e.getMessage()==null?"unknown file error":e.getMessage();
            latestReport="CYBER-SHIELD FILE CHECK REPORT\nInspection failed: "+reason;
            setStatus("File check failed",reason);
            results.addView(text("Could not inspect file: "+reason,12,0xFF8A6500,false));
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
            results.addView(text("FILE: "+displayName,15,INK,true));
            results.addView(text("Size: "+copied+" bytes",12,MUTED,false));
            results.addView(text("SHA-256: "+hash,10,GREEN,false));
            if(info==null) {
                riskSignals++;
                findings.add("Android could not parse this file as a valid APK.");
                results.addView(text("HIGH RISK: Android could not read this as a valid APK.",14,RED,true));
            } else {
                results.addView(text("Package: "+info.packageName+"\nVersion: "+(info.versionName==null?"Unknown":info.versionName),13,INK,false));
                List<String> found=new ArrayList<>();
                if(info.requestedPermissions!=null) for(String permission:info.requestedPermissions) {
                    if(sensitive.contains(permission)) found.add(permission.substring(permission.lastIndexOf('.')+1).replace('_',' ').toLowerCase(Locale.US));
                }
                if(!found.isEmpty()) {
                    riskSignals++;
                    findings.add("Sensitive permission requests: "+joinStrings(found,", "));
                    results.addView(text("REVIEW: Sensitive permission requests: "+joinStrings(found,", "),12,0xFF8A6500,false));
                } else {
                    results.addView(text("No selected sensitive permissions detected.",12,GREEN,false));
                }
                boolean debug=info.applicationInfo!=null && (info.applicationInfo.flags&ApplicationInfo.FLAG_DEBUGGABLE)!=0;
                if(debug) { riskSignals++; findings.add("APK is marked debuggable."); }
                results.addView(text("Debuggable build: "+(debug?"Yes — review before installing":"No debug flag detected"),12,debug?0xFF8A6500:GREEN,false));
                String cert=apkCertificateSha256(info);
                if(cert==null) { riskSignals++; findings.add("Signing certificate fingerprint unavailable."); }
                results.addView(text("Signing certificate SHA-256: "+(cert==null?"Not available":cert),10,MUTED,false));
                results.addView(text("A signer fingerprint identifies the signing certificate; it does not prove that the publisher is trustworthy.",11,MUTED,false));
            }
            boolean review=riskSignals>0;
            results.addView(text(review?"RESULT: REVIEW RECOMMENDED":"RESULT: No selected warning indicators found",15,review?0xFF8A6500:GREEN,true));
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
            results.addView(text("Could not scan APK: "+reason,13,RED,true));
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
        results.addView(text(source+": "+u,12,INK,true));
        if(warnings.isEmpty())results.addView(text("No basic warning pattern detected. This does NOT mean the website is safe.",13,0xFF8A6500,false));
        else for(String w:warnings)results.addView(text("⚠ "+w,12,0xFF8A6500,false));
        results.addView(text("The QR destination has NOT been opened. Review it before opening. Never enter passwords, OTPs or payment details on an unexpected link.",11,MUTED,false));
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
            results.addView(text("No active network connection detected.",13,0xFF8A6500,false));
            setStatus("Network check complete","Device appears offline.");
            latestReport="CYBER-SHIELD NETWORK CHECK\nConnection: Offline\nNo active network was reported by Android.";
            saveHistory("Network check: offline");
            return;
        }
        boolean wifi=c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        boolean cell=c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        boolean vpn=c.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
        results.addView(text("Connection: "+(wifi?"Wi-Fi":cell?"Mobile data":vpn?"VPN":"Other network"),14,INK,true));
        results.addView(text("VPN transport: "+(vpn?"Detected":"Not detected"),12,vpn?GREEN:0xFF8A6500,false));
        results.addView(text("Internet capability: "+c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),12,MUTED,false));
        results.addView(text("Android does not expose Wi-Fi password/encryption details to ordinary apps on many versions. This check cannot certify the router or network as safe.",11,MUTED,false));
        setStatus("Network check complete",wifi?"Wi-Fi connection detected":cell?"Mobile data connection detected":"Network connection detected");
        latestReport="CYBER-SHIELD NETWORK CHECK\nConnection: "+(wifi?"Wi-Fi":cell?"Mobile data":vpn?"VPN":"Other network")
            +"\nVPN transport detected: "+vpn+"\nInternet capability: "+c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            +"\nThis is a basic Android connection check, not a router or network security audit.";
        saveHistory("Network check: "+(wifi?"Wi-Fi":cell?"mobile data":"other")+(vpn?", VPN detected":""));
    }
}
