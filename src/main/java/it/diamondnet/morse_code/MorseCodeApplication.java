package it.diamondnet.morse_code;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Morse code backend.
 *
 * <p>Exposes a Spring Boot web service with {@code POST /api/encode} and {@code POST /api/decode} that encode and
 * decode text using the Morse table loaded from {@code morse.json} on the classpath.</p>
 */
@SpringBootApplication
public class MorseCodeApplication {

    /**
     * Boots the application.
     *
     * @param args standard command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(MorseCodeApplication.class, args);
    }
}
