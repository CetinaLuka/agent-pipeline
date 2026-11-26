package si.podjetje.potninalogi.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import si.podjetje.potninalogi.dto.PrijavaDto;
import si.podjetje.potninalogi.dto.UporabnikDto;
import si.podjetje.potninalogi.service.ApiException;
import si.podjetje.potninalogi.service.TrenutniUporabnik;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository contextRepository;
    private final TrenutniUporabnik trenutni;

    public AuthController(AuthenticationManager authenticationManager, SecurityContextRepository contextRepository,
                          TrenutniUporabnik trenutni) {
        this.authenticationManager = authenticationManager;
        this.contextRepository = contextRepository;
        this.trenutni = trenutni;
    }

    @PostMapping("/login")
    public UporabnikDto prijava(@RequestBody(required = false) PrijavaDto dto,
                                HttpServletRequest req, HttpServletResponse res) {
        if (dto == null || dto.email() == null || dto.email().isBlank()
                || dto.geslo() == null || dto.geslo().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Vnesite e-pošto in geslo.");
        }
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(dto.email().trim(), dto.geslo()));
        } catch (AuthenticationException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Napačna e-pošta ali geslo.");
        }
        // Zaščita pred fiksacijo seje: obstoječi seji zamenjamo identifikator.
        if (req.getSession(false) != null) {
            req.changeSessionId();
        } else {
            req.getSession(true);
        }
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
        contextRepository.saveContext(ctx, req, res);
        return UporabnikDto.iz(trenutni.pridobi());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> odjava(HttpServletRequest req) {
        HttpSession seja = req.getSession(false);
        if (seja != null) {
            seja.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UporabnikDto jaz() {
        return UporabnikDto.iz(trenutni.pridobi());
    }
}
