package social_network.repo;

import social_network.domain.Entity;
import social_network.domain.Friendship;
import social_network.domain.Message;
import social_network.domain.validators.Validator;
import social_network.exceptions.ApplicationFailureException;
import social_network.exceptions.RepoException;
import social_network.repo.util.Page;
import social_network.repo.util.Pageable;
import social_network.repo.util.Sort;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class MessageDbRepository implements Repository<Long, Message> {
    private Validator<Message> validator;
    private final Connection connection;
    private Properties props;

    public MessageDbRepository(Validator<Message> validator, Properties props) {
        this.validator = validator;
        this.props = props;

        try{
            connection = DriverManager.getConnection(
                    props.getProperty("db.url"),
                    props.getProperty("db.user"),
                    props.getProperty("db.password")
            );
        } catch (SQLException e) {
            throw new ApplicationFailureException("Unable to connect to database", e);
        }
    }

    @Override
    public Optional<Message> findOne(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id-ul mesajului nu poate fi null");
        }
        List<Message> result = queryMessages(
                conversationSelect + " WHERE m.id = ? GROUP BY m.id ORDER BY m.date",
                id
        );
        return result.stream().findFirst();
    }

    @Override
    public Iterable<Message> findAll() {
        return queryMessages(
                conversationSelect + " GROUP BY m.id ORDER BY m.date"
        );
    }

    public List<Message> findAllById(Long currentUserId) {
        return queryMessages(
                conversationSelect + "WHERE m.from_id = ? " +
                        "   OR EXISTS ( " +
                        "       SELECT 1 " +
                        "       FROM public.message_recipients received " +
                        "       WHERE received.message_id = m.id " +
                        "         AND received.to_id = ? " +
                        "   ) " +
                        "GROUP BY m.id, m.from_id, m.text, m.date, m.reply_to\n" +
                        "ORDER BY m.date"
                , currentUserId, currentUserId
        );
    }

    @Override
    public Optional<Message> save(Message message) {
        if (message == null) {
            throw new IllegalArgumentException("Mesajul nu poate fi null");
        }

        String insertMessage =
                "INSERT INTO messages(from_id, text, date, reply_to) VALUES (?, ?, ?, ?) RETURNING id";
        String insertRecipient =
                "INSERT INTO message_recipients(message_id, to_id) VALUES (?, ?)";

        try {
            connection.setAutoCommit(false);
            try {
                long messageId;

                try (PreparedStatement statement = connection.prepareStatement(insertMessage)) {
                    statement.setLong(1, message.getFromId());
                    statement.setString(2, message.getMessage());
                    statement.setTimestamp(3, Timestamp.valueOf(message.getDate()));

                    if (message.getReplyToId() == null) {
                        statement.setNull(4, Types.BIGINT);
                    } else {
                        statement.setLong(4, message.getReplyToId());
                    }

                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("Baza de date nu a returnat ID-ul mesajului");
                        }
                        messageId = result.getLong("id");
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(insertRecipient)) {
                    for (Long receiverId : message.getReceivers()) {
                        statement.setLong(1, messageId);
                        statement.setLong(2, receiverId);
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }

                connection.commit();
                message.setId(messageId);
                return Optional.empty();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RepoException("Nu s-a putut salva mesajul", e);
        }
    }

    @Override
    public Optional<Message> delete(Long id) {
        Optional<Message> message = findOne(id);
        if (message.isEmpty()) {
            return Optional.empty();
        }

        try (PreparedStatement statement =
                     connection.prepareStatement("DELETE FROM messages WHERE id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1 ? message : Optional.empty();
        } catch (SQLException e) {
            throw new RepoException("Nu s-a putut șterge mesajul", e);
        }
    }

    @Override
    public Optional<Message> update(Message message) {
        throw new UnsupportedOperationException("Mesajele nu pot fi modificate");
    }

    public boolean wasReceivedBy(Long messageId, Long userId) {
        String sql = """
            SELECT EXISTS (
                SELECT 1 FROM message_recipients
                WHERE message_id = ? AND to_id = ?
            )
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, messageId);
            statement.setLong(2, userId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new RepoException("Nu s-a putut verifica destinatarul mesajului", e);
        }
    }

    public List<Message> getConversation(Long user1Id, Long user2Id) {
        if (user1Id == null || user2Id == null) {
            throw new IllegalArgumentException("Trebuie selectați ambii utilizatori");
        }

        String sql = conversationSelect + """
             WHERE EXISTS (
                 SELECT 1
                 FROM message_recipients target
                 WHERE target.message_id = m.id
                   AND ((m.from_id = ? AND target.to_id = ?)
                     OR (m.from_id = ? AND target.to_id = ?))
             )
             GROUP BY m.id
             ORDER BY m.date
            """;

        return queryMessages(sql, user1Id, user2Id, user2Id, user1Id);
    }

    private static final String conversationSelect = """
            SELECT m.id, m.from_id, m.text, m.date, m.reply_to,
                   COALESCE(array_agg(r.to_id) FILTER (WHERE r.to_id IS NOT NULL), '{}') AS recipients
            FROM messages m
            INNER JOIN message_recipients r ON r.message_id = m.id
            """;


    private List<Message> queryMessages(String sql, Long... parameters) {
        List<Message> messages = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setLong(i + 1, parameters[i]);
            }

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    List<Long> receivers = new ArrayList<>();
                    Array sqlArray = result.getArray("recipients");

                    if (sqlArray != null) {
                        Object[] values = (Object[]) sqlArray.getArray();
                        for (Object value : values) {
                            receivers.add(((Number) value).longValue());
                        }
                        sqlArray.free();
                    }

                    long replyId = result.getLong("reply_to");
                    Long replyToId = result.wasNull() ? null : replyId;

                    messages.add(new Message(
                            result.getLong("id"),
                            result.getLong("from_id"),
                            receivers,
                            result.getString("text"),
                            result.getTimestamp("date").toLocalDateTime(),
                            replyToId
                    ));
                }
            }
            return messages;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepoException("Nu s-au putut citi mesajele", e);
        }
    }

//    public List<Message> getConversation(Long user1Id, Long user2Id) {
//        String sql = "SELECT m.id, m.from_id, m.text, m.date, m.reply_to" +
//                "   FROM messages m " +
//                "JOIN message_recipients r ON r.message_id = m.id" +
//                "   WHERE (m.from_id = ? AND r.to_id = ?) OR (m.from_id = ? AND r.to_id = ?)" +
//                "   ORDER BY m.date";
//
//        List<Message> messages = new ArrayList<>();
//        try{
//            PreparedStatement statement = connection.prepareStatement(sql);
//            statement.setLong(1, user1Id);
//            statement.setLong(2, user2Id);
//            statement.setLong(3, user2Id);
//            statement.setLong(4, user1Id);
//
//            try(ResultSet resSet = statement.executeQuery()) {
//
//                while(resSet.next()) {
//                    Message m = new Message(resSet.getInt("id"), resSet.getLong("from_id")
//                            , null, resSet.getString("text")
//                            , resSet.getTimestamp("date")
//                            , resSet.getString("reply_to"));
//                }
//            }
//            return messages;
//        }
//        catch (SQLException e){
//            throw new RepoException("Get Conversation failed", e);
//        }
//    }

//    @Override
//    public Page<Message> findAllOnPage(Pageable pageable) {
//        return null;
//    }

    //    @Override
    //    public Page<Message> findAllOnPage(Pageable pageable, Sort sort) {
    //        return null;
    //    }
}
