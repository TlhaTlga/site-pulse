package io.github.tlhatlga.sitepulse;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Sends one request and measures it. */
@Component
public class Probe {
    public record Result(boolean up, Integer statusCode, long responseMs, String error) {}

    private final Duration timeout;
    private final HttpClient client;

    public Probe(@Value("${pulse.timeout-seconds}") long timeoutSeconds) {
        timeout = Duration.ofSeconds(timeoutSeconds);
        client = HttpClient.newBuilder().connectTimeout(timeout).followRedirects(HttpClient.Redirect.NORMAL).build();
    }

    public Result check(String url) {
        long start = System.nanoTime();
        try {
            var request = HttpRequest.newBuilder(URI.create(url)).timeout(timeout).header("User-Agent", "site-pulse/1.0").GET().build();
            int status = client.send(request, BodyHandlers.discarding()).statusCode();
            boolean up = status < 400;
            return new Result(up, status, elapsedMs(start), up ? null : "HTTP " + status);
        } catch (HttpTimeoutException e) {
            return new Result(false, null, elapsedMs(start), "Timeout");
        } catch (IOException | IllegalArgumentException e) {
            return new Result(false, null, elapsedMs(start), "Cannot connect");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Result(false, null, elapsedMs(start), "Interrupted");
        }
    }

    private static long elapsedMs(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
