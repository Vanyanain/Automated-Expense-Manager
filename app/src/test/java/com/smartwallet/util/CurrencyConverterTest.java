package com.smartwallet.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class CurrencyConverterTest {

    private CurrencyConverter converter;

    @Before
    public void setUp() {
        Map<String, Double> rates = new HashMap<>();
        rates.put("USD", 1.0);
        rates.put("INR", 83.0);
        rates.put("EUR", 0.92);
        rates.put("JPY", 150.0);
        converter = new CurrencyConverter("INR", "USD", rates, false);
    }

    @Test
    public void homeCurrency_identity() {
        assertEquals(50000L, converter.toHomeMinor(50000L, "INR"));
    }

    @Test
    public void usdToHomeInr() {
        // $10.00 -> 830 INR -> 83000 paise
        assertEquals(83000L, converter.toHomeMinor(1000L, "USD"));
    }

    @Test
    public void eurToHomeInr() {
        // €9.20 -> 10 USD -> 830 INR -> 83000 paise
        assertEquals(83000L, converter.toHomeMinor(920L, "EUR"));
    }

    @Test
    public void genericConvert_usdToJpy() {
        // $10.00 -> ¥1500 (JPY minor factor = 1)
        assertEquals(1500L, converter.convertMinor(1000L, "USD", "JPY"));
    }

    @Test
    public void canConvert_knownAndHome() {
        assertTrue(converter.canConvert("USD"));
        assertTrue(converter.canConvert("INR"));
        assertFalse(converter.canConvert("GBP"));
        assertFalse(converter.canConvert(null));
    }

    @Test
    public void staleRates_flagged() {
        Map<String, Double> rates = new HashMap<>();
        rates.put("USD", 1.0);
        rates.put("INR", 83.0);
        CurrencyConverter stale = new CurrencyConverter("INR", "USD", rates, true);
        assertTrue(stale.areRatesStale());
    }

    @Test
    public void missingRate_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> converter.toHomeMinor(1000L, "GBP"));
    }

    @Test
    public void notStale_whenFresh() {
        assertFalse(converter.areRatesStale());
        assertEquals("INR", converter.getHomeCurrency());
    }
}
