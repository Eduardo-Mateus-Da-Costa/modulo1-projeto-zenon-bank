package br.com.zenon.fraud;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class TransactionReport {

    public ReportResult generate(String fileName) throws IOException {
        ReportAccumulator accumulator = new ReportAccumulator();

        try (Stream<String> lines = Files.lines(Path.of(fileName))) {
            lines.skip(1) // pula o cabeçalho
                    .filter(line -> !line.isBlank())
                    .forEach(accumulator::accept);
        }

        return accumulator.toResult();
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

    private final class ReportAccumulator {
        private long totalLines = 0;
        private long totalFrauds = 0;
        private BigDecimal totalAmount = BigDecimal.ZERO;

        private void accept(String line) {
            List<String> columns = parseLine(line);

            if (columns.size() != 11) {
                throw new IllegalArgumentException(
                        "invalid csv line: expected 11 columns but got " + columns.size()
                );
            }

            totalLines++;

            BigDecimal amount = new BigDecimal(columns.get(2).trim());
            totalAmount = totalAmount.add(amount);

            boolean isFraud = "1".equals(columns.get(9).trim());
            if (isFraud) {
                totalFrauds++;
            }
        }

        private ReportResult toResult() {
            return new ReportResult(totalLines, totalFrauds, totalAmount);
        }
    }

    public record ReportResult(
            long totalLines,
            long totalFrauds,
            BigDecimal totalAmount
    ) {
    }
}