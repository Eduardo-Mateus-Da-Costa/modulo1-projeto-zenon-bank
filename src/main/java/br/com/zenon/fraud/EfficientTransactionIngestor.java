package br.com.zenon.fraud;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public class EfficientTransactionIngestor implements AutoCloseable {

    private final ExecutorService executor;
    private final int maxInFlightBatches;

    public EfficientTransactionIngestor(int threadCount) {
        this(Executors.newFixedThreadPool(threadCount), Math.max(2, threadCount * 2));
    }

    public EfficientTransactionIngestor(ExecutorService executor, int maxInFlightBatches) {
        this.executor = Objects.requireNonNull(executor);
        this.maxInFlightBatches = maxInFlightBatches;
    }

    public static EfficientTransactionIngestor withVirtualThreads(int maxInFlightBatches) {
        return new EfficientTransactionIngestor(
                Executors.newVirtualThreadPerTaskExecutor(),
                maxInFlightBatches
        );
    }

    public void readAsStream(String fileName, Consumer<Transaction> consumer) throws IOException {
        readAsStream(fileName, 10_000, consumer);
    }

    public void readAsStream(String fileName, int maxLines, Consumer<Transaction> consumer) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(Path.of(fileName))) {
            reader.readLine(); // header

            String line;
            int processedLines = 0;

            while ((line = reader.readLine()) != null && (maxLines <= 0 || processedLines < maxLines)) {
                if (line.isBlank()) {
                    processedLines++;
                    continue;
                }

                try {
                    consumer.accept(toTransaction(parseLine(line)));
                } catch (Exception exception) {
                    System.err.println("Erro: " + line + " | " + exception);
                }

                processedLines++;
            }
        }
    }

    public void readBatch(String fileName, Consumer<List<Transaction>> batchConsumer) throws IOException {
        readBatch(fileName, 10_000, 10_000, batchConsumer);
    }

    public void readBatch(String fileName,
                          int batchSize,
                          int maxLines,
                          Consumer<List<Transaction>> batchConsumer) throws IOException {
        Deque<Future<?>> inFlight = new ArrayDeque<>();
        List<Transaction> currentBatch = new ArrayList<>(batchSize);

        try (BufferedReader reader = Files.newBufferedReader(Path.of(fileName))) {
            reader.readLine(); // header

            String line;
            int processedLines = 0;

            while ((line = reader.readLine()) != null && (maxLines <= 0 || processedLines < maxLines)) {
                if (line.isBlank()) {
                    processedLines++;
                    continue;
                }

                try {
                    currentBatch.add(toTransaction(parseLine(line)));

                    if (currentBatch.size() == batchSize) {
                        submitBatch(List.copyOf(currentBatch), batchConsumer, inFlight);
                        currentBatch = new ArrayList<>(batchSize);
                        throttle(inFlight);
                    }
                } catch (Exception exception) {
                    System.err.println("Erro: " + line + " | " + exception);
                }

                processedLines++;
            }
        }

        if (!currentBatch.isEmpty()) {
            submitBatch(List.copyOf(currentBatch), batchConsumer, inFlight);
        }

        waitAll(inFlight);
    }

    private void submitBatch(List<Transaction> batch,
                             Consumer<List<Transaction>> batchConsumer,
                             Deque<Future<?>> inFlight) {
        Future<?> future = executor.submit(() -> batchConsumer.accept(batch));
        inFlight.addLast(future);
    }

    private void throttle(Deque<Future<?>> inFlight) {
        while (inFlight.size() >= maxInFlightBatches) {
            waitFuture(inFlight.removeFirst());
        }
    }

    private void waitAll(Deque<Future<?>> inFlight) {
        while (!inFlight.isEmpty()) {
            waitFuture(inFlight.removeFirst());
        }
    }

    private void waitFuture(Future<?> future) {
        try {
            future.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Thread interrompida durante processamento do batch", exception);
        } catch (ExecutionException exception) {
            throw new RuntimeException("Erro no processamento assíncrono do batch", exception.getCause());
        }
    }

    private Transaction toTransaction(List<String> columns) {
        if (columns.size() != 11) {
            throw new IllegalArgumentException(
                    "invalid csv line: expected 11 columns but got " + columns.size()
            );
        }

        return new Transaction(
                parseInt(columns, 0, "step"),
                TransactionType.fromCsv(requiredValue(columns, 1, "type")),
                parseBigDecimal(columns, 2, "amount"),
                new TransactionCustomer(
                        requiredValue(columns, 3, "nameOrig"),
                        parseBigDecimal(columns, 4, "oldbalanceOrg"),
                        parseBigDecimal(columns, 5, "newbalanceOrig")
                ),
                new TransactionCustomer(
                        requiredValue(columns, 6, "nameDest"),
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

    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(1, TimeUnit.MINUTES)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException exception) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}