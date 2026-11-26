package si.podjetje.potninalogi.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record PredlogDto(
        @NotBlank(message = "Lokacija je obvezna.")
        @Size(max = 200, message = "Lokacija je lahko dolga največ 200 znakov.")
        String lokacija,

        @NotNull(message = "Predvideni čas odhoda je obvezen.")
        LocalDateTime predvidenOdhod,

        @NotNull(message = "Predvideni čas vrnitve je obvezen.")
        LocalDateTime predvidenaVrnitev,

        @NotBlank(message = "Stroškovno mesto je obvezno.")
        @Size(max = 100, message = "Stroškovno mesto je lahko dolgo največ 100 znakov.")
        String stroskovnoMesto
) {
    @AssertTrue(message = "Predvideni čas vrnitve ne sme biti pred predvidenim časom odhoda.")
    public boolean isPredvidenaVrnitevVeljavna() {
        return predvidenOdhod == null || predvidenaVrnitev == null || !predvidenaVrnitev.isBefore(predvidenOdhod);
    }
}
