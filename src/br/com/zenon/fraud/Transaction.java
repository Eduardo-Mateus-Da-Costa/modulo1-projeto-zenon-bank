package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.util.Objects;

public record Transaction(
        int step,
        TransactionType type,
        BigDecimal amount,
        TransactionCustomer origin,
        TransactionCustomer recipient,
        boolean isFraud,
        boolean isFlaggedFraud
) {
    public Transaction {
        if (step < 0) {
            throw new IllegalArgumentException("step não pode ser negativo");
        }

        Objects.requireNonNull(type, "type não pode ser nulo");
        Objects.requireNonNull(amount, "amount não pode ser nulo");
        Objects.requireNonNull(origin, "origin não pode ser nulo");
        Objects.requireNonNull(recipient, "recipient não pode ser nulo");
    }
}