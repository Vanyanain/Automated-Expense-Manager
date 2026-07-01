package com.smartwallet.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Locale;

public class MoneyUtilTest {

    @Test
    public void toMinor_inr_rounds_correctly() {
        assertEquals(12550L, MoneyUtil.toMinor(new BigDecimal("125.50"), "INR"));
        assertEquals(12550L, MoneyUtil.toMinor(new BigDecimal("125.495"), "INR"));
        assertEquals(12549L, MoneyUtil.toMinor(new BigDecimal("125.494"), "INR"));
    }

    @Test
    public void toMinor_jpy_has_no_minor_unit() {
        assertEquals(1500L, MoneyUtil.toMinor(new BigDecimal("1500"), "JPY"));
        assertEquals(1500L, MoneyUtil.toMinor(new BigDecimal("1500.4"), "JPY"));
    }

    @Test
    public void toMinor_bhd_uses_thousandths() {
        assertEquals(12345L, MoneyUtil.toMinor(new BigDecimal("12.345"), "BHD"));
    }

    @Test
    public void toMajor_round_trips() {
        BigDecimal v = MoneyUtil.toMajor(12550L, "INR");
        assertEquals(new BigDecimal("125.50"), v);
    }

    @Test
    public void format_inr_has_rupee_symbol_or_INR() {
        String out = MoneyUtil.format(12550L, "INR", new Locale("en", "IN"));
        assertTrue("INR formatting should include ₹ or INR: " + out,
                   out.contains("\u20B9") || out.toUpperCase(Locale.ROOT).contains("INR")
                   || out.contains("Rs"));
    }

    @Test
    public void symbol_known_currencies() {
        assertEquals("\u20B9", MoneyUtil.symbol("INR"));
        assertEquals("$",       MoneyUtil.symbol("USD"));
        assertEquals("\u20AC",  MoneyUtil.symbol("EUR"));
        assertEquals("\u00A3",  MoneyUtil.symbol("GBP"));
    }

    @Test
    public void factorFor_handles_lowercase() {
        assertEquals(1,    MoneyUtil.factorFor("jpy"));
        assertEquals(100,  MoneyUtil.factorFor("usd"));
        assertEquals(1000, MoneyUtil.factorFor("bhd"));
        assertEquals(100,  MoneyUtil.factorFor("unknownxyz"));
    }
}
