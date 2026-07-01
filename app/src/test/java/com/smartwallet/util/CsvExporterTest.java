package com.smartwallet.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class CsvExporterTest {

    @Test public void plainFieldUnchanged() {
        assertEquals("plain", CsvExporter.escape("plain"));
    }

    @Test public void commaGetsQuoted() {
        assertEquals("\"has,comma\"", CsvExporter.escape("has,comma"));
    }

    @Test public void quoteGetsDoubledAndWrapped() {
        assertEquals("\"has\"\"quote\"", CsvExporter.escape("has\"quote"));
    }

    @Test public void newlineGetsQuoted() {
        assertEquals("\"line\nbreak\"", CsvExporter.escape("line\nbreak"));
    }

    @Test public void emptyAndNull() {
        assertEquals("", CsvExporter.escape(""));
        assertEquals("", CsvExporter.escape(null));
    }

    @Test public void unicodePlainUnchanged() {
        assertEquals("Caf\u00e9 R&D", CsvExporter.escape("Caf\u00e9 R&D"));
    }
}
