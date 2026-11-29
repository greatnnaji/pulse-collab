package com.pulse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PulseCollabApplication {

    public static void main(String[] args) {
        SpringApplication.run(PulseCollabApplication.class, args);
    }
}
