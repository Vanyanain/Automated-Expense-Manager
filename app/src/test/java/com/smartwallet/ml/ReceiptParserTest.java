package com.smartwallet.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Unit tests for {@link ReceiptParser}. Pure JVM, no Android dependencies.
 */
public class ReceiptParserTest {

    private ReceiptParser parser;

    @Before
    public void setUp() {
        parser = new ReceiptParser("INR");
    }

    // ---------------- AMOUNT EXTRACTION ----------------

    @Test
    public void parses_indian_grocery_receipt_total() {
        String text = String.join("\n",
            "BIG BAZAAR",
            "Shop 12, Sector 14",
            "GSTIN: 06AAACR1234A1Z5",
            "",
            "Atta 5kg          250.00",
            "Milk 1L            65.00",
            "Subtotal          315.00",
            "GST @ 5%           15.75",
            "Grand Total       330.75",
            "Cash Tendered     400.00",
            "Change             69.25",
            "",
            "Date: 23/01/2024"
        );
        ParsedReceipt r = parser.parse(text);
        assertEquals(Long.valueOf(33075L), r.totalAmountMinor);
        assertEquals("INR", r.currency);
        assertTrue(r.amountConfidence > 0.8f);
    }

    @Test
    public void picks_total_over_subtotal_even_when_subtotal_is_larger_position() {
        String text = String.join("\n",
            "Subtotal 999.00",
            "Total    100.00"
        );
        ParsedReceipt r = parser.parse(text);
        assertEquals(Long.valueOf(10000L), r.totalAmountMinor);
    }

    @Test
    public void ignores_tax_discount_change_lines() {
        String text = String.join("\n",
            "GST 18%       180.00",
            "Discount       50.00",
            "Total         500.00",
            "Cash         1000.00",
            "Change        500.00"
        );
        ParsedReceipt r = parser.parse(text);
        assertEquals(Long.valueOf(50000L), r.totalAmountMinor);
    }

    @Test
    public void detects_usd_currency_with_dollar_sign() {
        String text = String.join("\n",
            "STARBUCKS",
            "Latte         $4.50",
            "Total         $4.50"
        );
        ParsedReceipt r = parser.parse(text);
        assertEquals("USD", r.currency);
        assertEquals(Long.valueOf(450L), r.totalAmountMinor);
    }

    @Test
    public void detects_eur_with_european_decimal_separator() {
        String text = String.join("\n",
            "BOULANGERIE PARIS",
            "Croissant       2,50",
            "Cafe            3,00",
            "Total           5,50 €"
        );
        ParsedReceipt r = parser.parse(text);
        assertEquals("EUR", r.currency);
        assertEquals(Long.valueOf(550L), r.totalAmountMinor);
    }

    @Test
    public void handles_indian_lakh_formatting() {
        String text = "Total 1,23,456.78";
        ParsedReceipt r = parser.parse(text);
        assertEquals(Long.valueOf(12345678L), r.totalAmountMinor);
    }

    @Test
    public void repairs_common_ocr_digit_confusions_O_for_zero() {
        // "1OO" should become "100"
        String text = "Total Rs. 1OO.OO";
        ParsedReceipt r = parser.parse(text);
        assertEquals(Long.valueOf(10000L), r.totalAmountMinor);
    }

    @Test
    public void no_amount_returns_zero_confidence() {
        String text = String.join("\n",
            "Some Coffee Shop",
            "Thank you for visiting"
        );
        ParsedReceipt r = parser.parse(text);
        assertNull(r.totalAmountMinor);
        assertEquals(0f, r.amountConfidence, 0.001f);
    }

    @Test
    public void prefers_total_keyword_line_over_arbitrary_money_in_text() {
        String text = String.join("\n",
            "Item        99.00",
            "Item        50.00",
            "Total       149.00"
        );
        ParsedReceipt r = parser.parse(text);
        assertEquals(Long.valueOf(14900L), r.totalAmountMinor);
    }

    // ---------------- MERCHANT EXTRACTION ----------------

    @Test
    public void extracts_merchant_from_first_meaningful_line() {
        String text = String.join("\n",
            "STARBUCKS COFFEE",
            "123 Main Street",
            "Tel: 555-1234",
            "Total $4.50"
        );
        ParsedReceipt r = parser.parse(text);
        assertNotNull(r.merchantName);
        assertTrue(r.merchantName.toLowerCase(Locale.ROOT).contains("starbucks"));
    }

    @Test
    public void skips_receipt_word_in_first_line() {
        String text = String.join("\n",
            "Tax Invoice",
            "DOMINOS PIZZA",
            "Total 500.00"
        );
        ParsedReceipt r = parser.parse(text);
        assertNotNull(r.merchantName);
        assertTrue(r.merchantName.toLowerCase(Locale.ROOT).contains("dominos"));
    }

    @Test
    public void skips_numeric_only_first_lines() {
        String text = String.join("\n",
            "123456789",
            "Cafe Coffee Day",
            "Total 200.00"
        );
        ParsedReceipt r = parser.parse(text);
        assertNotNull(r.merchantName);
        assertTrue(r.merchantName.toLowerCase(Locale.ROOT).contains("cafe coffee day"));
    }

    @Test
    public void titlecases_screaming_uppercase_merchant() {
        String text = String.join("\n",
            "BIG BAZAAR STORE",
            "Total 100.00"
        );
        ParsedReceipt r = parser.parse(text);
        assertEquals("Big Bazaar Store", r.merchantName);
    }

    @Test
    public void preserves_mixed_case_merchant() {
        String text = String.join("\n",
            "McDonald's",
            "Total $5.99"
        );
        ParsedReceipt r = parser.parse(text);
        assertEquals("McDonald's", r.merchantName);
    }

    // ---------------- DATE EXTRACTION ----------------

    @Test
    public void parses_slash_separated_date_ddmmyyyy() {
        String text = "Date: 23/01/2024\nTotal 100.00";
        ParsedReceipt r = parser.parse(text);
        assertNotNull(r.date);
        assertEquals("2024-01-23", utcDate(r.date));
    }

    @Test
    public void parses_iso_date() {
        String text = "Tx Date 2024-03-15\nTotal 100.00";
        ParsedReceipt r = parser.parse(text);
        assertNotNull(r.date);
        assertEquals("2024-03-15", utcDate(r.date));
    }

    @Test
    public void parses_written_month_date() {
        String text = "Date: 15 Mar 2024\nTotal 100.00";
        ParsedReceipt r = parser.parse(text);
        assertNotNull(r.date);
        assertEquals("2024-03-15", utcDate(r.date));
    }

    @Test
    public void parses_american_month_first() {
        String text = "Jan 23, 2024\nTotal $50";
        ParsedReceipt r = parser.parse(text);
        assertNotNull(r.date);
        assertEquals("2024-01-23", utcDate(r.date));
    }

    @Test
    public void rejects_far_future_dates() {
        String text = "Date 31/12/2099\nTotal 100";
        ParsedReceipt r = parser.parse(text);
        assertNull(r.date);
    }

    @Test
    public void no_date_returns_zero_confidence() {
        String text = "Just a merchant\nTotal 100";
        ParsedReceipt r = parser.parse(text);
        assertNull(r.date);
        assertEquals(0f, r.dateConfidence, 0.001f);
    }

    @Test
    public void prefers_top_of_receipt_date_when_multiple_present() {
        String text = String.join("\n",
            "Receipt date 15/03/2024",
            "Some other line",
            "Manufacture date 01/01/2020",
            "Total 100"
        );
        ParsedReceipt r = parser.parse(text);
        assertNotNull(r.date);
        assertEquals("2024-03-15", utcDate(r.date));
    }

    // ---------------- HELPER: parseMoney static tests ----------------

    @Test
    public void parseMoney_handles_plain_integer() {
        assertEquals(125.0, ReceiptParser.parseMoney("125"), 0.001);
    }

    @Test
    public void parseMoney_handles_us_format() {
        assertEquals(1234.50, ReceiptParser.parseMoney("1,234.50"), 0.001);
    }

    @Test
    public void parseMoney_handles_european_format() {
        assertEquals(1234.50, ReceiptParser.parseMoney("1.234,50"), 0.001);
    }

    @Test
    public void parseMoney_handles_indian_lakh_format() {
        assertEquals(123456.78, ReceiptParser.parseMoney("1,23,456.78"), 0.001);
    }

    @Test
    public void parseMoney_handles_no_decimal() {
        assertEquals(1234.0, ReceiptParser.parseMoney("1,234"), 0.001);
    }

    @Test
    public void parseMoney_returns_null_for_garbage() {
        assertNull(ReceiptParser.parseMoney(""));
        assertNull(ReceiptParser.parseMoney("abc"));
    }

    // ---------------- HELPER: full pipeline ----------------

    @Test
    public void full_realistic_starbucks_receipt() {
        String text = String.join("\n",
            "STARBUCKS COFFEE",
            "Shop No 7, Connaught Place",
            "New Delhi 110001",
            "Tel: 011-23456789",
            "GSTIN: 07AAACR1234A1Z5",
            "",
            "Order: 4521",
            "Cashier: Priya",
            "Date: 14/02/2024  Time: 10:32",
            "",
            "Cappuccino Tall      290.00",
            "Choco Muffin         180.00",
            "",
            "Subtotal             470.00",
            "CGST 2.5%             11.75",
            "SGST 2.5%             11.75",
            "Total                493.50",
            "",
            "Visa **** 1234",
            "Thank you, visit again!"
        );

        ParsedReceipt r = parser.parse(text);

        assertNotNull(r.merchantName);
        assertTrue(r.merchantName.toLowerCase(Locale.ROOT).contains("starbucks"));
        assertEquals(Long.valueOf(49350L), r.totalAmountMinor);
        assertEquals("INR", r.currency);
        assertNotNull(r.date);
        assertEquals("2024-02-14", utcDate(r.date));
        assertTrue("Overall confidence should be high", r.overallConfidence() > 0.7f);
    }

    @Test
    public void empty_text_returns_empty_result() {
        ParsedReceipt r = parser.parse("");
        assertNull(r.merchantName);
        assertNull(r.totalAmountMinor);
        assertNull(r.date);
    }

    @Test
    public void null_text_returns_empty_result() {
        ParsedReceipt r = parser.parse(null);
        assertNull(r.merchantName);
        assertNull(r.totalAmountMinor);
        assertNull(r.date);
    }

    // ---------------- TEST UTIL ----------------

    private static String utcDate(long epochMillis) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(new Date(epochMillis));
    }
}
