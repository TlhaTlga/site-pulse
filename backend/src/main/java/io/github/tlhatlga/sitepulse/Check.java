package io.github.tlhatlga.sitepulse;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** The result of one request to a monitor. */
@Entity
@Table(name = "checks", indexes = @Index(columnList = "monitor_id, checkedAt"))
public class Check {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Monitor monitor;

    @Column(nullable = false)
    private Instant checkedAt;

    @Column(nullable = false)
    private boolean up;

    private Integer statusCode; // null when there was no answer at all

    @Column(nullable = false)
    private long responseMs;

    private String error;

    protected Check() {} // for JPA

    public Check(Monitor monitor, Instant checkedAt, Probe.Result result) {
        this.monitor = monitor;
        this.checkedAt = checkedAt;
        this.up = result.up();
        this.statusCode = result.statusCode();
        this.responseMs = result.responseMs();
        this.error = result.error();
    }

    public Instant getCheckedAt() { return checkedAt; }
    public boolean isUp() { return up; }
    public Integer getStatusCode() { return statusCode; }
    public long getResponseMs() { return responseMs; }
    public String getError() { return error; }
}
