package com.nextgenx.cybershield;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import androidx.documentfile.provider.DocumentFile;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Periodically reviews files only inside a folder explicitly selected by the owner. */
public class DownloadFolderWatchWorker extends Worker {
    private static final String CHANNEL = "folder_file_alerts";
    private static final long MAX_FILE_BYTES = 250L * 1024L * 1024L;

    public DownloadFolderWatchWorker(Context context, WorkerParameters params) {
        super(context, params);
    }

    @Override public Result doWork() {
        Context context=getApplicationContext();
        String tree=context.getSharedPreferences("folder_watch",0).getString("tree_uri",null);
        if(tree==null) return Result.success();
        try {
            DocumentFile root=DocumentFile.fromTreeUri(context,Uri.parse(tree));
            if(root==null || !root.canRead()) return Result.success();
            Set<String> seen=new HashSet<>(context.getSharedPreferences("folder_watch",0)
                .getStringSet("seen_hashes",new HashSet<>()));
            List<String> alerts=new ArrayList<>();
            int[] count={0};
            scanDirectory(root,0,seen,alerts,count);
            context.getSharedPreferences("folder_watch",0).edit()
                .putStringSet("seen_hashes",seen).putInt("last_file_count",count[0])
                .putLong("last_scan",System.currentTimeMillis()).apply();
            if(!alerts.isEmpty()) {
                postAlert(context,alerts);
                android.content.SharedPreferences history=context.getSharedPreferences("scan_history",0);
                String oldHistory=history.getString("items","");
                String entry=System.currentTimeMillis()+"|Background folder review: "+alerts;
                String[] rows=(entry+"\n"+oldHistory).split("\n");
                StringBuilder saved=new StringBuilder();
                for(int i=0;i<Math.min(100,rows.length);i++) if(!rows[i].trim().isEmpty()) saved.append(rows[i]).append("\n");
                history.edit().putString("items",saved.toString()).apply();
            }
        } catch(Exception ignored) {
            // Folder permission may have been revoked by Android or the owner.
        }
        return Result.success();
    }

    private void scanDirectory(DocumentFile folder,int depth,Set<String> seen,List<String> alerts,int[] count) {
        if(depth>8 || count[0]>=3000) return;
        DocumentFile[] children;
        try { children=folder.listFiles(); } catch(Exception e) { return; }
        for(DocumentFile file:children) {
            if(count[0]>=3000) break;
            if(file.isDirectory()) { scanDirectory(file,depth+1,seen,alerts,count); continue; }
            if(!file.isFile() || file.length()>MAX_FILE_BYTES) continue;
            String name=file.getName()==null?"unknown":file.getName();
            if(!name.toLowerCase(Locale.US).endsWith(".apk")) continue;
            count[0]++;
            try {
                MessageDigest digest=MessageDigest.getInstance("SHA-256");
                byte[] header=new byte[8]; int headerSize=0;
                try(InputStream in=getApplicationContext().getContentResolver().openInputStream(file.getUri())) {
                    if(in==null) continue;
                    byte[] buffer=new byte[8192]; int n;
                    while((n=in.read(buffer))>0) {
                        digest.update(buffer,0,n);
                        if(headerSize<header.length) {
                            int copy=Math.min(n,header.length-headerSize);
                            System.arraycopy(buffer,0,header,headerSize,copy);
                            headerSize+=copy;
                        }
                    }
                }
                StringBuilder hash=new StringBuilder();
                for(byte b:digest.digest()) hash.append(String.format(Locale.US,"%02x",b));
                String key=hash.toString();
                if(!seen.add(key)) continue;
                boolean disguised=FileSafetyAnalyzer.hasDisguisedExecutableExtension(name);
                boolean executable=FileSafetyAnalyzer.looksExecutableByName(name);
                String headerType=FileSafetyAnalyzer.classifyHeader(header,headerSize);
                boolean executableHeader=headerType.contains("executable");
                if(disguised || executable || executableHeader) {
                    alerts.add(name+" — "+(disguised?"double extension":executableHeader?headerType:"executable-type filename"));
                }
            } catch(Exception ignored) {}
        }
        if(seen.size()>2000) {
            // Keep a bounded, recent set to avoid unbounded local preference growth.
            List<String> values=new ArrayList<>(seen);
            seen.clear();
            for(int i=Math.max(0,values.size()-1500);i<values.size();i++) seen.add(values.get(i));
        }
    }

    private void postAlert(Context context,List<String> alerts) {
        if(Build.VERSION.SDK_INT>=33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        if(manager==null) return;
        if(Build.VERSION.SDK_INT>=26) manager.createNotificationChannel(new NotificationChannel(
            CHANNEL,"Suspicious file alerts",NotificationManager.IMPORTANCE_DEFAULT));
        StringBuilder details=new StringBuilder();
        for(int i=0;i<Math.min(5,alerts.size());i++) details.append("• ").append(alerts.get(i)).append("\n");
        if(alerts.size()>5) details.append("And ").append(alerts.size()-5).append(" more file(s).");
        Notification.Builder builder=Build.VERSION.SDK_INT>=26
            ? new Notification.Builder(context,CHANNEL) : new Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("CYBER-SHIELD: review new files")
            .setContentText(alerts.size()+" new file(s) need a safety review")
            .setStyle(new Notification.BigTextStyle().bigText(details.toString()))
            .setAutoCancel(true);
        manager.notify(9401,builder.build());
    }
}
