package br.com.zenon.fraud.repository;

import br.com.zenon.fraud.Transaction;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class TransactionMapRepository implements TransactionRepository {

    private final Map<String, Transaction> transactionByOriginName;

    public TransactionMapRepository(List<Transaction> transactions) {
        Objects.requireNonNull(transactions);
        this.transactionByOriginName = new HashMap<>();

        for (Transaction transaction : transactions) {
            save(transaction);
        }
    }

    @Override
    public Optional<Transaction> findByOriginName(String originName) {
        if (originName == null || originName.isBlank()) {
            return Optional.empty();
        }

        return Optional.ofNullable(transactionByOriginName.get(originName));
    }

    @Override
    public void save(Transaction transaction) {
        Objects.requireNonNull(transaction);
        transactionByOriginName.put(transaction.origin().name(), transaction);
    }
}