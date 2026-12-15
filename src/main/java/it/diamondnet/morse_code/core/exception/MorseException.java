package it.diamondnet.morse_code.core.exception;

import org.springframework.http.HttpStatus;

/**
 * Domain exception that carries the HTTP status to return to the client.
 *
 * <p>Lived in the core package so the web layer can catch it without introducing a
 * reverse (web -&gt; core) dependency.</p>
 */
public class MorseException extends RuntimeException {

    private final HttpStatus status;

    /**
     * @param message the error message
     * @param status  the HTTP status to return
     */
    public MorseException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    /**
     * @return the HTTP status associated with this error
     */
    public HttpStatus getStatus() {
        return status;
    }
}
