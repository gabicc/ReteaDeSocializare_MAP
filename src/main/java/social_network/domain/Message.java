package social_network.domain;

import java.time.LocalDateTime;
import java.util.List;

public class Message extends Entity<Long> {
    private final long fromId;
    private final List<Long> receivers;
    private final String message;
    private final LocalDateTime date;
    private final Long replyToId;

    public Message(Long id, long fromId, List<Long> receivers, String message,
                   LocalDateTime date, Long replyToId) {
        super(id);
        this.fromId = fromId;
        this.receivers = List.copyOf(receivers);
        this.message = message;
        this.date = date;
        this.replyToId = replyToId;
    }

    // Pentru un mesaj nou: ID-ul este generat de DB, iar reply-ul e null.
    public Message(long fromId, List<Long> receivers, String message) {
        this(null, fromId, receivers, message, LocalDateTime.now(), null);
    }

    public Long getFromId() {
        return fromId;
    }

    public List<Long> getReceivers() {
        return receivers;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public Long getReplyToId() {
        return replyToId;
    }

    @Override
    public String toString() {
        return "Message{id=" + getId() + ", fromId=" + fromId + ", receivers=" + receivers
                + ", text='" + message + "', date=" + date + ", replyToId=" + replyToId + '}';
    }
}