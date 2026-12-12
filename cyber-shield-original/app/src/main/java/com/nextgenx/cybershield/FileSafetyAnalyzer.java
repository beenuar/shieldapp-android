package com.nextgenx.cybershield;

import java.util.Locale;

/** Offline file-name and magic-header heuristics; not a malware signature engine. */
final class FileSafetyAnalyzer {
    private FileSafetyAnalyzer() {}

    static boolean hasDisguisedExecutableExtension(String name) {
        String value=name==null?"":name.toLowerCase(Locale.US);
        return value.matches(".*\\\\.(pdf|jpg|jpeg|png|txt|doc|docx)\\\\.(apk|exe|bat|cmd|scr|js|vbs|sh)$");
    }

    static boolean looksExecutableByName(String name) {
        String value=name==null?"":name.toLowerCase(Locale.US);
        return value.endsWith(".apk")||value.endsWith(".exe")||value.endsWith(".dll")||
            value.endsWith(".bat")||value.endsWith(".cmd")||value.endsWith(".scr")||
            value.endsWith(".js")||value.endsWith(".vbs")||value.endsWith(".sh");
    }

    static String classifyHeader(byte[] head, int length) {
        if(head==null || length<4) return "Unknown / unclassified";
        if(head[0]=='P' && head[1]=='K') return "ZIP archive";
        if(head[0]=='M' && head[1]=='Z') return "Windows executable (MZ)";
        if(head[0]=='%' && head[1]=='P' && head[2]=='D' && head[3]=='F') return "PDF document";
        if(head[0]==(byte)0x7f && head[1]=='E' && head[2]=='L' && head[3]=='F') return "Linux/Android ELF executable";
        return "Unknown / unclassified";
    }
}
