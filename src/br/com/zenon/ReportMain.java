package br.com.zenon;

import br.com.zenon.fraud.TransactionReport;

import java.io.IOException;

public class ReportMain {

    public static void main(String[] args) throws IOException {
        String fileName = args.length > 0
                ? args[0]
                : "data/PS_20174392719_1491204439457_log.csv";

        TransactionReport report = new TransactionReport();
        TransactionReport.ReportResult result = report.generate(fileName);

        System.out.println("Total de linhas: " + result.totalLines());
        System.out.println("Total de fraudes: " + result.totalFrauds());
        System.out.println("Valor total transacionado: " + result.totalAmount().toPlainString());
    }
}