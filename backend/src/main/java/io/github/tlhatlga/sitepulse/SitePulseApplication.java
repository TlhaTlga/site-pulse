package io.github.tlhatlga.sitepulse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SitePulseApplication {
    public static void main(String[] args) {
        SpringApplication.run(SitePulseApplication.class, args);
    }
}
