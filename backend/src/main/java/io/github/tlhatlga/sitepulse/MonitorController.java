package io.github.tlhatlga.sitepulse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/monitors")
public class MonitorController {
    public record NewMonitor(
            @NotBlank @Size(max = 80) String name,
            @NotBlank @Size(max = 500) @Pattern(regexp = "https?://[^\\s/]+.*", message = "must start with http:// or https://") String url,
            @Min(10) @Max(3600) int intervalSeconds) {}

    public record CheckView(Instant checkedAt, boolean up, Integer statusCode, long responseMs, String error) {
        static CheckView of(Check c) {
            return new CheckView(c.getCheckedAt(), c.isUp(), c.getStatusCode(), c.getResponseMs(), c.getError());
        }
    }

    /** uptime24h is a percentage. It is null until the first check has finished. */
    public record MonitorView(Long id, String name, String url, int intervalSeconds,
                              CheckView lastCheck, Double uptime24h, Long averageMs24h) {}

    private final MonitorRepository monitors;
    private final CheckRepository checks;

    public MonitorController(MonitorRepository monitors, CheckRepository checks) {
        this.monitors = monitors;
        this.checks = checks;
    }

    @GetMapping
    public List<MonitorView> list() {
        return monitors.findAll(Sort.by("id")).stream().map(this::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MonitorView create(@Valid @RequestBody NewMonitor body) {
        return view(monitors.save(new Monitor(body.name().strip(), body.url().strip(), body.intervalSeconds())));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        requireExists(id);
        monitors.deleteById(id);
    }

    /** The latest 60 checks, oldest first, ready for the chart. */
    @GetMapping("/{id}/checks")
    public List<CheckView> history(@PathVariable Long id) {
        requireExists(id);
        return checks.findTop60ByMonitorIdOrderByCheckedAtDesc(id).reversed().stream().map(CheckView::of).toList();
    }

    private void requireExists(Long id) {
        if (!monitors.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitor not found");
        }
    }

    private MonitorView view(Monitor m) {
        var stats = checks.stats(m.getId(), Instant.now().minus(Duration.ofHours(24)));
        Double uptime = stats.getTotal() == 0 ? null : 100.0 * stats.getSuccessful() / stats.getTotal();
        Long average = stats.getAverageMs() == null ? null : Math.round(stats.getAverageMs());
        var last = checks.findFirstByMonitorIdOrderByCheckedAtDesc(m.getId()).map(CheckView::of).orElse(null);
        return new MonitorView(m.getId(), m.getName(), m.getUrl(), m.getIntervalSeconds(), last, uptime, average);
    }
}
