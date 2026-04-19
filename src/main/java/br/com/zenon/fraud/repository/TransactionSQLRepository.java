package br.com.zenon.fraud.repository;

import br.com.zenon.fraud.Transaction;
import br.com.zenon.fraud.TransactionCustomer;
import br.com.zenon.fraud.TransactionType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class TransactionSQLRepository implements TransactionRepository, AutoCloseable {

    private static final String INSERT_SQL = """
            INSERT INTO TRANSACTIONS (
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
            FROM TRANSACTIONS
            WHERE origin_name = ?
            LIMIT 1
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
        Objects.requireNonNull(transactions);

        try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            connection.setAutoCommit(false);

            for (Transaction transaction : transactions) {
                bindTransaction(statement, transaction);
                statement.addBatch();
            }

            statement.executeBatch();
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
}