package io.github.tlhatlga.sitepulse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Checks a small local web server, so the tests need no internet. The timer is off; we call it by hand. */
@SpringBootTest(properties = {"pulse.tick-ms=3600000", "pulse.timeout-seconds=1"})
@AutoConfigureMockMvc
class SitePulseTest {
    static HttpServer site;
    static String base;

    @Autowired MockMvc mvc;
    @Autowired MonitorRepository monitors;
    @Autowired CheckRepository checks;
    @Autowired CheckScheduler scheduler;
    @Autowired Probe probe;

    @BeforeAll
    static void startSite() throws Exception {
        site = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        site.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        site.createContext("/ok", e -> { e.sendResponseHeaders(200, -1); e.close(); });
        site.createContext("/broken", e -> { e.sendResponseHeaders(500, -1); e.close(); });
        site.createContext("/slow", e -> {
            try { Thread.sleep(2500); } catch (InterruptedException ignored) { }
            e.close();
        });
        site.start();
        base = "http://127.0.0.1:" + site.getAddress().getPort();
    }

    @AfterAll
    static void stopSite() { site.stop(0); }

    @BeforeEach
    void clean() { monitors.deleteAll(); }

    @Test
    void probeRecognisesGoodBrokenSlowAndMissingSites() {
        assertThat(probe.check(base + "/ok").up()).isTrue();
        assertThat(probe.check(base + "/broken")).matches(r -> !r.up() && r.statusCode() == 500);
        assertThat(probe.check(base + "/slow").error()).isEqualTo("Timeout");
        assertThat(probe.check("http://127.0.0.1:1/").error()).isEqualTo("Cannot connect");
    }

    @Test
    void dueMonitorIsCheckedOnceAndThenWaits() {
        var monitor = monitors.save(new Monitor("ok", base + "/ok", 60));
        scheduler.checkDueMonitors();
        scheduler.checkDueMonitors(); // not due yet
        assertThat(checks.findTop60ByMonitorIdOrderByCheckedAtDesc(monitor.getId())).hasSize(1);
    }

    @Test
    void uptimeIsCalculatedFromChecks() throws Exception {
        var m = monitors.save(new Monitor("mixed", base + "/ok", 60));
        var now = java.time.Instant.now();
        for (int i = 0; i < 4; i++) {
            checks.save(new Check(m, now.minusSeconds(i), new Probe.Result(i != 0, 200, 100 * i, null)));
        }
        mvc.perform(get("/api/monitors"))
                .andExpect(jsonPath("$[0].uptime24h").value(75.0))
                .andExpect(jsonPath("$[0].averageMs24h").value(200)) // failed checks are not in the average
                .andExpect(jsonPath("$[0].lastCheck.up").value(false));
    }

    @Test
    void createListAndDeleteWithHistory() throws Exception {
        mvc.perform(post("/api/monitors").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ok\",\"url\":\"" + base + "/ok\",\"intervalSeconds\":30}"))
                .andExpect(status().isCreated());
        scheduler.checkDueMonitors();
        Long id = monitors.findAll().getFirst().getId();
        mvc.perform(get("/api/monitors/" + id + "/checks")).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(delete("/api/monitors/" + id)).andExpect(status().isNoContent());
        assertThat(checks.count()).isZero();
        mvc.perform(delete("/api/monitors/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void badInputIsRejected() throws Exception {
        for (String url : new String[] {"ftp://example.com", "example.com", ""}) {
            mvc.perform(post("/api/monitors").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"x\",\"url\":\"" + url + "\",\"intervalSeconds\":30}"))
                    .andExpect(status().isBadRequest());
        }
    }
}
