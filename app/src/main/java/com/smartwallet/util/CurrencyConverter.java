package com.smartwallet.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.smartwallet.data.remote.ExchangeRateConverter;

import java.util.Map;

/**
 * App-facing currency helper. Wraps the pure {@link ExchangeRateConverter} with
 * minor-unit handling (via {@link MoneyUtil#factorFor}) and a notion of a "home"
 * currency, so the rest of the app can convert foreign-currency receipts into
 * the user's home currency for dashboards and totals.
 *
 * Kept free of Android dependencies so the conversion behavior is unit-tested.
 */
public final class CurrencyConverter {

    private final String homeCurrency;
    private final ExchangeRateConverter converter;
    private final boolean ratesStale;

    public CurrencyConverter(@NonNull String homeCurrency,
                             @NonNull String rateBase,
                             @NonNull Map<String, Double> rates,
                             boolean ratesStale) {
        this.homeCurrency = homeCurrency.toUpperCase();
        this.converter = new ExchangeRateConverter(rateBase, rates);
        this.ratesStale = ratesStale;
    }

    public String getHomeCurrency() { return homeCurrency; }

    /** Whether the cached rates are old enough that conversions are approximate. */
    public boolean areRatesStale() { return ratesStale; }

    public boolean canConvert(@Nullable String from) {
        if (from == null) return false;
        return from.equalsIgnoreCase(homeCurrency)
                || (converter.supports(from) && converter.supports(homeCurrency));
    }

    /**
     * Convert a minor-unit amount in {@code fromCurrency} to the home currency,
     * returning home-currency minor units. If the source is already the home
     * currency, returns it unchanged. Throws if a needed rate is missing.
     */
    public long toHomeMinor(long amountMinor, @NonNull String fromCurrency) {
        if (fromCurrency.equalsIgnoreCase(homeCurrency)) return amountMinor;
        int fromFactor = MoneyUtil.factorFor(fromCurrency);
        int homeFactor = MoneyUtil.factorFor(homeCurrency);
        return converter.convertMinor(amountMinor, fromCurrency, fromFactor,
                homeCurrency, homeFactor);
    }

    /** Generic minor-unit conversion between any two supported currencies. */
    public long convertMinor(long amountMinor, @NonNull String from, @NonNull String to) {
        if (from.equalsIgnoreCase(to)) return amountMinor;
        return converter.convertMinor(amountMinor, from, MoneyUtil.factorFor(from),
                to, MoneyUtil.factorFor(to));
    }
}
