package br.com.zenon;

import br.com.zenon.fraud.Transaction;
import br.com.zenon.fraud.TransactionIngestor;
import br.com.zenon.fraud.repository.TransactionSQLRepository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.Optional;

public class DBMain {

    public static void main(String[] args) throws Exception {
        String fileName = args.length > 0
                ? args[0]
                : "data/PS_20174392719_1491204439457_log.csv";

        String jdbcUrl = "jdbc:mysql://localhost:3306/zenon_bank?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        String user = "zenon";
        String password = "zenon";

        TransactionIngestor ingestor = new TransactionIngestor();
        List<Transaction> transactions = ingestor.ingest(fileName, 10_000);

        try (Connection connection = DriverManager.getConnection(jdbcUrl, user, password);
             TransactionSQLRepository repository = new TransactionSQLRepository(connection)) {

            long start = System.nanoTime();
            repository.saveBatch(transactions);
            long end = System.nanoTime();

            System.out.println("Total de transações lidas: " + transactions.size());
            System.out.println("Tempo de inserção: " + ((end - start) / 1_000_000) + " ms");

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