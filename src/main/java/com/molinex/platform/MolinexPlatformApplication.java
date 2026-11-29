package com.molinex.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@EnableJpaAuditing
@SpringBootApplication
public class MolinexPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(MolinexPlatformApplication.class, args);
    }
}
