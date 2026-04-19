package br.com.zenon.fraud;

import java.util.Optional;

public enum TransactionType {
    CASH_IN,
    CASH_OUT,
    DEBIT,
    PAYMENT,
    TRANSFER;

    public static TransactionType fromCsv(String value) {
        String normalized = Optional.ofNullable(value)
                .map(String::trim)
                .orElseThrow(() -> new IllegalArgumentException("type should not be null"));

        return TransactionType.valueOf(normalized.toUpperCase());
    }
}