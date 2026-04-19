package br.com.zenon.fraud;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class TransactionIngestor {

    private static final int MAX_LINES = 1000;

    public List<Transaction> ingest(String fileName) throws IOException {
        List<Transaction> transactions = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(Path.of(fileName))) {
            String line = reader.readLine(); // cabeçalho

            int count = 0;
            while ((line = reader.readLine()) != null && count < MAX_LINES) {
                if (line.isBlank()) {
                    continue;
                }

                List<String> columns = parseLine(line);
                transactions.add(toTransaction(columns));
                count++;
            }
        }

        return transactions;
    }

    private Transaction toTransaction(List<String> columns) {
        if (columns.size() != 11) {
            throw new IllegalArgumentException(
                    "Linha inválida. Esperado 11 colunas, mas veio: " + columns.size()
            );
        }

        return new Transaction(
                Integer.parseInt(columns.get(0)),
                TransactionType.fromCsv(columns.get(1)),
                new BigDecimal(columns.get(2)),
                new TransactionCustomer(
                        columns.get(3),
                        new BigDecimal(columns.get(4)),
                        new BigDecimal(columns.get(5))
                ),
                new TransactionCustomer(
                        columns.get(6),
                        new BigDecimal(columns.get(7)),
                        new BigDecimal(columns.get(8))
                ),
                parseBooleanFlag(columns.get(9)),
                parseBooleanFlag(columns.get(10))
        );
    }

    private boolean parseBooleanFlag(String value) {
        return "1".equals(value.trim());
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