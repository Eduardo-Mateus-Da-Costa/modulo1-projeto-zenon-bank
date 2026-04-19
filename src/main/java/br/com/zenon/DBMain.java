package br.com.zenon;

import br.com.zenon.fraud.Transaction;
import br.com.zenon.fraud.TransactionIngestor;
import br.com.zenon.fraud.repository.TransactionSQLRepository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.Optional;

public class DBMain {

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

        TransactionIngestor ingestor = new TransactionIngestor();
        List<Transaction> transactions = ingestor.ingest(fileName, 10_000);

        benchmarkOneByOne(transactions);
        benchmarkBatch(transactions);
    }

    private static void benchmarkOneByOne(List<Transaction> transactions) throws Exception {
        try (Connection connection = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
             TransactionSQLRepository repository = new TransactionSQLRepository(connection)) {

            repository.deleteAll();

            long start = System.nanoTime();
            for (Transaction transaction : transactions) {
                repository.save(transaction);
            }
            long end = System.nanoTime();

            System.out.println("Inserção individual (10k): " + ((end - start) / 1_000_000) + " ms");
            printSearchResult(repository, "C1231006815");
            printSearchResult(repository, "C12345");
        }
    }

    private static void benchmarkBatch(List<Transaction> transactions) throws Exception {
        try (Connection connection = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
             TransactionSQLRepository repository = new TransactionSQLRepository(connection)) {

            repository.deleteAll();

            long start = System.nanoTime();
            repository.saveBatch(transactions, 1_000);
            long end = System.nanoTime();

            System.out.println("Inserção batch (10k): " + ((end - start) / 1_000_000) + " ms");
            printSearchResult(repository, "C1231006815");
            printSearchResult(repository, "C12345");
        }
    }

    private static void printSearchResult(TransactionSQLRepository repository, String originName) {
        Optional<Transaction> transaction = repository.findByOriginName(originName);

        if (transaction.isPresent()) {
            System.out.println(transaction.get());
        } else {
            System.out.println("Transação não encontrada para o cliente " + originName);
        }
    }
}