package com.smartwallet.ml;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts {@link ParsedReceipt} from the raw OCR text of a receipt.
 *
 * Design notes
 *  - Pure Java: no Android imports, fully unit-testable with JVM tests.
 *  - Per-field confidence: each extractor returns a score, the worst score wins
 *    if multiple candidates compete.
 *  - Receipt layouts vary wildly. The strategy is "highest-scoring candidate":
 *      • for amount: prefer the line tagged "TOTAL"/"AMOUNT"/"GRAND TOTAL",
 *        ignore "SUBTOTAL"/"TAX"/"DISCOUNT"; tie-break by being the largest value.
 *      • for date: prefer lines near the top, prefer formats with explicit separators.
 *      • for merchant: prefer the first non-trivial line (most receipts put the brand at top).
 *
 * Currencies handled: INR (₹, Rs, Rs.), USD ($), EUR (€), GBP (£), JPY (¥).
 *
 * <h3>Edge cases consciously handled</h3>
 * <ul>
 *   <li>OCR digit confusions ('O'↔'0', 'l'/'I'↔'1', 'S'↔'5') in amounts.</li>
 *   <li>Comma vs dot as decimal separator (European receipts).</li>
 *   <li>Indian lakh formatting "1,23,456.78".</li>
 *   <li>Two-digit years, written-out months ("23 Jan 2024", "Jan 23, 2024").</li>
 *   <li>"Subtotal" lines that would otherwise look like totals.</li>
 * </ul>
 */
public class ReceiptParser {

    // ---- AMOUNT ----------------------------------------------------------

    /** Lines that explicitly mark the grand total — strongest signal. */
    private static final Pattern TOTAL_KEYWORD = Pattern.compile(
        "(?i)\\b(grand\\s*total|total\\s*amount|amount\\s*due|amount\\s*payable|net\\s*payable|net\\s*amount|total)\\b"
    );

    /** Lines we must NOT treat as totals. */
    private static final Pattern NEGATIVE_TOTAL_KEYWORD = Pattern.compile(
        "(?i)\\b(sub[-\\s]*total|tax|gst|vat|cgst|sgst|igst|service\\s*charge|tip|discount|change|cash\\s*back|cashback|tendered|paid|received|round\\s*off)\\b"
    );

    /**
     * Money-shaped numbers. Examples it matches:
     *   125.50  1,234.50  1.234,50  1,23,456.78  ₹125  $1,234.50  Rs. 99
     * The decimal separator is captured so we can normalize.
     */
    private static final Pattern MONEY = Pattern.compile(
        "(?:(?<curr>₹|Rs\\.?|INR|\\$|USD|€|EUR|£|GBP|¥|JPY)\\s*)?"
        + "(?<num>\\d{1,3}(?:[,.\\s]\\d{2,3})*(?:[.,]\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)",
        Pattern.CASE_INSENSITIVE
    );

    // ---- DATE ------------------------------------------------------------

    /** Date format candidates, in priority order. */
    private static final List<String> DATE_PATTERNS = Arrays.asList(
        "dd/MM/yyyy", "dd-MM-yyyy", "dd.MM.yyyy",
        "MM/dd/yyyy", "MM-dd-yyyy",
        "yyyy-MM-dd", "yyyy/MM/dd",
        "dd/MM/yy", "dd-MM-yy", "dd.MM.yy",
        "MM/dd/yy",
        "d MMM yyyy", "dd MMM yyyy", "d MMMM yyyy", "dd MMMM yyyy",
        "MMM d, yyyy", "MMM dd, yyyy", "MMMM d, yyyy", "MMMM dd, yyyy",
        "d-MMM-yyyy", "dd-MMM-yyyy",
        "d MMM yy", "dd MMM yy"
    );

    /** Numeric-date locator (lets us scan first, then format-fit). */
    private static final Pattern NUMERIC_DATE = Pattern.compile(
        "\\b(\\d{1,4}[-/.\\s]\\d{1,2}[-/.\\s]\\d{1,4})\\b"
    );

    /** Date with written month — locale-permissive. */
    private static final Pattern WRITTEN_DATE = Pattern.compile(
        "\\b("
        + "\\d{1,2}\\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*\\s+\\d{2,4}"
        + "|(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*\\s+\\d{1,2},?\\s+\\d{2,4}"
        + ")\\b",
        Pattern.CASE_INSENSITIVE
    );

    // ---- MERCHANT --------------------------------------------------------

    /** Lines that obviously aren't merchant names. */
    private static final Pattern NOT_A_MERCHANT_LINE = Pattern.compile(
        "(?i)^("
        + "receipt|invoice|bill|order|tax\\s*invoice|tax\\s*id|gstin|cin|fssai|pan"
        + "|address|tel|phone|mob|mobile|email|website|www"
        + "|cashier|server|table|order\\s*no|bill\\s*no|invoice\\s*no|customer"
        + "|thank\\s*you|visit\\s*again|powered\\s*by"
        + "|\\d+\\s*[/\\-.]\\s*\\d+\\s*[/\\-.]\\s*\\d+"  // dates only
        + "|[\\d\\s/\\-.,()+:]+"                          // numeric-only lines
        + ").*$"
    );

    // ---- CURRENCIES ------------------------------------------------------

    private static final Map<String, String> CURRENCY_TOKEN_TO_CODE = new HashMap<>();
    static {
        CURRENCY_TOKEN_TO_CODE.put("₹",   "INR");
        CURRENCY_TOKEN_TO_CODE.put("rs",  "INR");
        CURRENCY_TOKEN_TO_CODE.put("rs.", "INR");
        CURRENCY_TOKEN_TO_CODE.put("inr", "INR");
        CURRENCY_TOKEN_TO_CODE.put("$",   "USD");
        CURRENCY_TOKEN_TO_CODE.put("usd", "USD");
        CURRENCY_TOKEN_TO_CODE.put("€",   "EUR");
        CURRENCY_TOKEN_TO_CODE.put("eur", "EUR");
        CURRENCY_TOKEN_TO_CODE.put("£",   "GBP");
        CURRENCY_TOKEN_TO_CODE.put("gbp", "GBP");
        CURRENCY_TOKEN_TO_CODE.put("¥",   "JPY");
        CURRENCY_TOKEN_TO_CODE.put("jpy", "JPY");
    }

    private final String defaultCurrency;

    public ReceiptParser() { this("INR"); }

    public ReceiptParser(String defaultCurrency) {
        this.defaultCurrency = defaultCurrency;
    }

    public ParsedReceipt parse(String rawText) {
        ParsedReceipt r = new ParsedReceipt();
        r.rawText = rawText;
        if (rawText == null || rawText.trim().isEmpty()) return r;

        String[] lines = rawText.split("\\r?\\n");

        extractMerchant(lines, r);
        extractAmount(lines, r);
        extractDate(lines, r);
        if (r.currency == null) r.currency = defaultCurrency;

        return r;
    }

    // =====================================================================
    // MERCHANT
    // =====================================================================

    private void extractMerchant(String[] lines, ParsedReceipt out) {
        // Heuristic: walk from top; first line of >=3 alphabetic chars that isn't
        // an address, phone, ID, date, or numeric line wins.
        for (int i = 0; i < Math.min(lines.length, 6); i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            String compact = line.replaceAll("[^\\p{L}\\p{N}\\s]", "").trim();
            if (compact.length() < 3) continue;
            if (NOT_A_MERCHANT_LINE.matcher(line).matches()) continue;

            long letters = compact.chars().filter(Character::isLetter).count();
            if (letters < 3) continue;

            out.merchantName = normalizeMerchant(line);
            // Top line gets highest confidence; lower lines decay.
            out.merchantConfidence = Math.max(0.55f, 0.95f - 0.1f * i);
            return;
        }
        out.merchantConfidence = 0f;
    }

    static String normalizeMerchant(String raw) {
        String s = raw.trim();
        // Strip trailing punctuation/digits often left over from store IDs.
        s = s.replaceAll("\\s*[#\\-:]\\s*\\d+\\s*$", "");
        // Collapse whitespace.
        s = s.replaceAll("\\s+", " ");
        // Title-case if entirely upper-case (common on receipts).
        if (s.equals(s.toUpperCase(Locale.ROOT)) && s.length() > 3) {
            StringBuilder out = new StringBuilder();
            boolean capNext = true;
            for (char c : s.toCharArray()) {
                if (Character.isWhitespace(c)) { out.append(c); capNext = true; }
                else if (capNext)              { out.append(Character.toUpperCase(c)); capNext = false; }
                else                           { out.append(Character.toLowerCase(c)); }
            }
            s = out.toString();
        }
        return s;
    }

    // =====================================================================
    // AMOUNT
    // =====================================================================

    private void extractAmount(String[] lines, ParsedReceipt out) {
        Candidate best = null;

        for (int i = 0; i < lines.length; i++) {
            String line = repairOcrDigits(lines[i]);
            if (line.trim().isEmpty()) continue;

            boolean hasNeg = NEGATIVE_TOTAL_KEYWORD.matcher(line).find();
            boolean hasPos = TOTAL_KEYWORD.matcher(line).find();

            // Skip lines that mention sub-total/tax UNLESS they ALSO say "total".
            if (hasNeg && !hasPos) continue;

            Matcher m = MONEY.matcher(line);
            while (m.find()) {
                String numText = m.group("num");
                String currToken = m.group("curr");
                Double value = parseMoney(numText);
                if (value == null) continue;

                Candidate c = new Candidate();
                c.value = value;
                c.lineIndex = i;
                c.hasTotalKeyword = hasPos;
                c.currency = currToken == null
                    ? null
                    : CURRENCY_TOKEN_TO_CODE.get(currToken.toLowerCase(Locale.ROOT));

                // If no currency attached directly to the number, scan the rest of
                // the line for a currency symbol (handles trailing "€" / "Rs." etc.).
                if (c.currency == null) {
                    c.currency = scanLineForCurrency(line);
                }

                // Score:
                //  +0.6 base for any money match
                //  +0.3 if line has TOTAL keyword
                //  +0.05 nudge for being later (totals usually near bottom)
                //  +0.05 for explicit currency symbol
                float score = 0.6f;
                if (hasPos) score += 0.3f;
                score += 0.05f * Math.min(1f, (float) i / lines.length);
                if (currToken != null) score += 0.05f;
                c.score = score;

                if (best == null || better(c, best)) best = c;
            }
        }

        if (best == null) {
            out.amountConfidence = 0f;
            return;
        }

        out.totalAmountMinor = Math.round(best.value * 100);
        out.amountConfidence = Math.min(1f, best.score);
        if (best.currency != null) out.currency = best.currency;
    }

    /**
     * Tie-break rule when two candidates compete:
     *  1. A "total"-tagged candidate beats an untagged one.
     *  2. Higher score wins.
     *  3. Larger value wins (tax/discount are usually smaller than the grand total).
     */
    private static boolean better(Candidate a, Candidate b) {
        if (a.hasTotalKeyword != b.hasTotalKeyword) return a.hasTotalKeyword;
        if (Math.abs(a.score - b.score) > 0.01f) return a.score > b.score;
        return a.value > b.value;
    }

    /**
     * Scan a full line for any currency token (after the number or anywhere on the line).
     * Returns the ISO 4217 code or null.
     */
    private static String scanLineForCurrency(String line) {
        if (line.indexOf('\u20B9') >= 0) return "INR";  // ₹
        if (line.indexOf('\u20AC') >= 0) return "EUR";  // €
        if (line.indexOf('\u00A3') >= 0) return "GBP";  // £
        if (line.indexOf('\u00A5') >= 0) return "JPY";  // ¥
        if (line.indexOf('$') >= 0) return "USD";
        String lower = line.toLowerCase(Locale.ROOT);
        if (lower.matches(".*\\brs\\.?\\b.*")  || lower.contains(" inr")) return "INR";
        if (lower.matches(".*\\busd\\b.*")) return "USD";
        if (lower.matches(".*\\beur\\b.*")) return "EUR";
        if (lower.matches(".*\\bgbp\\b.*")) return "GBP";
        if (lower.matches(".*\\bjpy\\b.*")) return "JPY";
        return null;
    }

    /**
     * Replace common OCR mis-reads inside numeric contexts only.
     * Looks at the already-repaired char to the left and the raw char to the right,
     * so a run like "1OO" repairs all the way ("1" → enables second "O" → enables third).
     */
    static String repairOcrDigits(String line) {
        char[] out = new char[line.length()];
        for (int i = 0; i < line.length(); i++) out[i] = line.charAt(i);

        for (int i = 0; i < out.length; i++) {
            char c = out[i];
            boolean leftIsDigit  = i > 0 && Character.isDigit(out[i - 1]);
            boolean rightIsDigit = i + 1 < out.length && Character.isDigit(line.charAt(i + 1));
            // Also treat decimal/group separators as part of the number context.
            boolean leftIsSep  = i > 0 && (out[i - 1] == '.' || out[i - 1] == ',');
            boolean rightIsSep = i + 1 < out.length
                    && (line.charAt(i + 1) == '.' || line.charAt(i + 1) == ',');

            if (leftIsDigit || rightIsDigit || (leftIsSep && rightIsDigit)
                    || (leftIsDigit && rightIsSep)) {
                switch (c) {
                    case 'O': case 'o': out[i] = '0'; break;
                    case 'l': case 'I': out[i] = '1'; break;
                    case 'S': out[i] = '5'; break;
                    case 'B': out[i] = '8'; break;
                    default: break;
                }
            }
        }
        return new String(out);
    }

    /**
     * Parse a money number with locale-permissive separators.
     * Handles:
     *   1234.50        → 1234.50
     *   1,234.50       → 1234.50
     *   1.234,50       → 1234.50 (European)
     *   1,23,456.78    → 123456.78 (Indian)
     *   125            → 125.00
     */
    static Double parseMoney(String raw) {
        if (raw == null) return null;
        String s = raw.trim().replaceAll("\\s+", "");
        if (s.isEmpty()) return null;

        int lastDot   = s.lastIndexOf('.');
        int lastComma = s.lastIndexOf(',');

        String decimalSep;
        if (lastDot < 0 && lastComma < 0) {
            decimalSep = null;
        } else if (lastDot > lastComma) {
            decimalSep = ".";
        } else if (lastComma > lastDot) {
            // Comma is the decimal ONLY if it has 1–2 trailing digits.
            int trailing = s.length() - lastComma - 1;
            decimalSep = (trailing >= 1 && trailing <= 2) ? "," : null;
        } else {
            decimalSep = null;
        }

        String normalized;
        if (decimalSep == null) {
            normalized = s.replaceAll("[.,]", "");
        } else if (decimalSep.equals(".")) {
            normalized = s.replace(",", "");
        } else {
            normalized = s.replace(".", "").replace(',', '.');
        }

        try {
            return Double.parseDouble(normalized);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static class Candidate {
        double value;
        int lineIndex;
        boolean hasTotalKeyword;
        String currency;
        float score;
    }

    // =====================================================================
    // DATE
    // =====================================================================

    private void extractDate(String[] lines, ParsedReceipt out) {
        Long best = null;
        float bestScore = 0f;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];

            Long parsed = findDateInLine(line);
            if (parsed == null) continue;

            // Reject dates clearly in the future or too far in the past
            // (most receipts are within 5 years either side of "now").
            long now = System.currentTimeMillis();
            long fiveYears = 5L * 365 * 24 * 60 * 60 * 1000;
            if (parsed > now + 86400000L) continue;       // tomorrow or later → reject
            if (parsed < now - fiveYears) continue;

            float score = 0.6f;
            // Top of receipt = more likely the transaction date.
            score += 0.4f * (1f - Math.min(1f, (float) i / Math.max(1, lines.length)));

            if (score > bestScore) {
                bestScore = score;
                best = parsed;
            }
        }

        if (best != null) {
            out.date = best;
            out.dateConfidence = Math.min(1f, bestScore);
        }
    }

    static Long findDateInLine(String line) {
        // Try written-month dates first; they're unambiguous.
        Matcher mw = WRITTEN_DATE.matcher(line);
        if (mw.find()) {
            Long t = tryParseAll(mw.group(1));
            if (t != null) return t;
        }
        Matcher mn = NUMERIC_DATE.matcher(line);
        while (mn.find()) {
            Long t = tryParseAll(mn.group(1));
            if (t != null) return t;
        }
        return null;
    }

    private static Long tryParseAll(String candidate) {
        // Normalize separators to '/' for numeric patterns.
        String normalized = candidate.replaceAll("[\\s.\\-]", "/");
        for (String pattern : DATE_PATTERNS) {
            SimpleDateFormat sdf = new SimpleDateFormat(
                pattern.replaceAll("[-.]", "/"),
                Locale.ENGLISH
            );
            sdf.setLenient(false);
            sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
            try {
                Date d = sdf.parse(pattern.contains("MMM") ? candidate : normalized);
                if (d != null) {
                    Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                    cal.setTime(d);
                    int year = cal.get(Calendar.YEAR);
                    // SimpleDateFormat with "yy" sometimes parses as year ~1924.
                    // Promote any year < 1970 by 100.
                    if (year < 1970 && year > 1900) {
                        cal.add(Calendar.YEAR, 100);
                        d = cal.getTime();
                    }
                    return d.getTime();
                }
            } catch (ParseException ignored) {
                // Try next pattern.
            }
        }
        return null;
    }
}
