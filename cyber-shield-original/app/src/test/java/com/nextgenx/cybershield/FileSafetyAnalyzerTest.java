package com.nextgenx.cybershield;

import org.junit.Test;
import static org.junit.Assert.*;

public class FileSafetyAnalyzerTest {
    @Test public void detectsDisguisedExecutableExtensions() {
        assertTrue(FileSafetyAnalyzer.hasDisguisedExecutableExtension("invoice.pdf.apk"));
        assertTrue(FileSafetyAnalyzer.hasDisguisedExecutableExtension("photo.jpg.exe"));
        assertFalse(FileSafetyAnalyzer.hasDisguisedExecutableExtension("invoice.pdf"));
    }

    @Test public void identifiesExecutableLikeNames() {
        assertTrue(FileSafetyAnalyzer.looksExecutableByName("setup.apk"));
        assertTrue(FileSafetyAnalyzer.looksExecutableByName("run.js"));
        assertFalse(FileSafetyAnalyzer.looksExecutableByName("holiday.jpg"));
    }

    @Test public void classifiesCommonFileHeaders() {
        assertEquals("ZIP archive", FileSafetyAnalyzer.classifyHeader(new byte[]{'P','K',3,4},4));
        assertEquals("Windows executable (MZ)", FileSafetyAnalyzer.classifyHeader(new byte[]{'M','Z',0,0},4));
        assertEquals("PDF document", FileSafetyAnalyzer.classifyHeader(new byte[]{'%','P','D','F'},4));
        assertEquals("Linux/Android ELF executable", FileSafetyAnalyzer.classifyHeader(new byte[]{0x7f,'E','L','F'},4));
        assertEquals("Unknown / unclassified", FileSafetyAnalyzer.classifyHeader(new byte[]{0,0,0,0},4));
    }

    @Test public void handlesMissingOrShortHeaders() {
        assertEquals("Unknown / unclassified", FileSafetyAnalyzer.classifyHeader(null,0));
        assertEquals("Unknown / unclassified", FileSafetyAnalyzer.classifyHeader(new byte[]{'P','K'},2));
    }
}
