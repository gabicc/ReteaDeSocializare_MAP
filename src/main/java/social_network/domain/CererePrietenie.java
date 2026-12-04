package social_network.domain;

import java.time.LocalDateTime;

public class CererePrietenie extends Entity<Long>{
    private Long from;
    private Long to;
    private StatusEnum status;
    private LocalDateTime date;

    public CererePrietenie(Long id, Long FROM, Long TO, StatusEnum STATUS, LocalDateTime DATE){
        super(id);
        this.from = FROM;
        this.to = TO;
        this.status = STATUS;
        this.date = DATE;
    }

    public Long getFrom() {
        return this.from;
    }

    public Long getTo() {
        return this.to;
    }

    public StatusEnum getStatus() {
        return this.status;
    }

    public LocalDateTime getDate() {
        return this.date;
    }

    public void setStatus(StatusEnum newStatus) {
        this.status = newStatus;
    }
}
