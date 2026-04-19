package br.com.zenon;

import br.com.zenon.fraud.Transaction;
import br.com.zenon.fraud.TransactionIngestor;

import java.io.IOException;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {
        String fileName = args.length > 0
                ? args[0]
                : "data/paysim_with_bad_data.csv";

        TransactionIngestor ingestor = new TransactionIngestor();
        List<Transaction> transactions = ingestor.ingest(fileName);

        System.out.println(transactions.size());

        for (Transaction transaction : transactions) {
            System.out.println(transaction);
        }
    }
}