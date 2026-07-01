package com.smartwallet.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.smartwallet.data.local.dao.SplitDao;
import com.smartwallet.data.local.entity.SplitGroupEntity;
import com.smartwallet.data.local.entity.SplitShareEntity;
import com.smartwallet.data.model.MemberBalance;
import com.smartwallet.ml.SettleUpCalculator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Bill-splitting data access plus the settle-up computation.
 *
 * Share convention: {@link SplitShareEntity#amountMinor} is SIGNED per member —
 * positive means the member is owed money (they fronted more than their share),
 * negative means they owe. A member's net group balance is therefore the sum of
 * their signed, unsettled shares. The {@link SplitEditor} produces shares in
 * this form when an expense is split.
 */
@Singleton
public class SplitRepository {

    private final SplitDao dao;

    @Inject
    public SplitRepository(SplitDao dao) {
        this.dao = dao;
    }

    // ----- groups -----

    public LiveData<List<SplitGroupEntity>> getActiveGroups() {
        return dao.getActiveGroups();
    }

    public long createGroup(SplitGroupEntity group) {
        return dao.insertGroup(group);
    }

    public void updateGroup(SplitGroupEntity group) {
        dao.updateGroup(group);
    }

    public SplitGroupEntity getGroupSync(String id) {
        return dao.getGroupByIdSync(id);
    }

    // ----- shares -----

    public LiveData<List<SplitShareEntity>> getSharesForGroup(String groupId) {
        return dao.getSharesForGroup(groupId);
    }

    public LiveData<List<MemberBalance>> getMemberBalances(String groupId) {
        return dao.getMemberBalances(groupId);
    }

    public void addShares(List<SplitShareEntity> shares) {
        dao.insertAllShares(shares);
    }

    public void setSettled(long shareId, boolean settled) {
        dao.setSettled(shareId, settled);
    }

    // ----- settle up -----

    /**
     * Compute the minimal set of transfers to settle a group, using the current
     * unsettled shares. Call off the main thread.
     */
    @WorkerThread
    @NonNull
    public List<SettleUpCalculator.Transfer> computeSettlement(String groupId) {
        List<SplitShareEntity> shares = dao.getSharesForGroupSync(groupId);
        Map<String, Long> balances = new HashMap<>();
        for (SplitShareEntity s : shares) {
            if (s.settled) continue;
            balances.merge(s.memberName, s.amountMinor, Long::sum);
        }
        return SettleUpCalculator.settle(balances);
    }

    /**
     * Build a shareable plain-text settle-up summary for WhatsApp/SMS/email.
     */
    @WorkerThread
    @NonNull
    public String buildShareSummary(String groupId, String currencySymbol) {
        SplitGroupEntity group = dao.getGroupByIdSync(groupId);
        List<SettleUpCalculator.Transfer> transfers = computeSettlement(groupId);
        StringBuilder sb = new StringBuilder();
        sb.append(group != null ? group.name : "Group").append(" — settle up\n\n");
        if (transfers.isEmpty()) {
            sb.append("All settled up! Nobody owes anything.");
        } else {
            for (SettleUpCalculator.Transfer t : transfers) {
                sb.append(t.from).append(" pays ").append(t.to).append(" ")
                  .append(currencySymbol)
                  .append(String.format(java.util.Locale.US, "%.2f", t.amountMinor / 100.0))
                  .append("\n");
            }
        }
        sb.append("\nvia Smart Wallet");
        return sb.toString();
    }
}
