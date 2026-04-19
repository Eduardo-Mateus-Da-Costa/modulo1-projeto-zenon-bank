package br.com.zenon.fraud;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TransactionIngestor {

    private static final int DEFAULT_MAX_LINES = 100_000;

    public List<Transaction> ingest(String fileName) throws IOException {
        return ingest(fileName, DEFAULT_MAX_LINES);
    }

    public List<Transaction> ingest(String fileName, int maxLines) throws IOException {
        List<Transaction> transactions = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(Path.of(fileName))) {
            reader.readLine(); // cabeçalho

            String line;
            int processedLines = 0;

            while ((line = reader.readLine()) != null && processedLines < maxLines) {
                if (line.isBlank()) {
                    processedLines++;
                    continue;
                }

                try {
                    List<String> columns = parseLine(line);
                    Transaction transaction = toTransaction(columns);
                    transactions.add(transaction);
                } catch (Exception exception) {
                    System.err.println("Erro: " + line + " | " + exception);
                }

                processedLines++;
            }
        }

        return transactions;
    }

    private Transaction toTransaction(List<String> columns) {
        if (columns.size() != 11) {
            throw new IllegalArgumentException(
                    "invalid csv line: expected 11 columns but got " + columns.size()
            );
        }

        return new Transaction(
                parseInt(columns, 0, "step"),
                TransactionType.fromCsv(requiredValue(columns, 1)),
                parseBigDecimal(columns, 2, "amount"),
                new TransactionCustomer(
                        requiredValue(columns, 3),
                        parseBigDecimal(columns, 4, "oldbalanceOrg"),
                        parseBigDecimal(columns, 5, "newbalanceOrig")
                ),
                new TransactionCustomer(
                        requiredValue(columns, 6),
                        parseBigDecimal(columns, 7, "oldbalanceDest"),
                        parseBigDecimal(columns, 8, "newbalanceDest")
                ),
                parseBooleanFlag(columns, 9, "isFraud"),
                parseBooleanFlag(columns, 10, "isFlaggedFraud")
        );
    }

    private int parseInt(List<String> columns, int index, String fieldName) {
        return Integer.parseInt(requiredValue(columns, index, fieldName));
    }

    private BigDecimal parseBigDecimal(List<String> columns, int index, String fieldName) {
        return new BigDecimal(requiredValue(columns, index, fieldName));
    }

    private boolean parseBooleanFlag(List<String> columns, int index, String fieldName) {
        String value = requiredValue(columns, index, fieldName);

        return switch (value) {
            case "0" -> false;
            case "1" -> true;
            default -> throw new IllegalArgumentException(fieldName + " should be 0 or 1: " + value);
        };
    }

    private String requiredValue(List<String> columns, int index, String fieldName) {
        return Optional.ofNullable(columns.get(index))
                .map(String::trim)
                .orElseThrow(() -> new IllegalArgumentException(fieldName + " should not be null"));
    }

    private String requiredValue(List<String> columns, int index) {
        return requiredValue(columns, index, "field");
    }

    private List<String> parseLine(String line) {
        List<String> columns = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (int i = 0; i < line.length(); i++) {
            char character = line.charAt(i);

            if (character == ',') {
                columns.add(current.toString());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }

        columns.add(current.toString());
        return columns;
    }
}