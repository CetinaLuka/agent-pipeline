package si.podjetje.potninalogi.dto;

import si.podjetje.potninalogi.model.Uporabnik;
import si.podjetje.potninalogi.model.Vloga;

public record UporabnikDto(Long id, String ime, String priimek, String email, Vloga vloga) {
    public static UporabnikDto iz(Uporabnik u) {
        return new UporabnikDto(u.getId(), u.getIme(), u.getPriimek(), u.getEmail(), u.getVloga());
    }
}
