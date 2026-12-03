package si.podjetje.potninalogi.dto;

import si.podjetje.potninalogi.model.PotniNalog;
import si.podjetje.potninalogi.model.StatusNaloga;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record NalogDto(
        Long id,
        String avtor,
        String potrjevalec,
        String lokacija,
        LocalDateTime predvidenOdhod,
        LocalDateTime predvidenaVrnitev,
        String stroskovnoMesto,
        StatusNaloga status,
        LocalDateTime dejanskiOdhod,
        LocalDateTime dejanskaVrnitev,
        BigDecimal znesekStroskov,
        String porocilo,
        String razlogVracila
) {
    public static NalogDto iz(PotniNalog n) {
        return new NalogDto(
                n.getId(),
                n.getAvtor().getPolnoIme(),
                n.getAvtor().getPotrjevalec() == null ? null : n.getAvtor().getPotrjevalec().getPolnoIme(),
                n.getLokacija(),
                n.getPredvidenOdhod(),
                n.getPredvidenaVrnitev(),
                n.getStroskovnoMesto(),
                n.getStatus(),
                n.getDejanskiOdhod(),
                n.getDejanskaVrnitev(),
                n.getZnesekStroskov(),
                n.getPorocilo(),
                n.getRazlogVracila());
    }
}
