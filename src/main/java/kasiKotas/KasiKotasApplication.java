// src/main/java/kasiKotas/KasiKotasApplication.java
package kasiKotas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.cache.annotation.EnableCaching;

import java.util.TimeZone;

/**
 * Main Spring Boot application class for KasiKotas.
 * This class is responsible for bootstrapping the application.
 */
@SpringBootApplication
@EnableScheduling
@EnableCaching
@EnableAsync
public class KasiKotasApplication {

    public static void main(String[] args) {
        // Set JVM timezone to South African Standard Time (UTC+2)
        // This ensures all LocalDateTime.now() calls produce SAST timestamps
        TimeZone.setDefault(TimeZone.getTimeZone("Africa/Johannesburg"));
        SpringApplication.run(KasiKotasApplication.class, args);
    }
}
