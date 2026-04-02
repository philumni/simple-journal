package com.example.balanceportal.dao;

import com.example.balanceportal.db.ConnectionFactory;
import com.example.balanceportal.model.JournalEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JournalDao {
    public JournalEntry createJournal(long customerId, String title, String content) throws SQLException {
        String sql = """
                insert into journal_entries (customer_id, title, content)
                values (?, ?, ?)
                """;

        try (Connection connection = ConnectionFactory.openConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, customerId);
            statement.setString(2, title);
            statement.setString(3, content);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Journal insert did not return a generated id.");
                }

                long id = keys.getLong(1);
                return findByIdAndCustomerId(id, customerId)
                        .orElseThrow(() -> new SQLException("Created journal entry could not be reloaded."));
            }
        }
    }

    public List<JournalEntry> findPageByCustomerId(long customerId, int pageSize, int offset) throws SQLException {
        String sql = """
                select id, customer_id, title, content, created_at, updated_at
                from journal_entries
                where customer_id = ?
                order by created_at desc, id desc
                limit ? offset ?
                """;

        List<JournalEntry> journals = new ArrayList<>();

        try (Connection connection = ConnectionFactory.openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, customerId);
            statement.setInt(2, pageSize);
            statement.setInt(3, offset);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    journals.add(mapJournal(resultSet));
                }
            }
        }

        return journals;
    }

    public int countByCustomerId(long customerId) throws SQLException {
        String sql = """
                select count(*)
                from journal_entries
                where customer_id = ?
                """;

        try (Connection connection = ConnectionFactory.openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, customerId);

            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public Optional<JournalEntry> findByIdAndCustomerId(long journalId, long customerId) throws SQLException {
        String sql = """
                select id, customer_id, title, content, created_at, updated_at
                from journal_entries
                where id = ? and customer_id = ?
                """;

        try (Connection connection = ConnectionFactory.openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, journalId);
            statement.setLong(2, customerId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapJournal(resultSet)) : Optional.empty();
            }
        }
    }

    private JournalEntry mapJournal(ResultSet resultSet) throws SQLException {
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        Timestamp updatedAt = resultSet.getTimestamp("updated_at");

        return new JournalEntry(
                resultSet.getLong("id"),
                resultSet.getLong("customer_id"),
                resultSet.getString("title"),
                resultSet.getString("content"),
                createdAt == null ? LocalDateTime.now() : createdAt.toLocalDateTime(),
                updatedAt == null ? LocalDateTime.now() : updatedAt.toLocalDateTime()
        );
    }
}
