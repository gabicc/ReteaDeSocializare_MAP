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
}
