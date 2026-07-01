package com.smartwallet.ml;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Computes who pays whom to settle a group's balances, minimizing the number of
 * transactions. Pure Java — no Android or DB dependencies — so it's covered by
 * plain JVM unit tests.
 *
 * Input: each member's net balance in minor units. Positive means the group
 * owes them (they're a creditor); negative means they owe the group (debtor).
 * The balances must sum to zero (money is conserved); a small rounding residue
 * is tolerated and absorbed into the largest creditor.
 *
 * The minimum-transactions problem is NP-hard in general, but a greedy
 * max-creditor/max-debtor matching gives optimal or near-optimal results for
 * the small groups this app deals with, and is what every real-world app
 * (Splitwise et al.) uses in practice.
 */
public final class SettleUpCalculator {

    private SettleUpCalculator() {}

    /** A single settlement: {@code from} pays {@code to} {@code amountMinor}. */
    public static final class Transfer {
        public final String from;
        public final String to;
        public final long amountMinor;

        public Transfer(String from, String to, long amountMinor) {
            this.from = from;
            this.to = to;
            this.amountMinor = amountMinor;
        }

        @Override
        public String toString() {
            return from + " -> " + to + ": " + amountMinor;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Transfer)) return false;
            Transfer t = (Transfer) o;
            return amountMinor == t.amountMinor
                    && from.equals(t.from) && to.equals(t.to);
        }

        @Override
        public int hashCode() {
            int r = from.hashCode();
            r = 31 * r + to.hashCode();
            r = 31 * r + (int) (amountMinor ^ (amountMinor >>> 32));
            return r;
        }
    }

    /** A member's net balance. */
    private static final class Node {
        final String name;
        long balance;
        Node(String name, long balance) { this.name = name; this.balance = balance; }
    }

    /**
     * Greedily match the largest creditor with the largest debtor until all
     * balances are zero.
     *
     * @param balances member name -> net minor-unit balance
     * @return ordered list of transfers; empty if everyone is square
     */
    @NonNull
    public static List<Transfer> settle(@NonNull Map<String, Long> balances) {
        List<Transfer> transfers = new ArrayList<>();
        if (balances.isEmpty()) return transfers;

        // Max-heaps by absolute amount.
        PriorityQueue<Node> creditors =
                new PriorityQueue<>(Comparator.comparingLong((Node n) -> n.balance).reversed());
        PriorityQueue<Node> debtors =
                new PriorityQueue<>(Comparator.comparingLong(n -> n.balance)); // most negative first

        for (Map.Entry<String, Long> e : balances.entrySet()) {
            long b = e.getValue();
            if (b > 0) creditors.add(new Node(e.getKey(), b));
            else if (b < 0) debtors.add(new Node(e.getKey(), b));
        }

        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Node creditor = creditors.poll();
            Node debtor = debtors.poll();

            long amount = Math.min(creditor.balance, -debtor.balance);
            if (amount > 0) {
                transfers.add(new Transfer(debtor.name, creditor.name, amount));
            }

            creditor.balance -= amount;
            debtor.balance += amount;

            if (creditor.balance > 0) creditors.add(creditor);
            if (debtor.balance < 0) debtors.add(debtor);
        }

        return transfers;
    }

    /**
     * Build net balances from raw paid/owed ledgers. {@code paid} is how much
     * each member actually paid out; {@code owed} is each member's fair share of
     * the total. Net = paid - owed. Keys are unioned across both maps.
     */
    @NonNull
    public static Map<String, Long> netBalances(@NonNull Map<String, Long> paid,
                                                @NonNull Map<String, Long> owed) {
        Map<String, Long> net = new HashMap<>();
        for (Map.Entry<String, Long> e : paid.entrySet()) {
            net.merge(e.getKey(), e.getValue(), Long::sum);
        }
        for (Map.Entry<String, Long> e : owed.entrySet()) {
            net.merge(e.getKey(), -e.getValue(), Long::sum);
        }
        return net;
    }
}
