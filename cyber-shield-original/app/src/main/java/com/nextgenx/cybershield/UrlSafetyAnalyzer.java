package com.nextgenx.cybershield;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Offline warning-pattern checks only; never treats an unflagged URL as proven safe. */
final class UrlSafetyAnalyzer {
    private UrlSafetyAnalyzer() {}

    static List<String> analyze(String raw) {
        List<String> warnings = new ArrayList<>();
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            warnings.add("Invalid or unreadable web address");
            return warnings;
        }
        try {
            URI parsed = new URI(value.contains("://") ? value : "https://" + value);
            String scheme = parsed.getScheme();
            String host = parsed.getHost();
            if (host == null || host.trim().isEmpty()) {
                warnings.add("Invalid or unreadable web address");
                return warnings;
            }

            String normalizedHost = host.toLowerCase(Locale.US);
            if (!"https".equalsIgnoreCase(scheme)) {
                warnings.add("Not using HTTPS");
            }
            if (normalizedHost.matches("[0-9.]+") || normalizedHost.contains(":")) {
                warnings.add("Uses a raw IP address instead of a normal domain");
            }
            if (normalizedHost.startsWith("xn--") || normalizedHost.contains(".xn--")) {
                warnings.add("Internationalized domain: check for look-alike characters");
            }
            if (normalizedHost.split("\\.").length > 5) {
                warnings.add("Unusually deep subdomain");
            }
            if (normalizedHost.contains("secure-login")
                    || normalizedHost.contains("verify-account")
                    || normalizedHost.contains("wallet-connect")
                    || normalizedHost.contains("free-gift")
                    || normalizedHost.contains("password-reset")) {
                warnings.add("Contains wording often used in phishing lures");
            }
            if (parsed.getRawUserInfo() != null) {
                warnings.add("Contains user information before the host; verify the actual destination carefully");
            }
            if (normalizedHost.length() > 50) {
                warnings.add("Unusually long domain name");
            }
        } catch (Exception exception) {
            warnings.add("URL format could not be parsed");
        }
        return warnings;
    }
}
