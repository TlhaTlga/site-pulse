package io.github.tlhatlga.sitepulse;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CheckRepository extends JpaRepository<Check, Long> {
    /** Computed by the database: much cheaper than loading every row. */
    interface Stats {
        long getTotal();
        long getSuccessful();
        Double getAverageMs();
    }

    @Query("""
            select count(c) as total,
                   coalesce(sum(case when c.up then 1 else 0 end), 0) as successful,
                   avg(case when c.up then c.responseMs end) as averageMs
            from Check c where c.monitor.id = :monitorId and c.checkedAt >= :since""")
    Stats stats(Long monitorId, Instant since);

    Optional<Check> findFirstByMonitorIdOrderByCheckedAtDesc(Long monitorId);

    List<Check> findTop60ByMonitorIdOrderByCheckedAtDesc(Long monitorId);

    long deleteByCheckedAtBefore(Instant limit);
}
