package social_network.domain;

import java.time.LocalDateTime;
import java.util.List;

public class Message extends Entity<Long> {
    private final long fromId;
    private final List<Long> receivers;
    private final String text;
    private final LocalDateTime date;
    private final Long replyToId;

    public Message(Long id, long fromId, List<Long> receivers, String text,
                   LocalDateTime date, Long replyToId) {
        super(id);
        this.fromId = fromId;
        this.receivers = List.copyOf(receivers);
        this.text = text;
        this.date = date;
        this.replyToId = replyToId;
    }

    // Pentru un mesaj nou: ID-ul este generat de DB, iar reply-ul e null.
    public Message(long fromId, List<Long> receivers, String text) {
        this(null, fromId, receivers, text, LocalDateTime.now(), null);
    }

    public Long getFromId() {
        return fromId;
    }

    public List<Long> getReceivers() {
        return receivers;
    }

    public String getMessage() {
        return text;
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
                + ", text='" + text + "', date=" + date + ", replyToId=" + replyToId + '}';
    }
}