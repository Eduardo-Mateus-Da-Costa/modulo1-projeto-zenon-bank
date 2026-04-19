package br.com.zenon;

import br.com.zenon.fraud.FraudAnalyzer;
import br.com.zenon.fraud.Transaction;
import br.com.zenon.fraud.TransactionIngestor;
import br.com.zenon.fraud.TransactionType;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws IOException {
        String fileName = args.length > 0
                ? args[0]
                : "data/PS_20174392719_1491204439457_log.csv";

        TransactionIngestor ingestor = new TransactionIngestor();
        List<Transaction> transactions = ingestor.ingest(fileName, 50_000);

        FraudAnalyzer analyzer = new FraudAnalyzer(transactions);

        System.out.println("1. Total de Fraudes: " + analyzer.countFrauds());

        System.out.println("2. Top 3 Fraudes de Maior Valor:");
        for (BigDecimal amount : analyzer.top3FraudAmounts()) {
            System.out.println(amount.toPlainString());
        }

        System.out.println("3. Clientes Suspeitos:");
        for (String clientName : analyzer.top5SuspiciousClients()) {
            System.out.println(clientName);
        }

        System.out.println("4. Prejuízo Total: " + analyzer.totalFraudLoss().toPlainString());

        System.out.println("5. Fraudes por Tipo:");
        Map<TransactionType, Long> fraudsByType = analyzer.fraudCountByType();
        for (Map.Entry<TransactionType, Long> entry : fraudsByType.entrySet()) {
            System.out.println(" - " + entry.getKey() + ": " + entry.getValue());
        }
    }
}