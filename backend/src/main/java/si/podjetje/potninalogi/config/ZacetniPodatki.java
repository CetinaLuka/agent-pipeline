package si.podjetje.potninalogi.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import si.podjetje.potninalogi.model.Uporabnik;
import si.podjetje.potninalogi.model.Vloga;
import si.podjetje.potninalogi.repo.UporabnikRepository;

/** Ob zagonu ustvari testne uporabnike, če še ne obstajajo. */
@Component
public class ZacetniPodatki implements ApplicationRunner {

    private static final String GESLO = "Geslo123!";

    private final UporabnikRepository uporabniki;
    private final PasswordEncoder encoder;

    public ZacetniPodatki(UporabnikRepository uporabniki, PasswordEncoder encoder) {
        this.uporabniki = uporabniki;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Uporabnik marko = zagotovi("Marko", "Kovač", "marko.kovac@podjetje.si", Vloga.POTRJEVALEC, null);
        Uporabnik nina = zagotovi("Nina", "Vidmar", "nina.vidmar@podjetje.si", Vloga.POTRJEVALEC, null);
        zagotovi("Ana", "Novak", "ana.novak@podjetje.si", Vloga.ZAPOSLENI, marko);
        zagotovi("Luka", "Horvat", "luka.horvat@podjetje.si", Vloga.ZAPOSLENI, nina);
    }

    private Uporabnik zagotovi(String ime, String priimek, String email, Vloga vloga, Uporabnik potrjevalec) {
        return uporabniki.findByEmailIgnoreCase(email).orElseGet(() ->
                uporabniki.save(new Uporabnik(ime, priimek, email, encoder.encode(GESLO), vloga, potrjevalec)));
    }
}
