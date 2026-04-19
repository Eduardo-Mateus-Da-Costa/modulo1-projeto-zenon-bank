package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.util.Objects;

public record Transaction(
        int step,
        TransactionType type,
        BigDecimal amount,
        Customer originCustomer,
        Customer destinationCustomer,
        boolean fraud,
        boolean flaggedFraud
) {
    public Transaction {
        if (step < 0) {
            throw new IllegalArgumentException("step não pode ser negativo");
        }

        Objects.requireNonNull(type, "type não pode ser nulo");
        Objects.requireNonNull(amount, "amount não pode ser nulo");
        Objects.requireNonNull(originCustomer, "originCustomer não pode ser nulo");
        Objects.requireNonNull(destinationCustomer, "destinationCustomer não pode ser nulo");
    }

    public String toOutputString() {
        return "step: " + step + System.lineSeparator() +
                System.lineSeparator() +
                "type: " + type + System.lineSeparator() +
                System.lineSeparator() +
                "amount: " + amount + System.lineSeparator() +
                System.lineSeparator() +
                "nameOrig: " + originCustomer.name() + System.lineSeparator() +
                System.lineSeparator() +
                "oldbalanceOrg: " + originCustomer.oldBalance() + System.lineSeparator() +
                System.lineSeparator() +
                "newbalanceOrig: " + originCustomer.newBalance() + System.lineSeparator() +
                System.lineSeparator() +
                "nameDest: " + destinationCustomer.name() + System.lineSeparator() +
                System.lineSeparator() +
                "oldbalanceDest: " + destinationCustomer.oldBalance() + System.lineSeparator() +
                System.lineSeparator() +
                "newbalanceDest: " + destinationCustomer.newBalance() + System.lineSeparator() +
                System.lineSeparator() +
                "isFraud: " + (fraud ? 1 : 0) + System.lineSeparator() +
                System.lineSeparator() +
                "isFlaggedFraud: " + (flaggedFraud ? 1 : 0);
    }
}