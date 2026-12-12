package com.nextgenx.cybershield;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class UrlSafetyAnalyzerTest {
    @Test public void emptyInputIsRejected() {
        assertTrue(UrlSafetyAnalyzer.analyze("  ").contains("Invalid or unreadable web address"));
    }

    @Test public void malformedInputIsRejected() {
        assertFalse(UrlSafetyAnalyzer.analyze("http://").isEmpty());
    }

    @Test public void plainDomainDefaultsToHttpsAndHasNoBasicWarning() {
        assertTrue(UrlSafetyAnalyzer.analyze("example.com").isEmpty());
    }

    @Test public void httpIsFlagged() {
        assertTrue(UrlSafetyAnalyzer.analyze("http://example.com").contains("Not using HTTPS"));
    }

    @Test public void unsupportedSchemesAreFlagged() {
        assertTrue(UrlSafetyAnalyzer.analyze("ftp://example.com")
                .contains("Unsupported web address scheme"));
    }

    @Test public void suspiciousLureTermsAreFlagged() {
        assertTrue(UrlSafetyAnalyzer.analyze("https://secure-login.example.com")
                .contains("Contains wording often used in phishing lures"));
    }

    @Test public void rawIpAddressIsFlagged() {
        assertTrue(UrlSafetyAnalyzer.analyze("https://192.0.2.10")
                .contains("Uses a raw IP address instead of a normal domain"));
    }

    @Test public void urlUserInfoIsFlaggedButAtInQueryIsNot() {
        List<String> deceptive = UrlSafetyAnalyzer.analyze("https://trusted.example@evil.example/path");
        assertTrue(deceptive.stream().anyMatch(s -> s.contains("user information")));
        assertTrue(UrlSafetyAnalyzer.analyze("https://example.com/?contact=a@b.com").isEmpty());
    }

    @Test public void deepSubdomainIsFlagged() {
        assertTrue(UrlSafetyAnalyzer.analyze("https://a.b.c.d.e.f.example.com")
                .contains("Unusually deep subdomain"));
    }

    @Test public void knownShortenersAreFlagged() {
        assertTrue(UrlSafetyAnalyzer.analyze("https://bit.ly/abc")
                .contains("Link shortener hides the final destination"));
    }

    @Test public void localHostsAreFlagged() {
        assertTrue(UrlSafetyAnalyzer.analyze("http://router.local")
                .contains("Uses a local-only host name, not a normal public website"));
    }

    @Test public void unusualPortsAreFlagged() {
        assertTrue(UrlSafetyAnalyzer.analyze("https://example.com:8448")
                .contains("Uses a non-standard web port"));
    }

    @Test public void whitespaceIsRejected() {
        assertTrue(UrlSafetyAnalyzer.analyze("https://exa mple.com")
                .contains("Address contains spaces or control characters"));
    }

    @Test public void overlongInputIsRejected() {
        StringBuilder value = new StringBuilder("https://example.com/");
        while (value.length() <= 2048) value.append('a');
        assertTrue(UrlSafetyAnalyzer.analyze(value.toString())
                .contains("Invalid or unreadable web address"));
    }
}
