package io.github.tlhatlga.sitepulse;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Finds the monitors that are due and checks them at the same time. */
@Component
public class CheckScheduler {
    private static final Logger log = LoggerFactory.getLogger(CheckScheduler.class);

    private final MonitorRepository monitors;
    private final CheckRepository checks;
    private final Probe probe;
    private final Duration keep;

    public CheckScheduler(MonitorRepository monitors, CheckRepository checks, Probe probe,
                          @Value("${pulse.keep-days}") long keepDays) {
        this.monitors = monitors;
        this.checks = checks;
        this.probe = probe;
        this.keep = Duration.ofDays(keepDays);
    }

    @Scheduled(fixedDelayString = "${pulse.tick-ms}")
    public void checkDueMonitors() {
        // One virtual thread per site: a slow site does not delay the others.
        // close() at the end of the block waits until all of them are finished.
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (Monitor monitor : monitors.findByNextCheckAtLessThanEqual(Instant.now())) {
                executor.submit(() -> checkOne(monitor));
            }
        }
    }

    private void checkOne(Monitor monitor) {
        try {
            Instant now = Instant.now();
            Probe.Result result = probe.check(monitor.getUrl());
            if (!monitors.existsById(monitor.getId())) {
                return; // deleted while we were waiting for the answer
            }
            checks.save(new Check(monitor, now, result));
            monitor.scheduleNext(now);
            monitors.save(monitor);
        } catch (DataIntegrityViolationException e) {
            log.info("Monitor {} was deleted during its check", monitor.getId());
        } catch (RuntimeException e) {
            log.error("Check failed for monitor {}", monitor.getId(), e);
        }
    }

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void deleteOldChecks() {
        log.info("Deleted {} old checks", checks.deleteByCheckedAtBefore(Instant.now().minus(keep)));
    }
}
