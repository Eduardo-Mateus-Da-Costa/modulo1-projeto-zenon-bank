package br.com.zenon.fraud;

public enum TransactionType {
    CASH_IN,
    CASH_OUT,
    DEBIT,
    PAYMENT,
    TRANSFER;

    public static TransactionType fromCsv(String value) {
        return TransactionType.valueOf(value.trim().toUpperCase());
    }
}
