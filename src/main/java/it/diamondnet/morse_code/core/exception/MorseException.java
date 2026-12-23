package it.diamondnet.morse_code.core.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Domain exception that carries the HTTP status to return to the client.
 *
 * <p>Lived in the core package so the web layer can catch it without introducing a
 * reverse (web -&gt; core) dependency.</p>
 */
@Getter
public class MorseException extends RuntimeException {

    /**
     * -- GETTER --
     *
     * @return the HTTP status associated with this error
     */
    private final HttpStatus status;

    /**
     * @param message the error message
     * @param status  the HTTP status to return
     */
    public MorseException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

}
