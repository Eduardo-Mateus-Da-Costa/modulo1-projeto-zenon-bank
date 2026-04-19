package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.util.Objects;

public record TransactionCustomer(
        String name,
        BigDecimal oldBalance,
        BigDecimal newBalance
) {
    public TransactionCustomer {
        Objects.requireNonNull(name, "name should not be null");
        Objects.requireNonNull(oldBalance, "oldBalance should not be null");
        Objects.requireNonNull(newBalance, "newBalance should not be null");

        if (name.isBlank()) {
            throw new IllegalArgumentException("name should not be empty");
        }

        validateNonNegative("oldBalance", oldBalance);
        validateNonNegative("newBalance", newBalance);
    }

    private static void validateNonNegative(String fieldName, BigDecimal value) {
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(fieldName + " should be positive: " + value);
        }
    }
}