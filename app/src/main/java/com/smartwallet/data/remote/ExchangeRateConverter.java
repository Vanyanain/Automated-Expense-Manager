package com.smartwallet.data.remote;

import androidx.annotation.NonNull;

import java.util.Map;

/**
 * Pure currency-conversion math over a rates table expressed relative to a
 * single base currency. No Android or network dependencies, so it's covered by
 * plain JVM unit tests.
 *
 * Rates map a currency code to "units of that currency per 1 unit of base".
 * Example with base = USD: {"USD":1.0, "INR":83.2, "EUR":0.92}.
 */
public final class ExchangeRateConverter {

    private final String base;
    private final Map<String, Double> rates;

    public ExchangeRateConverter(@NonNull String base, @NonNull Map<String, Double> rates) {
        this.base = base.toUpperCase();
        this.rates = rates;
    }

    public boolean supports(String code) {
        if (code == null) return false;
        String c = code.toUpperCase();
        return c.equals(base) || rates.containsKey(c);
    }

    private double rateOf(String code) {
        String c = code.toUpperCase();
        if (c.equals(base)) return 1.0;
        Double r = rates.get(c);
        if (r == null) throw new IllegalArgumentException("Unknown currency: " + code);
        if (r <= 0) throw new IllegalArgumentException("Invalid rate for: " + code);
        return r;
    }

    /**
     * Convert a major-unit amount from one currency to another.
     * Cross-rate via the base: amount / rate(from) * rate(to).
     */
    public double convert(double amount, String from, String to) {
        double inBase = amount / rateOf(from);
        return inBase * rateOf(to);
    }

    /**
     * Convert a minor-unit (integer) amount between currencies, returning minor
     * units in the target currency. fromFactor/toFactor are the minor-unit
     * factors (e.g. 100 for USD/INR, 1 for JPY, 1000 for BHD).
     */
    public long convertMinor(long amountMinor, String from, int fromFactor,
                             String to, int toFactor) {
        double major = (double) amountMinor / fromFactor;
        double convertedMajor = convert(major, from, to);
        return Math.round(convertedMajor * toFactor);
    }
}
