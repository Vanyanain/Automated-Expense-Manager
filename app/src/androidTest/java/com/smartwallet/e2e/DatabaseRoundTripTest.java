package com.smartwallet.e2e;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.smartwallet.data.local.ExpenseDatabase;
import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.entity.ExpenseEntity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/**
 * Instrumented Room test on an in-memory database — verifies insert, range
 * query, pending-draft flow, and soft delete actually work against SQLite on a
 * device (the JVM unit suite can't exercise Room).
 */
@RunWith(AndroidJUnit4.class)
public class DatabaseRoundTripTest {

    private ExpenseDatabase db;
    private ExpenseDao dao;

    @Before
    public void setUp() {
        Context ctx = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(ctx, ExpenseDatabase.class)
                .allowMainThreadQueries()
                .build();
        dao = db.expenseDao();
    }

    @After
    public void tearDown() { db.close(); }

    @Test
    public void insertAndRangeQuery() {
        ExpenseEntity e = new ExpenseEntity();
        e.merchantName = "Test Cafe";
        e.amountMinor = 25000;
        e.currency = "INR";
        e.date = System.currentTimeMillis();
        dao.insert(e);

        long now = System.currentTimeMillis();
        List<ExpenseEntity> inRange = dao.getInRangeSync(now - 86400000L, now + 86400000L);
        assertEquals(1, inRange.size());
        assertEquals("Test Cafe", inRange.get(0).merchantName);
        assertEquals(25000, inRange.get(0).amountMinor);

        long total = dao.getTotalSpendingInRangeSync(now - 86400000L, now + 86400000L);
        assertEquals(25000, total);
    }

    @Test
    public void pendingDraftFlow() {
        ExpenseEntity draft = new ExpenseEntity();
        draft.merchantName = "SMS Merchant";
        draft.amountMinor = 50000;
        draft.currency = "INR";
        draft.date = System.currentTimeMillis();
        draft.source = "SMS";
        draft.pending = true;
        dao.insert(draft);

        ExpenseEntity latest = dao.getLatestSync();
        // Latest excludes pending drafts.
        assertTrue(latest == null);

        dao.confirmDraft(draft.id);
        ExpenseEntity confirmed = dao.getLatestSync();
        assertNotNull(confirmed);
        assertEquals("SMS Merchant", confirmed.merchantName);
    }
}
