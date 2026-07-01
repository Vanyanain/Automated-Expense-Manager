package com.smartwallet.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class ExchangeRateConverterTest {

    private ExchangeRateConverter converter;

    @Before
    public void setUp() {
        Map<String, Double> rates = new HashMap<>();
        rates.put("USD", 1.0);
        rates.put("INR", 83.0);
        rates.put("EUR", 0.92);
        rates.put("JPY", 150.0);
        converter = new ExchangeRateConverter("USD", rates);
    }

    @Test
    public void sameCurrency_isIdentity() {
        assertEquals(100.0, converter.convert(100.0, "USD", "USD"), 0.0001);
        assertEquals(500.0, converter.convert(500.0, "INR", "INR"), 0.0001);
    }

    @Test
    public void baseToOther() {
        // 10 USD -> INR at 83 = 830
        assertEquals(830.0, converter.convert(10.0, "USD", "INR"), 0.0001);
    }

    @Test
    public void otherToBase() {
        // 830 INR -> USD = 10
        assertEquals(10.0, converter.convert(830.0, "INR", "USD"), 0.0001);
    }

    @Test
    public void crossRate_viaBase() {
        // 83 INR -> EUR: 83/83 = 1 USD -> 0.92 EUR
        assertEquals(0.92, converter.convert(83.0, "INR", "EUR"), 0.0001);
    }

    @Test
    public void caseInsensitiveCodes() {
        assertEquals(830.0, converter.convert(10.0, "usd", "inr"), 0.0001);
    }

    @Test
    public void supports_knownAndBase() {
        assertTrue(converter.supports("USD"));
        assertTrue(converter.supports("INR"));
        assertFalse(converter.supports("GBP"));
        assertFalse(converter.supports(null));
    }

    @Test
    public void convertMinor_usdToInr() {
        // 1000 cents = $10.00 -> INR 830.00 -> 83000 paise
        long result = converter.convertMinor(1000, "USD", 100, "INR", 100);
        assertEquals(83000L, result);
    }

    @Test
    public void convertMinor_usdToJpy_zeroDecimals() {
        // $10.00 -> JPY at 150 = ¥1500, JPY factor = 1
        long result = converter.convertMinor(1000, "USD", 100, "JPY", 1);
        assertEquals(1500L, result);
    }

    @Test
    public void unknownCurrency_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> converter.convert(10.0, "USD", "GBP"));
    }
}
