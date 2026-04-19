package br.com.zenon;

import br.com.zenon.fraud.TransactionReport;

import java.io.IOException;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.ResourceBundle;

public class ReportMain {

    public static void main(String[] args) throws IOException {
        String fileName = args.length > 0
                ? args[0]
                : "data/PS_20174392719_1491204439457_log.csv";

        Locale locale = resolveLocale(args);
        ResourceBundle bundle = ResourceBundle.getBundle("report", locale);
        NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(locale);

        TransactionReport report = new TransactionReport();
        TransactionReport.ReportResult result = report.generate(fileName);

        System.out.println(bundle.getString("report.totalLines") + ": " + result.totalLines());
        System.out.println(bundle.getString("report.totalFrauds") + ": " + result.totalFrauds());
        System.out.println(bundle.getString("report.totalAmount") + ": " + currencyFormatter.format(result.totalAmount()));
    }

    private static Locale resolveLocale(String[] args) {
        if (args.length < 2) {
            return Locale.of("pt", "BR");
        }

        String language = args[1].trim().toLowerCase();

        return switch (language) {
            case "en", "en-us", "en_us" -> Locale.US;
            default -> Locale.of("pt", "BR");
        };
    }
}