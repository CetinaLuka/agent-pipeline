package si.podjetje.potninalogi.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import si.podjetje.potninalogi.dto.NapakaDto;
import si.podjetje.potninalogi.service.ApiException;

@RestControllerAdvice
public class NapakeHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<NapakaDto> api(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(new NapakaDto(e.getMessage(), e.getNapake()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<NapakaDto> neberljivo(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new NapakaDto(
                "Podatki zahtevka niso v pravilni obliki. Preverite datume in znesek.", null));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<NapakaDto> napacenTip(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(new NapakaDto("Neveljaven parameter zahtevka.", null));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<NapakaDto> tip(HttpMediaTypeNotSupportedException e) {
        return ResponseEntity.badRequest().body(new NapakaDto("Podatki morajo biti poslani v obliki JSON.", null));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<NapakaDto> metoda(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(new NapakaDto("Metoda zahtevka ni podprta.", null));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<NapakaDto> niNajdeno(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new NapakaDto("Vir ne obstaja.", null));
    }
}
