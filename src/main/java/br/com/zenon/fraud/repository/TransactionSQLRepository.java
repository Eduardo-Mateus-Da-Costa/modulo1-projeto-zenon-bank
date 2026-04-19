package br.com.zenon.fraud.repository;

import br.com.zenon.fraud.Transaction;
import br.com.zenon.fraud.TransactionCustomer;
import br.com.zenon.fraud.TransactionType;

import java.math.BigDecimal;
import java.sql.*;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class TransactionSQLRepository implements TransactionRepository, AutoCloseable {

    private static final String INSERT_SQL = """
            INSERT INTO transactions (
                step,
                type,
                amount,
                origin_name,
                origin_old_balance,
                origin_new_balance,
                recipient_name,
                recipient_old_balance,
                recipient_new_balance,
                is_fraud,
                is_flagged_fraud
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String FIND_BY_ORIGIN_SQL = """
            SELECT
                step,
                type,
                amount,
                origin_name,
                origin_old_balance,
                origin_new_balance,
                recipient_name,
                recipient_old_balance,
                recipient_new_balance,
                is_fraud,
                is_flagged_fraud
            FROM transactions
            WHERE origin_name = ?
            LIMIT 1
            """;

    private static final String METRICS_SQL = """
            SELECT
                COUNT(*) AS total_transactions,
                COALESCE(SUM(is_fraud), 0) AS total_frauds,
                COALESCE(SUM(amount), 0) AS total_amount
            FROM transactions
            """;

    private final Connection connection;

    public TransactionSQLRepository(Connection connection) {
        this.connection = Objects.requireNonNull(connection);
    }

    @Override
    public Optional<Transaction> findByOriginName(String originName) {
        if (originName == null || originName.isBlank()) {
            return Optional.empty();
        }

        try (PreparedStatement statement = connection.prepareStatement(FIND_BY_ORIGIN_SQL)) {
            statement.setString(1, originName);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }

                return Optional.of(mapRow(resultSet));
            }
        } catch (SQLException exception) {
            throw new RuntimeException("Erro ao buscar transação por origin_name", exception);
        }
    }

    @Override
    public void save(Transaction transaction) {
        Objects.requireNonNull(transaction);

        try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            bindTransaction(statement, transaction);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new RuntimeException("Erro ao salvar transação", exception);
        }
    }

    public void saveBatch(List<Transaction> transactions) {
        saveBatch(transactions, 1_000);
    }

    public void saveBatch(List<Transaction> transactions, int jdbcBatchSize) {
        Objects.requireNonNull(transactions);

        boolean previousAutoCommit;
        try {
            previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
        } catch (SQLException exception) {
            throw new RuntimeException("Erro ao preparar transação do batch", exception);
        }

        try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            int count = 0;

            for (Transaction transaction : transactions) {
                bindTransaction(statement, transaction);
                statement.addBatch();
                count++;

                if (count % jdbcBatchSize == 0) {
                    statement.executeBatch();
                    statement.clearBatch();
                }
            }

            if (count % jdbcBatchSize != 0) {
                statement.executeBatch();
                statement.clearBatch();
            }

            connection.commit();
        } catch (SQLException exception) {
            try {
                connection.rollback();
            } catch (SQLException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw new RuntimeException("Erro ao salvar lote de transações", exception);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException exception) {
                throw new RuntimeException("Erro ao restaurar autoCommit", exception);
            }
        }
    }

    public void deleteAll() {
        try (Statement statement = connection.createStatement()) {
            try {
                statement.executeUpdate("TRUNCATE TABLE transactions");
            } catch (SQLException truncateException) {
                statement.executeUpdate("DELETE FROM transactions");
            }
        } catch (SQLException exception) {
            throw new RuntimeException("Erro ao limpar tabela transactions", exception);
        }
    }

    public DatabaseMetrics fetchMetrics() {
        try (PreparedStatement statement = connection.prepareStatement(METRICS_SQL);
             ResultSet resultSet = statement.executeQuery()) {

            resultSet.next();

            return new DatabaseMetrics(
                    resultSet.getLong("total_transactions"),
                    resultSet.getLong("total_frauds"),
                    resultSet.getBigDecimal("total_amount")
            );
        } catch (SQLException exception) {
            throw new RuntimeException("Erro ao consultar métricas do banco", exception);
        }
    }

    private void bindTransaction(PreparedStatement statement, Transaction transaction) throws SQLException {
        statement.setInt(1, transaction.step());
        statement.setString(2, transaction.type().name());
        statement.setBigDecimal(3, transaction.amount());

        statement.setString(4, transaction.origin().name());
        statement.setBigDecimal(5, transaction.origin().oldBalance());
        statement.setBigDecimal(6, transaction.origin().newBalance());

        statement.setString(7, transaction.recipient().name());
        statement.setBigDecimal(8, transaction.recipient().oldBalance());
        statement.setBigDecimal(9, transaction.recipient().newBalance());

        statement.setBoolean(10, transaction.isFraud());
        statement.setBoolean(11, transaction.isFlaggedFraud());
    }

    private Transaction mapRow(ResultSet resultSet) throws SQLException {
        return new Transaction(
                resultSet.getInt("step"),
                TransactionType.valueOf(resultSet.getString("type")),
                resultSet.getBigDecimal("amount"),
                new TransactionCustomer(
                        resultSet.getString("origin_name"),
                        resultSet.getBigDecimal("origin_old_balance"),
                        resultSet.getBigDecimal("origin_new_balance")
                ),
                new TransactionCustomer(
                        resultSet.getString("recipient_name"),
                        resultSet.getBigDecimal("recipient_old_balance"),
                        resultSet.getBigDecimal("recipient_new_balance")
                ),
                resultSet.getBoolean("is_fraud"),
                resultSet.getBoolean("is_flagged_fraud")
        );
    }

    @Override
    public void close() throws Exception {
        connection.close();
    }

    public record DatabaseMetrics(
            long totalTransactions,
            long totalFrauds,
            BigDecimal totalAmount
    ) {
    }
}