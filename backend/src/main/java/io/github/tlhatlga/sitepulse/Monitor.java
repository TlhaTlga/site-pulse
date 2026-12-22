package io.github.tlhatlga.sitepulse;

import jakarta.persistence.*;
import java.time.Instant;

/** A web address that we check regularly. */
@Entity
@Table(name = "monitors")
public class Monitor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(nullable = false)
    private int intervalSeconds;

    /** When the next check is due. Kept in the database, so a restart does not lose the schedule. */
    @Column(nullable = false)
    private Instant nextCheckAt;

    protected Monitor() {} // for JPA

    public Monitor(String name, String url, int intervalSeconds) {
        this.name = name;
        this.url = url;
        this.intervalSeconds = intervalSeconds;
        this.nextCheckAt = Instant.now();
    }

    public void scheduleNext(Instant now) {
        nextCheckAt = now.plusSeconds(intervalSeconds);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getUrl() { return url; }
    public int getIntervalSeconds() { return intervalSeconds; }
}
