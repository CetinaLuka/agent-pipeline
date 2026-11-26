package si.podjetje.potninalogi.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import si.podjetje.potninalogi.model.Uporabnik;
import si.podjetje.potninalogi.repo.UporabnikRepository;

@Component
public class TrenutniUporabnik {

    private final UporabnikRepository uporabniki;

    public TrenutniUporabnik(UporabnikRepository uporabniki) {
        this.uporabniki = uporabniki;
    }

    public Uporabnik pridobi() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Za dostop se morate prijaviti.");
        }
        return uporabniki.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Za dostop se morate prijaviti."));
    }
}
