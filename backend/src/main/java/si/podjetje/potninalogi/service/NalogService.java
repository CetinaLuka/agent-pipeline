package si.podjetje.potninalogi.service;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import si.podjetje.potninalogi.dto.NalogDto;
import si.podjetje.potninalogi.dto.PorociloDto;
import si.podjetje.potninalogi.dto.PredlogDto;
import si.podjetje.potninalogi.dto.ZavrnitevPovracilaDto;
import si.podjetje.potninalogi.model.PotniNalog;
import si.podjetje.potninalogi.model.StatusNaloga;
import si.podjetje.potninalogi.model.Uporabnik;
import si.podjetje.potninalogi.model.Vloga;
import si.podjetje.potninalogi.repo.PotniNalogRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Poslovna pravila potnih nalogov. Vrstni red preverjanj: dostop (403) → vhodni podatki (400) → stanje (409).
 */
@Service
public class NalogService {

    private final PotniNalogRepository nalogi;
    private final Validator validator;

    public NalogService(PotniNalogRepository nalogi, Validator validator) {
        this.nalogi = nalogi;
        this.validator = validator;
    }

    @Transactional(readOnly = true)
    public List<NalogDto> seznam(Uporabnik u) {
        List<PotniNalog> rezultat = u.getVloga() == Vloga.ZAPOSLENI
                ? nalogi.findByAvtorIdOrderByIdDesc(u.getId())
                : nalogi.findByAvtorPotrjevalecIdOrderByIdDesc(u.getId());
        return rezultat.stream().map(NalogDto::iz).toList();
    }

    @Transactional(readOnly = true)
    public NalogDto podrobnosti(Uporabnik u, Long id) {
        PotniNalog n = najdi(id);
        if (!jeAvtor(u, n) && !jeDodeljeniPotrjevalec(u, n)) {
            throw prepovedano();
        }
        return NalogDto.iz(n);
    }

    @Transactional
    public NalogDto oddajPredlog(Uporabnik u, PredlogDto dto) {
        if (u.getVloga() != Vloga.ZAPOSLENI) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Predlog potnega naloga lahko odda samo zaposleni.");
        }
        preveri(dto);
        PotniNalog n = new PotniNalog(u, dto.lokacija().trim(), dto.predvidenOdhod(),
                dto.predvidenaVrnitev(), dto.stroskovnoMesto().trim());
        return NalogDto.iz(nalogi.save(n));
    }

    @Transactional
    public NalogDto potrdi(Uporabnik u, Long id) {
        PotniNalog n = najdiZaPotrjevalca(u, id);
        zahtevajStanje(n, StatusNaloga.ODDANO, "Potrdite lahko samo oddan predlog.");
        n.setStatus(StatusNaloga.ODOBRENO);
        return NalogDto.iz(n);
    }

    @Transactional
    public NalogDto zavrni(Uporabnik u, Long id) {
        PotniNalog n = najdiZaPotrjevalca(u, id);
        zahtevajStanje(n, StatusNaloga.ODDANO, "Zavrnete lahko samo oddan predlog.");
        n.setStatus(StatusNaloga.ZAVRNJENO);
        return NalogDto.iz(n);
    }

    @Transactional
    public NalogDto vnesiPorocilo(Uporabnik u, Long id, PorociloDto dto) {
        PotniNalog n = najdi(id);
        if (!jeAvtor(u, n)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Dejanske podatke lahko vnese samo avtor naloga.");
        }
        preveri(dto);
        if (n.getStatus() != StatusNaloga.ODOBRENO && n.getStatus() != StatusNaloga.VRNJENO_V_POPRAVEK) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Dejanske podatke lahko vnesete samo za odobren ali v popravek vrnjen nalog.");
        }
        n.vnesiDejanskePodatke(dto.dejanskiOdhod(), dto.dejanskaVrnitev(), dto.znesekStroskov(),
                dto.porocilo().trim());
        n.setStatus(StatusNaloga.CAKA_NA_POVRACILO);
        return NalogDto.iz(n);
    }

    @Transactional
    public NalogDto potrdiPovracilo(Uporabnik u, Long id) {
        PotniNalog n = najdiZaPotrjevalca(u, id);
        zahtevajStanje(n, StatusNaloga.CAKA_NA_POVRACILO,
                "Povračilo lahko potrdite samo za nalog, ki čaka na povračilo.");
        n.setStatus(StatusNaloga.POVRNJENO);
        return NalogDto.iz(n);
    }

    @Transactional
    public NalogDto zavrniPovracilo(Uporabnik u, Long id, ZavrnitevPovracilaDto dto) {
        PotniNalog n = najdi(id);
        if (u.getVloga() != Vloga.POTRJEVALEC) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Povračilo lahko zavrne samo potrjevalec.");
        }
        preveri(dto);
        zahtevajStanje(n, StatusNaloga.CAKA_NA_POVRACILO,
                "Povračilo lahko zavrnete samo za nalog, ki čaka na povračilo.");
        n.vrniVPopravek(dto.razlog().trim());
        return NalogDto.iz(n);
    }

    private PotniNalog najdi(Long id) {
        return nalogi.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Potni nalog ne obstaja."));
    }

    private PotniNalog najdiZaPotrjevalca(Uporabnik u, Long id) {
        PotniNalog n = najdi(id);
        if (!jeDodeljeniPotrjevalec(u, n)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "To dejanje lahko izvede samo dodeljeni potrjevalec.");
        }
        return n;
    }

    private static boolean jeAvtor(Uporabnik u, PotniNalog n) {
        return Objects.equals(n.getAvtor().getId(), u.getId());
    }

    private static boolean jeDodeljeniPotrjevalec(Uporabnik u, PotniNalog n) {
        Uporabnik p = n.getAvtor().getPotrjevalec();
        return u.getVloga() == Vloga.POTRJEVALEC && p != null && Objects.equals(p.getId(), u.getId());
    }

    private static void zahtevajStanje(PotniNalog n, StatusNaloga pricakovano, String sporocilo) {
        if (n.getStatus() != pricakovano) {
            throw new ApiException(HttpStatus.CONFLICT, sporocilo);
        }
    }

    private static ApiException prepovedano() {
        return new ApiException(HttpStatus.FORBIDDEN, "Do tega potnega naloga nimate dostopa.");
    }

    private <T> void preveri(T dto) {
        if (dto == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Manjkajo podatki zahtevka.");
        }
        Set<ConstraintViolation<T>> krsitve = validator.validate(dto);
        if (!krsitve.isEmpty()) {
            Map<String, String> napake = new LinkedHashMap<>();
            krsitve.stream()
                    .sorted((a, b) -> a.getPropertyPath().toString().compareTo(b.getPropertyPath().toString()))
                    .forEach(k -> napake.putIfAbsent(imePolja(k.getPropertyPath().toString()), k.getMessage()));
            throw new ApiException(HttpStatus.BAD_REQUEST, "Podatki niso veljavni. Preverite označena polja.", napake);
        }
    }

    private static String imePolja(String pot) {
        return switch (pot) {
            case "predvidenaVrnitevVeljavna" -> "predvidenaVrnitev";
            case "dejanskaVrnitevVeljavna" -> "dejanskaVrnitev";
            default -> pot;
        };
    }
}
