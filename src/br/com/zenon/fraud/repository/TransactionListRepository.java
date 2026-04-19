package br.com.zenon.fraud.repository;

import br.com.zenon.fraud.Transaction;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class TransactionListRepository implements TransactionRepository {

    private final List<Transaction> transactions;

    public TransactionListRepository(List<Transaction> transactions) {
        this.transactions = Objects.requireNonNull(transactions);
    }

    @Override
    public Optional<Transaction> findByOriginName(String originName) {
        if (originName == null || originName.isBlank()) {
            return Optional.empty();
        }

        for (Transaction transaction : transactions) {
            if (transaction.origin().name().equals(originName)) {
                return Optional.of(transaction);
            }
        }

        return Optional.empty();
    }
}