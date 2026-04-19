package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.util.Objects;

public record TransactionCustomer(
        String name,
        BigDecimal oldBalance,
        BigDecimal newBalance
) {
    public TransactionCustomer {
        Objects.requireNonNull(name, "name não pode ser nulo");
        Objects.requireNonNull(oldBalance, "oldBalance não pode ser nulo");
        Objects.requireNonNull(newBalance, "newBalance não pode ser nulo");
    }
}