package com.smartwallet.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.smartwallet.ml.SmsParser.Direction;
import com.smartwallet.ml.SmsParser.Result;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class SmsParserTest {

    @Test public void hdfcDebitWithMerchantAndAccount() {
        Result r = SmsParser.parse(
                "Rs.1,234.56 debited from A/c XX1234 at AMAZON on 12-05-24. Avl Bal Rs.5000");
        assertNotNull(r);
        assertEquals(123456, r.amountMinor);
        assertEquals(Direction.DEBIT, r.direction);
        assertEquals("XX1234", r.account);
        assertNotNull(r.merchant);
        assertTrue(r.merchant.toUpperCase().contains("AMAZON"));
    }

    @Test public void cardSpend() {
        Result r = SmsParser.parse("INR 500 spent on Card ending 4321 at STARBUCKS COFFEE.");
        assertNotNull(r);
        assertEquals(50000, r.amountMinor);
        assertEquals(Direction.DEBIT, r.direction);
        assertTrue(r.merchant.toUpperCase().contains("STARBUCKS"));
    }

    @Test public void sbiUpiDebit() {
        Result r = SmsParser.parse(
                "Your a/c no. XXXXX5678 is debited for Rs 2500.00 on 01-06 and credited to merchant@oksbi");
        assertNotNull(r);
        assertEquals(250000, r.amountMinor);
        assertEquals(Direction.DEBIT, r.direction);
    }

    @Test public void upiPaidWithRef() {
        Result r = SmsParser.parse("Rs250 paid to CHAAYOS via UPI Ref 405912345678");
        assertNotNull(r);
        assertEquals(25000, r.amountMinor);
        assertTrue(r.merchant.toUpperCase().contains("CHAAYOS"));
    }

    @Test public void phonePeSwiggy() {
        Result r = SmsParser.parse("Paid Rs.99 to Swiggy using PhonePe UPI. Txn ID 1234");
        assertNotNull(r);
        assertEquals(9900, r.amountMinor);
        assertTrue(r.merchant.toUpperCase().contains("SWIGGY"));
    }

    @Test public void salaryCredit() {
        Result r = SmsParser.parse(
                "Rs.45,000.00 credited to A/c XX9988 by salary on 31-05. Avl Bal Rs.50000");
        assertNotNull(r);
        assertEquals(Direction.CREDIT, r.direction);
        assertEquals(4500000, r.amountMinor);
    }

    @Test public void gpayReceived() {
        Result r = SmsParser.parse("INR 1200 received from JOHN DOE via Google Pay");
        assertNotNull(r);
        assertEquals(Direction.CREDIT, r.direction);
        assertEquals(120000, r.amountMinor);
    }

    @Test public void ignoresOtp() {
        assertNull(SmsParser.parse("123456 is your OTP for txn of Rs.5000. Do not share."));
    }

    @Test public void ignoresBalanceAlert() {
        assertNull(SmsParser.parse("Your available balance is Rs.10,000 as on 01-06"));
    }

    @Test public void ignoresPromo() {
        assertNull(SmsParser.parse(
                "Congratulations! Get cashback up to Rs.500 on your next purchase"));
    }

    @Test public void ignoresNonTransaction() {
        assertNull(SmsParser.parse("Hi, are we still meeting at 5?"));
    }

    @Test public void ignoresCollectRequest() {
        assertNull(SmsParser.parse("Rs.500 requested by merchant@paytm. Approve in app."));
    }

    @Test public void lakhFormat() {
        assertEquals(10000000, SmsParser.parse("Rs 1,00,000 debited at LIC").amountMinor);
    }

    @Test public void decimalPaise() {
        assertEquals(7550, SmsParser.parse("debited INR 75.50 at CAFE").amountMinor);
    }

    @Test public void rupeeSymbol() {
        assertEquals(35000, SmsParser.parse("\u20b9350 spent at METRO").amountMinor);
    }

    @Test public void batchDropsNonTransactions() {
        List<String> batch = Arrays.asList(
                "Rs.100 debited at A",
                "123456 is your OTP",
                "INR 200 credited from B");
        assertEquals(2, SmsParser.parseAll(batch).size());
    }

    @Test public void nullAndEmpty() {
        assertNull(SmsParser.parse(null));
        assertNull(SmsParser.parse(""));
    }
}
