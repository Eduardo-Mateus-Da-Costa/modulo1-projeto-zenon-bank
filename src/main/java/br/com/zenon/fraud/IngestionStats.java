package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.LongAdder;

public class IngestionStats {

    private final LongAdder totalTransactions = new LongAdder();
    private final LongAdder totalFrauds = new LongAdder();
    private final LongAdder totalAmountInCents = new LongAdder();

    public void add(Transaction transaction) {
        totalTransactions.increment();

        if (transaction.isFraud()) {
            totalFrauds.increment();
        }

        totalAmountInCents.add(
                transaction.amount()
                        .movePointRight(2)
                        .longValueExact()
        );
    }

    public void addAll(List<Transaction> transactions) {
        for (Transaction transaction : transactions) {
            add(transaction);
        }
    }

    public long totalTransactions() {
        return totalTransactions.sum();
    }

    public long totalFrauds() {
        return totalFrauds.sum();
    }

    public BigDecimal totalAmount() {
        return BigDecimal.valueOf(totalAmountInCents.sum(), 2);
    }
}