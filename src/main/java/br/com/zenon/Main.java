package br.com.zenon;

import br.com.zenon.fraud.Transaction;
import br.com.zenon.fraud.TransactionIngestor;
import br.com.zenon.fraud.repository.TransactionListRepository;
import br.com.zenon.fraud.repository.TransactionMapRepository;
import br.com.zenon.fraud.repository.TransactionRepository;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class Main {

    public static void main(String[] args) throws IOException {
        String fileName = args.length > 0
                ? args[0]
                : "data/PS_20174392719_1491204439457_log.csv";

        TransactionIngestor ingestor = new TransactionIngestor();
        List<Transaction> transactions = ingestor.ingest(fileName, 100_000);

        TransactionRepository listRepository = new TransactionListRepository(transactions);
        TransactionRepository mapRepository = new TransactionMapRepository(transactions);

        printSearchResult(listRepository, "C12345");
        printSearchResult(listRepository, "C1231006815");

        String worstCaseCustomer = "C1868032458";

        long listStart = System.nanoTime();
        Optional<Transaction> listResult = listRepository.findByOriginName(worstCaseCustomer);
        long listEnd = System.nanoTime();

        long mapStart = System.nanoTime();
        Optional<Transaction> mapResult = mapRepository.findByOriginName(worstCaseCustomer);
        long mapEnd = System.nanoTime();

        System.out.println();
        System.out.println("Busca pior caso com List para " + worstCaseCustomer + ":");
        System.out.println(listResult.orElse(null));
        System.out.println("Tempo List: " + (listEnd - listStart) + " ns");

        System.out.println();
        System.out.println("Busca com Map para " + worstCaseCustomer + ":");
        System.out.println(mapResult.orElse(null));
        System.out.println("Tempo Map: " + (mapEnd - mapStart) + " ns");
    }

    private static void printSearchResult(TransactionRepository repository, String customerName) {
        Optional<Transaction> transaction = repository.findByOriginName(customerName);

        if (transaction.isPresent()) {
            System.out.println(transaction.get());
        } else {
            System.out.println("Transação não encontrada para o cliente " + customerName);
        }
    }
}