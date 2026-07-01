package com.smartwallet.ml;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses Indian bank / UPI transaction SMS into a structured result. Handles the
 * common formats from SBI, HDFC, ICICI, Axis, Kotak, and UPI apps (GPay,
 * PhonePe, Paytm). Pure Java — no Android deps — so it's JVM unit-tested.
 *
 * Philosophy: be conservative. Only return a result when we're confident a
 * message is a debit/credit with an amount; otherwise return null so the caller
 * ignores OTPs, promos, and balance-only alerts. Results become DRAFT expenses
 * the user confirms — never auto-confirmed.
 */
public final class SmsParser {

    private SmsParser() {}

    public enum Direction { DEBIT, CREDIT }

    public static final class Result {
        public final long amountMinor;
        public final Direction direction;
        @Nullable public final String merchant;
        @Nullable public final String account; // masked tail, e.g. "XX1234"
        public final String currency;

        Result(long amountMinor, Direction direction, String merchant,
               String account, String currency) {
            this.amountMinor = amountMinor;
            this.direction = direction;
            this.merchant = merchant;
            this.account = account;
            this.currency = currency;
        }
    }

    // Amount: "Rs. 1,234.56" / "INR 500" / "Rs1234" / "Rs 1,00,000"
    // Plain digit runs are matched first (so "2500.00" isn't truncated to "250"),
    // then Indian comma-grouped numbers.
    private static final Pattern AMOUNT = Pattern.compile(
            "(?:RS|INR|₹)\\.??\\s?("
          + "[0-9]{1,3}(?:,[0-9]{2,3})+(?:\\.[0-9]{1,2})?"  // grouped (needs >=1 comma): 1,00,000
          + "|[0-9]+(?:\\.[0-9]{1,2})?"                      // plain full run: 2500 or 2500.00
          + ")",
            Pattern.CASE_INSENSITIVE);

    // Debit / credit keywords.
    private static final Pattern DEBIT = Pattern.compile(
            "\\b(debited|debit|spent|paid|withdrawn|sent|purchase|deducted)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CREDIT = Pattern.compile(
            "\\b(credited|credit|received|deposited|refund)\\b",
            Pattern.CASE_INSENSITIVE);

    // Account tail: "A/c XX1234", "ac no. ...5678", "card ending 4321"
    private static final Pattern ACCOUNT = Pattern.compile(
            "(?:a/c|ac|acct|account|card)\\D{0,12}?(?:x|\\*){0,}\\s?([0-9]{3,4})\\b",
            Pattern.CASE_INSENSITIVE);

    // Merchant for debits: "at MERCHANT", "to MERCHANT". We deliberately do NOT
    // use "for" as a merchant lead because "debited for Rs X" is common.
    private static final Pattern MERCHANT_TO = Pattern.compile(
            "(?:\\bat\\s+|\\bto\\s+|\\btowards\\s+)([A-Za-z][A-Za-z0-9 &._-]{1,40}?)" +
            "(?:\\s+on\\b|\\s+ref\\b|\\s+via\\b|\\s+using\\b|\\s+upi\\b|\\.|,|;|$)",
            Pattern.CASE_INSENSITIVE);
    // Merchant for credits: "received from NAME", "from NAME".
    private static final Pattern MERCHANT_FROM = Pattern.compile(
            "(?:\\bfrom\\s+)([A-Za-z][A-Za-z0-9 &._-]{1,40}?)" +
            "(?:\\s+on\\b|\\s+ref\\b|\\s+via\\b|\\s+using\\b|\\s+upi\\b|\\.|,|;|$)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern VPA = Pattern.compile(
            "\\b([a-zA-Z0-9._-]{2,})@[a-zA-Z]{2,}\\b");

    // Messages we must NOT treat as transactions.
    private static final Pattern IGNORE = Pattern.compile(
            "\\b(otp|one[ -]?time password|will expire|do not share|"
          + "available balance is|avl bal|requesting|requested|collect request|"
          + "is your verification|congratulations)\\b",
            Pattern.CASE_INSENSITIVE);
    // Promo language: if present, never treat as a real transaction.
    private static final Pattern PROMO = Pattern.compile(
            "\\b(offer|cashback up to|win |voucher|discount|sale|"
          + "get \\d+% |upto \\d+%|limited period)\\b",
            Pattern.CASE_INSENSITIVE);

    /** Returns a parsed result, or null if the SMS isn't a recognized debit/credit. */
    @Nullable
    public static Result parse(@Nullable String body) {
        if (body == null || body.trim().isEmpty()) return null;

        // Promos and collect-requests are never transactions, full stop.
        if (PROMO.matcher(body).find()) return null;

        // Skip OTPs / balance-only / collect requests.
        if (IGNORE.matcher(body).find()) {
            if (!(DEBIT.matcher(body).find() || CREDIT.matcher(body).find())) return null;
            // An OTP message that also says "debited" is contradictory; stay safe.
            if (body.toLowerCase(Locale.ROOT).contains("otp")) return null;
        }

        Matcher am = AMOUNT.matcher(body);
        if (!am.find()) return null;
        long amountMinor = toMinor(am.group(1));
        if (amountMinor <= 0) return null;

        Direction direction;
        if (DEBIT.matcher(body).find()) direction = Direction.DEBIT;
        else if (CREDIT.matcher(body).find()) direction = Direction.CREDIT;
        else return null; // no clear direction -> not a transaction

        String account = null;
        Matcher ac = ACCOUNT.matcher(body);
        if (ac.find()) account = "XX" + ac.group(1);

        String merchant = extractMerchant(body, direction);

        return new Result(amountMinor, direction, merchant, account, "INR");
    }

    @Nullable
    private static String extractMerchant(String body, Direction direction) {
        Pattern primary = direction == Direction.CREDIT ? MERCHANT_FROM : MERCHANT_TO;
        Matcher m = primary.matcher(body);
        if (m.find()) {
            String raw = m.group(1).trim();
            raw = raw.replaceAll("(?i)\\b(ref no|refno|ref|txn|upi|id)\\b.*$", "").trim();
            if (!raw.isEmpty() && !raw.matches("(?i)(rs|inr)?\\s?[0-9.,]+")) {
                return cleanMerchant(raw);
            }
        }
        Matcher v = VPA.matcher(body);
        if (v.find()) return cleanMerchant(v.group(1));
        return null;
    }

    private static String cleanMerchant(String raw) {
        // Title-case-ish; collapse whitespace.
        String s = raw.replaceAll("\\s+", " ").trim();
        if (s.length() > 40) s = s.substring(0, 40).trim();
        return s;
    }

    private static long toMinor(String amount) {
        try {
            BigDecimal v = new BigDecimal(amount.replace(",", ""));
            return v.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact();
        } catch (Exception e) {
            return 0;
        }
    }

    /** Convenience: parse a batch, dropping nulls. */
    @NonNull
    public static List<Result> parseAll(@NonNull List<String> bodies) {
        List<Result> out = new ArrayList<>();
        for (String b : bodies) {
            Result r = parse(b);
            if (r != null) out.add(r);
        }
        return out;
    }
}
