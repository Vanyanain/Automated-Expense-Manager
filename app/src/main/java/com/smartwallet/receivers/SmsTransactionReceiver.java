package com.smartwallet.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Telephony;
import android.telephony.SmsMessage;

import com.smartwallet.data.local.FeaturePrefs;
import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.ml.SmsParser;
import com.smartwallet.util.AppExecutors;
import com.smartwallet.util.MoneyUtil;
import com.smartwallet.util.NotificationHelper;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Listens for incoming SMS and, when the user has opted in, parses bank/UPI
 * transaction messages into PENDING draft expenses for confirmation. Never
 * auto-confirms. Disabled in the manifest by default; enabled at runtime from
 * Settings via PackageManager.setComponentEnabledSetting.
 */
@AndroidEntryPoint
public class SmsTransactionReceiver extends BroadcastReceiver {

    @Inject ExpenseDao expenseDao;
    @Inject FeaturePrefs featurePrefs;
    @Inject AppExecutors executors;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) {
            return;
        }
        if (featurePrefs == null || !featurePrefs.isSmsImportEnabled()) return;

        String body = extractBody(intent);
        if (body == null || body.isEmpty()) return;

        SmsParser.Result result = SmsParser.parse(body);
        if (result == null) return;

        // Only auto-draft debits; credits are noisier and often not expenses.
        if (result.direction != SmsParser.Direction.DEBIT) return;

        final String merchant = result.merchant != null ? result.merchant : "Unknown";
        final long amountMinor = result.amountMinor;
        final String currency = result.currency;

        executors.disk().execute(() -> {
            ExpenseEntity e = new ExpenseEntity();
            e.merchantName = merchant;
            e.amountMinor = amountMinor;
            e.currency = currency;
            e.date = System.currentTimeMillis();
            e.source = "SMS";
            e.pending = true;
            expenseDao.insert(e);

            NotificationHelper.notify(context, NotificationHelper.CH_SMS_DRAFTS,
                    (int) (System.currentTimeMillis() & 0xFFFFFF),
                    "Review imported expense",
                    MoneyUtil.format(amountMinor, currency) + " at " + merchant);
        });
    }

    private String extractBody(Intent intent) {
        StringBuilder sb = new StringBuilder();
        SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (messages != null) {
            for (SmsMessage m : messages) {
                if (m != null && m.getMessageBody() != null) sb.append(m.getMessageBody());
            }
            return sb.toString();
        }
        // Fallback for older payloads.
        Bundle bundle = intent.getExtras();
        if (bundle == null) return null;
        Object[] pdus = (Object[]) bundle.get("pdus");
        if (pdus == null) return null;
        for (Object pdu : pdus) {
            SmsMessage m = SmsMessage.createFromPdu((byte[]) pdu);
            if (m != null && m.getMessageBody() != null) sb.append(m.getMessageBody());
        }
        return sb.toString();
    }
}
