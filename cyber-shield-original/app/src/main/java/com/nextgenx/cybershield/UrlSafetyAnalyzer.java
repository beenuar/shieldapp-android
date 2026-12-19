package com.nextgenx.cybershield;

import java.net.IDN;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Offline URL warning-pattern checks. An empty warning list is not a verdict
 * that a destination is trustworthy; this class never makes network requests.
 */
final class UrlSafetyAnalyzer {
    private static final int MAX_URL_LENGTH = 2048;
    private static final Set<String> SHORTENERS = new HashSet<>(Arrays.asList(
            "bit.ly", "t.co", "tinyurl.com", "goo.gl", "is.gd",
            "cutt.ly", "ow.ly", "rebrand.ly", "shorturl.at", "rb.gy"
    ));

    private UrlSafetyAnalyzer() {}

    static List<String> analyze(String raw) {
        List<String> warnings = new ArrayList<>();
        String value = raw == null ? "" : raw.trim();

        if (value.isEmpty() || value.length() > MAX_URL_LENGTH) {
            warnings.add("Invalid or unreadable web address");
            return warnings;
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.isWhitespace(value.charAt(i)) || Character.isISOControl(value.charAt(i))) {
                warnings.add("Address contains spaces or control characters");
                return warnings;
            }
        }

        try {
            URI parsed = new URI(value.contains("://") ? value : "https://" + value);
            String scheme = parsed.getScheme();
            String host = parsed.getHost();

            if (scheme == null || host == null || host.trim().isEmpty()) {
                warnings.add("Invalid or unreadable web address");
                return warnings;
            }

            if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) {
                warnings.add("Unsupported web address scheme");
            } else if (!"https".equalsIgnoreCase(scheme)) {
                warnings.add("Not using HTTPS");
            }

            String normalizedHost = host.toLowerCase(Locale.US);
            String asciiHost;
            try {
                asciiHost = IDN.toASCII(normalizedHost, IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.US);
            } catch (IllegalArgumentException invalidDomain) {
                warnings.add("Domain contains invalid or unusual characters");
                return warnings;
            }

            if (asciiHost.matches("[0-9.]+") || asciiHost.contains(":")) {
                warnings.add("Uses a raw IP address instead of a normal domain");
            }
            if (asciiHost.startsWith("xn--") || asciiHost.contains(".xn--")) {
                warnings.add("Internationalized domain: check for look-alike characters");
            }
            if (asciiHost.split("\\.").length > 5) {
                warnings.add("Unusually deep subdomain");
            }
            if (asciiHost.contains("secure-login")
                    || asciiHost.contains("verify-account")
                    || asciiHost.contains("wallet-connect")
                    || asciiHost.contains("free-gift")
                    || asciiHost.contains("password-reset")) {
                warnings.add("Contains wording often used in phishing lures");
            }
            if (parsed.getRawUserInfo() != null) {
                warnings.add("Contains user information before the host; verify the actual destination carefully");
            }
            if (asciiHost.length() > 50) {
                warnings.add("Unusually long domain name");
            }
            if (SHORTENERS.contains(asciiHost)) {
                warnings.add("Link shortener hides the final destination");
            }
            if ("localhost".equals(asciiHost) || asciiHost.endsWith(".local") || asciiHost.endsWith(".localhost")) {
                warnings.add("Uses a local-only host name, not a normal public website");
            }
            int port = parsed.getPort();
            if (port != -1 && port != 80 && port != 443) {
                warnings.add("Uses a non-standard web port");
            }
        } catch (Exception exception) {
            warnings.add("URL format could not be parsed");
        }
        return warnings;
    }
}
