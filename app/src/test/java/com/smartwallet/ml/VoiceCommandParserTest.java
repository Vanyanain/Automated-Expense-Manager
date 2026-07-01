package com.smartwallet.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.smartwallet.ml.VoiceCommandParser.Result;

import org.junit.Test;

public class VoiceCommandParserTest {

    @Test public void fullCommand() {
        Result r = VoiceCommandParser.parse("add 500 rupees for coffee at Starbucks");
        assertNotNull(r);
        assertEquals(50000, r.amountMinor);
        assertTrue("Starbucks".equalsIgnoreCase(r.merchant));
        assertEquals("Food & Dining", r.categoryHint);
    }

    @Test public void spentOnAt() {
        Result r = VoiceCommandParser.parse("spent 250 on chai at chaayos");
        assertNotNull(r);
        assertEquals(25000, r.amountMinor);
        assertTrue("chaayos".equalsIgnoreCase(r.merchant));
        assertEquals("Food & Dining", r.categoryHint);
    }

    @Test public void logGroceries() {
        Result r = VoiceCommandParser.parse("log 1200 groceries");
        assertNotNull(r);
        assertEquals(120000, r.amountMinor);
        assertEquals("Groceries", r.categoryHint);
    }

    @Test public void decimalAndComma() {
        Result r = VoiceCommandParser.parse("add 1,500.50 for uber");
        assertNotNull(r);
        assertEquals(150050, r.amountMinor);
        assertEquals("Transport", r.categoryHint);
    }

    @Test public void spelledOutFifty() {
        Result r = VoiceCommandParser.parse("add fifty rupees for tea");
        assertNotNull(r);
        assertEquals(5000, r.amountMinor);
    }

    @Test public void spelledOutTwoHundred() {
        Result r = VoiceCommandParser.parse("two hundred for movie");
        assertNotNull(r);
        assertEquals(20000, r.amountMinor);
        assertEquals("Entertainment", r.categoryHint);
    }

    @Test public void atMerchantOnly() {
        Result r = VoiceCommandParser.parse("paid 99 at swiggy");
        assertNotNull(r);
        assertEquals(9900, r.amountMinor);
        assertTrue("swiggy".equalsIgnoreCase(r.merchant));
    }

    @Test public void noAmountReturnsNull() {
        assertNull(VoiceCommandParser.parse("hello there"));
        assertNull(VoiceCommandParser.parse(""));
        assertNull(VoiceCommandParser.parse(null));
    }
}
