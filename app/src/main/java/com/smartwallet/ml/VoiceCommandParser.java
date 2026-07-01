package com.smartwallet.ml;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses a spoken expense command into amount / merchant / category hint.
 * Examples it handles:
 *   "add 500 rupees for coffee at Starbucks"
 *   "spent 250 on chai at chaayos"
 *   "log 1200 groceries"
 *   "add fifty rupees for tea"
 *
 * Pure Java — JVM-tested, mirrors {@link ReceiptParser}'s style. Category is a
 * coarse keyword hint; the caller can refine it with {@link CategoryClassifier}.
 */
public final class VoiceCommandParser {

    private VoiceCommandParser() {}

    public static final class Result {
        public final long amountMinor;
        @Nullable public final String merchant;
        @Nullable public final String categoryHint;
        @Nullable public final String rawDescription;

        Result(long amountMinor, String merchant, String categoryHint, String rawDescription) {
            this.amountMinor = amountMinor;
            this.merchant = merchant;
            this.categoryHint = categoryHint;
            this.rawDescription = rawDescription;
        }
    }

    private static final Pattern NUMERIC_AMOUNT = Pattern.compile(
            "\\b([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)\\b");

    // "at MERCHANT" — merchant is the trailing token group.
    private static final Pattern AT_MERCHANT = Pattern.compile(
            "\\bat\\s+([a-zA-Z][a-zA-Z0-9 &'._-]{1,40})$", Pattern.CASE_INSENSITIVE);

    // "for X" / "on X" description (used as category hint + note).
    private static final Pattern FOR_DESC = Pattern.compile(
            "\\b(?:for|on)\\s+([a-zA-Z][a-zA-Z0-9 &'._-]{1,40}?)(?:\\s+at\\s+|$)",
            Pattern.CASE_INSENSITIVE);

    /** Returns a parsed command, or null if no amount could be found. */
    @Nullable
    public static Result parse(@Nullable String utterance) {
        if (utterance == null) return null;
        String text = utterance.trim();
        if (text.isEmpty()) return null;

        String lower = text.toLowerCase(Locale.ROOT);

        // 1. Amount — numeric first, then spelled-out fallback.
        long amountMinor = 0;
        Matcher am = NUMERIC_AMOUNT.matcher(lower);
        if (am.find()) {
            amountMinor = toMinor(am.group(1));
        } else {
            amountMinor = wordsToMinor(lower);
        }
        if (amountMinor <= 0) return null;

        // 2. Merchant — "at X" at the end.
        String merchant = null;
        Matcher mer = AT_MERCHANT.matcher(text);
        if (mer.find()) merchant = mer.group(1).trim();

        // 3. Description / category hint — "for X" or "on X".
        String description = null;
        Matcher fd = FOR_DESC.matcher(text);
        if (fd.find()) description = fd.group(1).trim();

        String categoryHint = description != null ? keywordCategory(description) : null;
        if (categoryHint == null) categoryHint = keywordCategory(lower);

        return new Result(amountMinor, merchant, categoryHint, description);
    }

    private static long toMinor(String amount) {
        try {
            BigDecimal v = new BigDecimal(amount.replace(",", ""));
            return v.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
        } catch (Exception e) {
            return 0;
        }
    }

    // Minimal spelled-out number support for small amounts ("fifty", "two hundred").
    private static long wordsToMinor(String text) {
        String[] tokens = text.split("\\s+");
        long total = 0, current = 0;
        boolean any = false;
        for (String t : tokens) {
            Long unit = wordValue(t);
            if (unit == null) continue;
            any = true;
            if (unit == 100) {
                current = (current == 0 ? 1 : current) * 100;
            } else if (unit == 1000) {
                current = (current == 0 ? 1 : current) * 1000;
                total += current;
                current = 0;
            } else {
                current += unit;
            }
        }
        total += current;
        return any ? total * 100 : 0;
    }

    @Nullable
    private static Long wordValue(String w) {
        switch (w) {
            case "zero": return 0L;
            case "one": return 1L;   case "two": return 2L;     case "three": return 3L;
            case "four": return 4L;  case "five": return 5L;    case "six": return 6L;
            case "seven": return 7L; case "eight": return 8L;   case "nine": return 9L;
            case "ten": return 10L;  case "eleven": return 11L; case "twelve": return 12L;
            case "thirteen": return 13L; case "fourteen": return 14L; case "fifteen": return 15L;
            case "sixteen": return 16L; case "seventeen": return 17L; case "eighteen": return 18L;
            case "nineteen": return 19L; case "twenty": return 20L; case "thirty": return 30L;
            case "forty": return 40L; case "fifty": return 50L; case "sixty": return 60L;
            case "seventy": return 70L; case "eighty": return 80L; case "ninety": return 90L;
            case "hundred": return 100L; case "thousand": return 1000L;
            default: return null;
        }
    }

    @Nullable
    private static String keywordCategory(String text) {
        String t = text.toLowerCase(Locale.ROOT);
        if (containsAny(t, "coffee", "chai", "tea", "restaurant", "lunch", "dinner",
                "breakfast", "food", "snack", "swiggy", "zomato")) return "Food & Dining";
        if (containsAny(t, "grocery", "groceries", "vegetables", "supermarket")) return "Groceries";
        if (containsAny(t, "uber", "ola", "cab", "taxi", "metro", "bus", "fuel",
                "petrol", "diesel", "auto")) return "Transport";
        if (containsAny(t, "movie", "netflix", "game", "concert")) return "Entertainment";
        if (containsAny(t, "medicine", "pharmacy", "doctor", "hospital")) return "Health";
        if (containsAny(t, "shirt", "shoes", "clothes", "shopping", "amazon",
                "flipkart")) return "Shopping";
        if (containsAny(t, "electricity", "water", "rent", "bill", "recharge")) return "Bills & Utilities";
        return null;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) if (haystack.contains(n)) return true;
        return false;
    }
}
