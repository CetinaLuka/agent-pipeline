package si.podjetje.potninalogi.service;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final Map<String, String> napake;

    public ApiException(HttpStatus status, String sporocilo) {
        this(status, sporocilo, null);
    }

    public ApiException(HttpStatus status, String sporocilo, Map<String, String> napake) {
        super(sporocilo);
        this.status = status;
        this.napake = napake;
    }

    public HttpStatus getStatus() { return status; }
    public Map<String, String> getNapake() { return napake; }
}
