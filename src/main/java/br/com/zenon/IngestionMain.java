package br.com.zenon;

import br.com.zenon.fraud.EfficientTransactionIngestor;
import br.com.zenon.fraud.IngestionStats;
import br.com.zenon.fraud.repository.TransactionSQLRepository;

import java.sql.Connection;
import java.sql.DriverManager;

public class IngestionMain {

    private static final String JDBC_URL =
            "jdbc:mysql://localhost:3306/zenon_bank" +
                    "?useSSL=false" +
                    "&allowPublicKeyRetrieval=true" +
                    "&serverTimezone=UTC" +
                    "&rewriteBatchedStatements=true";
    private static final String JDBC_USER = "zenon";
    private static final String JDBC_PASSWORD = "zenon";

    public static void main(String[] args) throws Exception {
        String fileName = args.length > 0
                ? args[0]
                : "data/PS_20174392719_1491204439457_log.csv";

        String mode = args.length > 1
                ? args[1].trim().toLowerCase()
                : "batch";

        int threads = args.length > 2
                ? Integer.parseInt(args[2])
                : Runtime.getRuntime().availableProcessors();

        boolean virtualThreads = args.length > 3
                && "virtual".equalsIgnoreCase(args[3]);

        clearTable();

        if ("single".equals(mode)) {
            runSingle(fileName, threads, virtualThreads);
        } else {
            runBatch(fileName, threads, virtualThreads);
        }
    }

    private static void runSingle(String fileName, int threads, boolean virtualThreads) throws Exception {
        IngestionStats stats = new IngestionStats();

        try (EfficientTransactionIngestor ingestor = createIngestor(threads, virtualThreads)) {
            long start = System.nanoTime();

            ingestor.readAsStream(fileName, 10_000, transaction -> {
                try (TransactionSQLRepository repository = openRepository()) {
                    repository.save(transaction);
                    stats.add(transaction);
                } catch (Exception exception) {
                    throw new RuntimeException(exception);
                }
            });

            long end = System.nanoTime();

            printResult("STREAM + SAVE ONE BY ONE", end - start, stats);
        }
    }

    private static void runBatch(String fileName, int threads, boolean virtualThreads) throws Exception {
        IngestionStats stats = new IngestionStats();

        try (EfficientTransactionIngestor ingestor = createIngestor(threads, virtualThreads)) {
            long start = System.nanoTime();

            ingestor.readBatch(fileName, 10_000, 0, batch -> {
                try (TransactionSQLRepository repository = openRepository()) {
                    repository.saveBatch(batch, 1_000);
                    stats.addAll(batch);
                } catch (Exception exception) {
                    throw new RuntimeException(exception);
                }
            });

            long end = System.nanoTime();

            printResult("STREAM + BATCH + THREAD POOL", end - start, stats);
        }
    }

    private static EfficientTransactionIngestor createIngestor(int threads, boolean virtualThreads) {
        if (virtualThreads) {
            return EfficientTransactionIngestor.withVirtualThreads(Math.max(2, threads * 2));
        }

        return new EfficientTransactionIngestor(threads);
    }

    private static void clearTable() throws Exception {
        try (TransactionSQLRepository repository = openRepository()) {
            repository.deleteAll();
        }
    }

    private static TransactionSQLRepository openRepository() throws Exception {
        Connection connection = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
        return new TransactionSQLRepository(connection);
    }

    private static void printResult(String title, long elapsedNanos, IngestionStats stats) throws Exception {
        try (TransactionSQLRepository repository = openRepository()) {
            TransactionSQLRepository.DatabaseMetrics metrics = repository.fetchMetrics();

            System.out.println(title);
            System.out.println("Tempo total: " + (elapsedNanos / 1_000_000) + " ms");
            System.out.println("Transações processadas em memória: " + stats.totalTransactions());
            System.out.println("Fraudes processadas em memória: " + stats.totalFrauds());
            System.out.println("Valor total processado em memória: " + stats.totalAmount().toPlainString());

            System.out.println("Transações no banco: " + metrics.totalTransactions());
            System.out.println("Fraudes no banco: " + metrics.totalFrauds());
            System.out.println("Valor total no banco: " + metrics.totalAmount().toPlainString());
        }
    }
}